package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioRepartidores
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

// ViewModel de RepartidoresActivity: repartidores de turno, su distancia y el pedido que llevan.
class RepartidoresViewModel(
    private val repartidores: RepositorioRepartidores,
    private val pedidos: RepositorioPedidos
) : ViewModel() {

    private val _lista = MutableLiveData<List<RepartidorUi>>(emptyList())
    val lista: LiveData<List<RepartidorUi>> = _lista

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    fun cargar() {
        viewModelScope.launch {
            carga.mientras(MensajesCarga.CARGANDO_REPARTIDORES) {
                val (listaRepartidores, listaPedidos) = coroutineScope {
                    val r = async { repartidores.obtenerRepartidores() }
                    val p = async { pedidos.obtenerPedidos() }
                    r.await() to p.await()
                }
                _lista.value = listaRepartidores.map { repartidor ->
                    RepartidorUi(
                        nombre = repartidor.nombre,
                        telefono = repartidor.telefono,
                        distancia = String.format(Locale("es", "CL"), "%.1f km", repartidor.distanciaKm),
                        disponible = repartidor.disponible,
                        pedidoEnCurso = listaPedidos.firstOrNull {
                            it.repartidor == repartidor.nombre && it.estado == EstadoPedido.EN_CAMINO
                        }?.numero
                    )
                }
            }
        }
    }
}
