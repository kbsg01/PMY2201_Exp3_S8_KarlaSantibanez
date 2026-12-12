package com.example.pizzeriaapp.actividades

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.res.stringResource
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.ui.pantallas.ContenidoRepartidores
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.RepartidoresViewModel

// Activity de repartidores: quién está disponible, quién lleva qué pedido y acceso a llamarlo.
class RepartidoresActivity : ComponentActivity() {

    private val viewModel: RepartidoresViewModel by viewModels { ContenedorApp.fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                val repartidores by viewModel.lista.observeAsState(emptyList())
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                PantallaBase(titulo = stringResource(R.string.titulo_repartidores), mensajeCarga = mensajeCarga, onVolver = ::finish) {
                    ContenidoRepartidores(repartidores, onLlamar = { abrirMarcador(it.telefono) })
                }
            }
        }
    }

    // Se recarga al volver (por ejemplo, después de que un repartidor terminó una entrega)
    override fun onStart() {
        super.onStart()
        viewModel.cargar()
    }

    companion object {
        fun intent(context: Context) = Intent(context, RepartidoresActivity::class.java)
    }
}
