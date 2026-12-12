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
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.pantallas.PantallaProductos
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel

// Menú con precios e inventario de ingredientes.
class ProductosActivity : ComponentActivity() {

    private val viewModel: ConsultaViewModel by viewModels { ContenedorApp.fabricaViewModels }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) viewModel.cargar()
        setContent {
            PizzeriaAppTheme {
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                PantallaBase(titulo = stringResource(R.string.titulo_productos), mensajeCarga = mensajeCarga, onVolver = ::finish) {
                    PantallaProductos(viewModel)
                }
            }
        }
    }

    companion object {
        fun intent(context: Context) = Intent(context, ProductosActivity::class.java)
    }
}
