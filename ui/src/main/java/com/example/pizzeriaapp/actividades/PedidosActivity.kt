package com.example.pizzeriaapp.actividades

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.lifecycleScope
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.componentes.LectorPedidos
import com.example.pizzeriaapp.componentes.SeguimientoPedidoService
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.pantallas.AccionesPedido
import com.example.pizzeriaapp.ui.pantallas.ContenidoListaPedidos
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.PedidosViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Activity de pedidos: lista con acciones por pedido, botón flotante para crear uno nuevo
// (abre FormularioPedidoActivity y espera su resultado) y opción de compartir el resumen.
class PedidosActivity : ComponentActivity() {

    private val viewModel: PedidosViewModel by viewModels { ContenedorApp.fabricaViewModels }
    // Vive en la Activity para que el resultado del formulario también pueda mostrar su aviso
    private val snackbar = SnackbarHostState()

    // Intent explícito con resultado: el formulario devuelve el número del pedido creado
    private val nuevoPedido = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { resultado ->
        val numero = resultado.data?.getIntExtra(EXTRA_NUMERO_PEDIDO, -1) ?: -1
        if (resultado.resultCode == RESULT_OK && numero > 0) {
            lifecycleScope.launch { snackbar.showSnackbar("Pedido N° $numero registrado.") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) viewModel.cargar()

        // Cuando un pedido sale a reparto se inicia el Service que sigue la entrega en segundo plano
        viewModel.salioAReparto.observe(this) { numero ->
            if (numero != null) {
                SeguimientoPedidoService.iniciar(this, numero)
                viewModel.repartoIniciado()
            }
        }

        setContent {
            PizzeriaAppTheme {
                val pedidos by viewModel.lista.observeAsState()
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                val aviso by viewModel.aviso.observeAsState()
                LaunchedEffect(aviso) {
                    aviso?.let {
                        viewModel.descartarAviso()
                        snackbar.showSnackbar(it)
                    }
                }
                PantallaBase(
                    titulo = stringResource(R.string.titulo_pedidos),
                    mensajeCarga = mensajeCarga,
                    onVolver = ::finish,
                    snackbar = snackbar,
                    acciones = {
                        IconButton(onClick = ::compartirResumen) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.accion_compartir_resumen))
                        }
                    },
                    botonFlotante = {
                        val textoNuevo = stringResource(R.string.boton_nuevo_pedido)
                        ExtendedFloatingActionButton(
                            onClick = { nuevoPedido.launch(FormularioPedidoActivity.intent(this)) },
                            // El texto del botón extendido no se expone a TalkBack: se agrega como descripción
                            modifier = Modifier.semantics { contentDescription = textoNuevo },
                            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            text = { Text(stringResource(R.string.boton_nuevo_pedido)) }
                        )
                    }
                ) {
                    ContenidoListaPedidos(
                        pedidos = pedidos,
                        acciones = AccionesPedido(
                            onAvanzar = viewModel::avanzarEstado,
                            onCancelar = viewModel::cancelar,
                            onCompartir = { compartirTexto(it.textoParaCompartir()) },
                            onVerDetalle = { startActivity(DetallePedidoActivity.intent(this, it)) }
                        )
                    )
                }
            }
        }
    }

    // El resumen se arma leyendo el Content Provider (fuera del hilo principal) y se comparte
    private fun compartirResumen() {
        lifecycleScope.launch {
            val texto = withContext(Dispatchers.IO) { LectorPedidos.resumen(contentResolver) }
            compartirTexto(texto)
        }
    }

    companion object {
        fun intent(context: Context) = Intent(context, PedidosActivity::class.java)
    }
}
