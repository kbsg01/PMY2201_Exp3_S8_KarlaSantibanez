package com.example.pizzeriaapp.actividades

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.ui.pantallas.FormularioPedido
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.BorradorPedido
import com.example.pizzeriaapp.viewmodel.Origen
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

// Formulario de nuevo pedido. Al confirmarse devuelve el número del pedido a PedidosActivity
// (setResult) y se cierra.
class FormularioPedidoActivity : ComponentActivity() {

    private val viewModel: RegistroViewModel by viewModels { ContenedorApp.fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) viewModel.cargar(MensajesCarga.CARGANDO_DATOS)

        viewModel.pedidoRegistrado.observe(this) { numero ->
            if (numero != null) {
                setResult(RESULT_OK, Intent().putExtra(EXTRA_NUMERO_PEDIDO, numero))
                finish()
            }
        }

        setContent {
            PizzeriaAppTheme {
                val clientes by viewModel.listaClientes.observeAsState(emptyList())
                val borrador by viewModel.borrador.observeAsState(BorradorPedido())
                val aviso by viewModel.aviso.observeAsState()
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                PantallaBase(
                    titulo = stringResource(R.string.titulo_nuevo_pedido),
                    mensajeCarga = mensajeCarga,
                    onVolver = ::finish
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        FormularioPedido(
                            clientes = clientes,
                            productos = viewModel.productosDisponibles,
                            precios = viewModel.preciosProductos,
                            borrador = borrador,
                            habilitado = mensajeCarga == null,
                            error = aviso?.takeIf { it.esError && it.origen == Origen.PEDIDO },
                            onElegirCliente = viewModel::elegirCliente,
                            onCambiarCantidad = viewModel::cambiarCantidad,
                            onCambiarDireccion = viewModel::cambiarDireccion,
                            onCambiarNotas = viewModel::cambiarNotas,
                            onConfirmar = viewModel::registrarPedido
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun intent(context: Context) = Intent(context, FormularioPedidoActivity::class.java)
    }
}
