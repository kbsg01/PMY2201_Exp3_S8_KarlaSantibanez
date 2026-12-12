package com.example.pizzeriaapp.actividades

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.di.Sincronizacion
import com.example.pizzeriaapp.ui.pantallas.ContenidoPrincipal
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.pantallas.Seccion
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.MainViewModel

// Activity principal: logo, resumen y botones. Cada botón abre otra Activity con un intent
// explícito (se indica la clase exacta). También pide el permiso de notificaciones (Android 13+).
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { ContenedorApp.fabricaViewModels }

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
            if (!concedido) Toast.makeText(this, R.string.permiso_notificaciones_negado, Toast.LENGTH_LONG).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PizzeriaAppTheme {
                val resumen by viewModel.resumen.observeAsState(ResumenSistema.VACIO)
                val sincronizacion by Sincronizacion.ultima.observeAsState()
                val mensajeCarga by viewModel.mensajeCarga.observeAsState()
                PantallaBase(titulo = stringResource(R.string.app_name), mensajeCarga = mensajeCarga) {
                    ContenidoPrincipal(
                        resumen = resumen,
                        sincronizacion = sincronizacion,
                        cargando = mensajeCarga != null,
                        onAbrir = ::abrir,
                        onActualizar = { viewModel.actualizarResumen() }
                    )
                }
            }
        }
        if (savedInstanceState == null) pedirPermisoSiFalta()
    }

    // Al volver desde otra Activity el resumen se recalcula con lo registrado allá
    override fun onRestart() {
        super.onRestart()
        viewModel.actualizarResumen()
    }

    private fun abrir(seccion: Seccion) {
        val intent = when (seccion) {
            Seccion.PEDIDOS -> PedidosActivity.intent(this)
            Seccion.CLIENTES -> ClientesActivity.intent(this)
            Seccion.REPARTIDORES -> RepartidoresActivity.intent(this)
            Seccion.PRODUCTOS -> ProductosActivity.intent(this)
        }
        startActivity(intent)
    }

    private fun pedirPermisoSiFalta() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val concedido = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!concedido) pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
