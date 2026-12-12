package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

// ViewModel de la pantalla principal (MainActivity): resumen del sistema.
// Depende de interfaces del Modelo, no de implementaciones (DIP), y no conoce ningún Composable.
// La navegación ya no vive aquí: desde la semana 8 cada sección es una Activity aparte.
class MainViewModel(
    private val clientes: RepositorioClientes,
    private val pedidos: RepositorioPedidos
) : ViewModel() {

    private val _resumen = MutableLiveData(ResumenSistema.VACIO)
    val resumen: LiveData<ResumenSistema> = _resumen

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    init {
        actualizarResumen(MensajesCarga.CARGANDO_DATOS)
    }

    // MainActivity lo llama al volver desde otra Activity (onRestart) para reflejar lo registrado allá
    fun actualizarResumen(mensaje: String = MensajesCarga.GENERANDO_RESUMEN) {
        viewModelScope.launch {
            carga.mientras(mensaje) {
                // Las dos consultas se hacen en paralelo
                _resumen.value = coroutineScope {
                    val listaClientes = async { clientes.obtenerClientes() }
                    val listaPedidos = async { pedidos.obtenerPedidos() }
                    ResumenSistema.de(listaClientes.await(), listaPedidos.await())
                }
            }
        }
    }
}
