package com.example.pizzeriaapp

import android.app.Application
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.componentes.ContratoPedidos
import com.example.pizzeriaapp.componentes.Notificaciones
import com.example.pizzeriaapp.componentes.ReceptorConectividad
import com.example.pizzeriaapp.di.EventosPedidos
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

// Clase Application: se crea una vez por proceso, antes que cualquier Activity o Service.
// Prepara lo que necesita toda la app: canales de notificación, el Broadcast Receiver de
// conectividad y el aviso al Content Provider cuando cambian los pedidos.
class PizzeriaApp : Application() {

    private val alcance = MainScope()
    private val receptorConectividad = ReceptorConectividad()

    override fun onCreate() {
        super.onCreate()
        Notificaciones.crearCanales(this)

        // Registro dinámico: el receptor vive mientras viva el proceso de la app.
        // NOT_EXPORTED: otras apps no pueden enviarle broadcasts falsos (los del sistema sí llegan).
        ContextCompat.registerReceiver(
            this,
            receptorConectividad,
            ReceptorConectividad.filtro(),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // Cada cambio de un pedido se avisa a quienes observan el Content Provider
        alcance.launch {
            EventosPedidos.cambios.collect { numero ->
                contentResolver.notifyChange(ContratoPedidos.uriDePedido(numero), null)
                contentResolver.notifyChange(ContratoPedidos.URI_PEDIDOS, null)
            }
        }
    }
}
