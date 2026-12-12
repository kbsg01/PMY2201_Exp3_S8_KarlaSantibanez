package com.example.pizzeriaapp.actividades

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.componentes.SeguimientoPedidoService
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.pantallas.AccionesPedido
import com.example.pizzeriaapp.ui.pantallas.ContenidoDetallePedido
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.PedidosViewModel

// Detalle de un pedido. Se abre de tres formas:
//  1. Intent explícito desde la lista de pedidos (extra con el número).
//  2. Tocando una notificación del Service (PendingIntent con el mismo intent explícito).
//  3. Enlace externo pizzeriaapp://pedido/{número}: el intent filter del manifest hace que
//     Android abra esta Activity (por ejemplo, desde el enlace de confirmación que recibe el cliente).
class DetallePedidoActivity : ComponentActivity() {

    private val viewModel: PedidosViewModel by viewModels { ContenedorApp.fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val desdeEnlace = intent.action == Intent.ACTION_VIEW
        val numero = if (desdeEnlace) EnlacePedido.numero(intent.dataString) else intent.getIntExtra(EXTRA_NUMERO_PEDIDO, -1)
        if (savedInstanceState == null) viewModel.cargarDetalle(numero ?: -1)

        viewModel.salioAReparto.observe(this) { enReparto ->
            if (enReparto != null) {
                SeguimientoPedidoService.iniciar(this, enReparto)
                viewModel.repartoIniciado()
            }
        }

        setContent {
            PizzeriaAppTheme {
                val pedido by viewModel.detalle.observeAsState()
                val noEncontrado by viewModel.detalleNoEncontrado.observeAsState(false)
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                val aviso by viewModel.aviso.observeAsState()
                val snackbar = remember { SnackbarHostState() }
                LaunchedEffect(aviso) {
                    aviso?.let {
                        viewModel.descartarAviso()
                        snackbar.showSnackbar(it)
                    }
                }
                PantallaBase(
                    titulo = numero?.takeIf { it > 0 }?.let { stringResource(R.string.titulo_detalle_pedido, it) }
                        ?: stringResource(R.string.titulo_pedido_desconocido),
                    mensajeCarga = mensajeCarga,
                    onVolver = ::finish,
                    snackbar = snackbar
                ) {
                    ContenidoDetallePedido(
                        pedido = pedido,
                        noEncontrado = noEncontrado,
                        desdeEnlace = desdeEnlace,
                        acciones = AccionesPedido(
                            onAvanzar = viewModel::avanzarEstado,
                            onCancelar = viewModel::cancelar,
                            onCompartir = { compartirTexto(it.textoParaCompartir()) }
                        ),
                        onConfirmarEntrega = viewModel::confirmarEntrega
                    )
                }
            }
        }
    }

    companion object {
        fun intent(context: Context, numero: Int) =
            Intent(context, DetallePedidoActivity::class.java).putExtra(EXTRA_NUMERO_PEDIDO, numero)
    }
}

// Enlace externo de un pedido: pizzeriaapp://pedido/{número}. Coincide con el intent filter
// de DetallePedidoActivity en el AndroidManifest.
object EnlacePedido {
    const val ESQUEMA = "pizzeriaapp"
    const val HOST = "pedido"

    fun de(numero: Int) = "$ESQUEMA://$HOST/$numero"

    // El enlace llega desde fuera de la app: se valida que tenga exactamente la forma
    // esperada y un número positivo; cualquier otra cosa se trata como pedido inexistente.
    private val FORMATO = Regex("^$ESQUEMA://$HOST/(\\d{1,6})/?$")

    fun numero(enlace: String?): Int? =
        enlace?.let { FORMATO.matchEntire(it.trim()) }?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }
}
