package com.example.pizzeriaapp.componentes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.di.Sincronizacion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

// Broadcast Receiver que escucha los cambios de red. Cuando el dispositivo pasa a estar
// conectado a Wi-Fi, sincroniza los pedidos y avisa con una notificación.
//
// Se registra de forma dinámica (en PizzeriaApp) con el IntentFilter de filtro(): desde
// Android 7 el sistema ya no entrega CONNECTIVITY_ACTION a receptores declarados en el manifest.
class ReceptorConectividad(
    private val detector: DetectorWifi = DetectorWifi(),
    private val consultarWifi: (Context) -> Boolean = ::hayWifi,
    private val alConectarWifi: suspend (Context) -> Unit = ::sincronizarYAvisar
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACCIONES) return
        val conWifi = consultarWifi(context)
        // Registro en logcat (etiqueta ReceptorConectividad) para revisar qué broadcasts llegan
        Log.i(ETIQUETA, "${intent.action} wifi=$conWifi inicial=$isInitialStickyBroadcast")

        // Al registrarse llega el último broadcast «pegajoso» con el estado actual: solo se anota
        if (isInitialStickyBroadcast) {
            detector.registrarEstadoInicial(conWifi)
            return
        }
        if (!detector.seConecto(conWifi)) return

        // goAsync permite terminar el trabajo fuera de onReceive sin que el sistema lo corte.
        // Es null si onReceive se llama directamente (por ejemplo, en una prueba).
        val pendiente: PendingResult? = goAsync()
        alcance.launch {
            try {
                alConectarWifi(context.applicationContext)
            } finally {
                pendiente?.finish()
            }
        }
    }

    companion object {
        private const val ETIQUETA = "ReceptorConectividad"

        @Suppress("DEPRECATION") // sigue llegando a receptores dinámicos y es la acción que pide la guía
        val ACCIONES = setOf(ConnectivityManager.CONNECTIVITY_ACTION, WifiManager.WIFI_STATE_CHANGED_ACTION)

        private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun filtro(): IntentFilter = IntentFilter().apply { ACCIONES.forEach { addAction(it) } }

        // Se revisan todas las redes y no solo la activa: si el Wi-Fi aún no está validado, Android
        // puede mantener los datos móviles como red por defecto aunque ya esté conectado al Wi-Fi.
        @Suppress("DEPRECATION")
        fun hayWifi(context: Context): Boolean {
            val conectividad = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                conectividad.allNetworks.any { red ->
                    conectividad.getNetworkCapabilities(red)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                }
            } else {
                conectividad.allNetworkInfo.any { it.type == ConnectivityManager.TYPE_WIFI && it.isConnected }
            }
        }

        suspend fun sincronizarYAvisar(context: Context) {
            val sincronizados = ContenedorApp.pedidos.sincronizar()
            Sincronizacion.registrar(sincronizados)
            Notificaciones.wifiConectado(context, sincronizados)
        }
    }
}

// Decide cuándo avisar: solo en el paso de «sin Wi-Fi» a «con Wi-Fi». Sin esto se avisaría
// varias veces seguidas, porque una misma conexión genera más de un broadcast.
class DetectorWifi {
    private var conectadoAntes: Boolean? = null

    fun registrarEstadoInicial(conectado: Boolean) {
        conectadoAntes = conectado
    }

    @Synchronized
    fun seConecto(conectadoAhora: Boolean): Boolean {
        val avisar = conectadoAhora && conectadoAntes != true
        conectadoAntes = conectadoAhora
        return avisar
    }
}
