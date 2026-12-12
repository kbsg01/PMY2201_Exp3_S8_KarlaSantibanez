package com.example.pizzeriaapp.componentes

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.di.EventosPedidos
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Service iniciado (Started Service) que sigue la entrega de los pedidos en segundo plano.
// Cuando un pedido sale a reparto: notifica «en camino», simula el trayecto y, al llegar,
// marca el pedido como entregado y notifica «entregado». Sigue funcionando aunque se cierre
// la pantalla, porque corre en primer plano (foreground) con su notificación persistente.
class SeguimientoPedidoService : Service() {

    // Las corrutinas del servicio se cancelan en onDestroy (igual que el serviceScope de la guía)
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Pedidos que se están siguiendo. Solo se modifica en el hilo principal.
    private val enSeguimiento = mutableSetOf<Int>()

    // No admite enlace (bound service): se comunica con la app por intents y notificaciones
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val numero = intent?.getIntExtra(EXTRA_NUMERO, -1) ?: -1
        // startForeground debe llamarse apenas se inicia el servicio con startForegroundService
        pasarAPrimerPlano(enSeguimiento.size + 1)

        if (numero <= 0 || !enSeguimiento.add(numero)) {
            if (enSeguimiento.isEmpty()) detener()
            return START_NOT_STICKY
        }
        alcance.launch {
            seguirEntrega(this@SeguimientoPedidoService, numero, duracionTrayectoMs)
            withContext(Dispatchers.Main) {
                enSeguimiento.remove(numero)
                if (enSeguimiento.isEmpty()) detener() else pasarAPrimerPlano(enSeguimiento.size)
            }
        }
        // Si el sistema mata el proceso no se reinicia: los datos viven en memoria y se perderían igual
        return START_NOT_STICKY
    }

    // Android 14+: un shortService tiene unos 3 minutos; si se agota, se detiene ordenadamente
    override fun onTimeout(startId: Int) {
        detener()
    }

    override fun onDestroy() {
        alcance.cancel()
        super.onDestroy()
    }

    private fun pasarAPrimerPlano(pedidos: Int) {
        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
        } else {
            0
        }
        ServiceCompat.startForeground(this, Notificaciones.ID_SERVICIO, Notificaciones.servicioActivo(this, pedidos), tipo)
    }

    private fun detener() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val EXTRA_NUMERO = "com.example.pizzeriaapp.extra.NUMERO_PEDIDO"

        // Duración simulada del trayecto del repartidor. Las pruebas instrumentadas la acortan.
        @Volatile
        var duracionTrayectoMs: Long = 12_000L

        // Intent explícito: indica la clase exacta del componente que se quiere iniciar
        fun intent(context: Context, numero: Int) =
            Intent(context, SeguimientoPedidoService::class.java).putExtra(EXTRA_NUMERO, numero)

        fun iniciar(context: Context, numero: Int) {
            ContextCompat.startForegroundService(context, intent(context, numero))
        }

        // Lógica del seguimiento, separada del ciclo de vida del Service para poder probarla
        suspend fun seguirEntrega(context: Context, numero: Int, duracionMs: Long) {
            val pedidos = ContenedorApp.pedidos
            // Solo se siguen pedidos que realmente están en camino
            val pedido = pedidos.obtenerPedido(numero)?.takeIf { it.estado == EstadoPedido.EN_CAMINO } ?: return
            Notificaciones.pedidoEnCamino(context, pedido)
            delay(duracionMs)
            // Si mientras tanto alguien ya lo confirmó (por ejemplo, desde el enlace externo), no se
            // vuelve a avanzar: solo se reemplaza el aviso «en camino» por el de entregado
            val actual = pedidos.obtenerPedido(numero)
            if (actual?.estado?.esFinal == true) {
                Notificaciones.pedidoEntregado(context, actual)
                return
            }
            when (val r = pedidos.avanzarEstado(numero)) {
                is Resultado.Exito -> {
                    EventosPedidos.avisarCambio(numero)
                    Notificaciones.pedidoEntregado(context, r.valor)
                }
                is Resultado.Error -> Unit // el pedido ya no estaba en camino
            }
        }
    }
}
