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
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.pantallas.PantallaClientes
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.RegistroViewModel

// Gestión de clientes: formulario de registro y listado.
class ClientesActivity : ComponentActivity() {

    private val viewModel: RegistroViewModel by viewModels { ContenedorApp.fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) viewModel.cargar(MensajesCarga.CARGANDO_CLIENTES)
        setContent {
            PizzeriaAppTheme {
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                val aviso by viewModel.aviso.observeAsState()
                val snackbar = remember { SnackbarHostState() }
                // Los avisos de éxito van al Snackbar; los errores quedan junto al formulario
                LaunchedEffect(aviso) {
                    aviso?.takeIf { !it.esError }?.let {
                        snackbar.showSnackbar(it.lineas.joinToString("\n"))
                        viewModel.descartarAviso()
                    }
                }
                PantallaBase(
                    titulo = stringResource(R.string.titulo_clientes),
                    mensajeCarga = mensajeCarga,
                    onVolver = ::finish,
                    snackbar = snackbar
                ) {
                    PantallaClientes(viewModel)
                }
            }
        }
    }

    companion object {
        fun intent(context: Context) = Intent(context, ClientesActivity::class.java)
    }
}
