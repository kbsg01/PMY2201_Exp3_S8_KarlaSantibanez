package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.di.AvisosPedidos
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.launch

// ViewModel de PedidosActivity y DetallePedidoActivity: lista de pedidos, detalle de uno y
// cambios de estado (actualizar / cancelar). Escucha los avisos de cambio para refrescarse
// cuando el Service marca un pedido como entregado mientras la pantalla está abierta.
class PedidosViewModel(
    private val pedidos: RepositorioPedidos,
    private val avisos: AvisosPedidos
) : ViewModel() {

    private val _lista = MutableLiveData<List<PedidoUi>?>(null)
    val lista: LiveData<List<PedidoUi>?> = _lista // null = todavía no se carga

    private val _detalle = MutableLiveData<PedidoUi?>(null)
    val detalle: LiveData<PedidoUi?> = _detalle

    private val _detalleNoEncontrado = MutableLiveData(false)
    val detalleNoEncontrado: LiveData<Boolean> = _detalleNoEncontrado

    private val _aviso = MutableLiveData<String?>(null)
    val aviso: LiveData<String?> = _aviso

    // Pedido que acaba de salir a reparto: la Activity inicia el Service de seguimiento con él
    private val _salioAReparto = MutableLiveData<Int?>(null)
    val salioAReparto: LiveData<Int?> = _salioAReparto

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    private var numeroDetalle: Int? = null

    init {
        // Cualquier cambio (de esta u otra pantalla, o del Service) recarga lo que se está mostrando
        viewModelScope.launch { avisos.cambios.collect { refrescar() } }
    }

    fun cargar() {
        viewModelScope.launch { carga.mientras(MensajesCarga.CARGANDO_PEDIDOS) { refrescar() } }
    }

    fun cargarDetalle(numero: Int) {
        numeroDetalle = numero
        cargar()
    }

    fun avanzarEstado(numero: Int) = cambiar(numero) { pedidos.avanzarEstado(numero) }

    fun cancelar(numero: Int) = cambiar(numero) { pedidos.cancelarPedido(numero) }

    // Confirmación que llega desde el enlace externo (deep link): solo aplica a pedidos en camino
    fun confirmarEntrega(numero: Int) {
        if (_detalle.value?.enCamino == true) avanzarEstado(numero)
        else _aviso.value = "El pedido N° $numero no está en camino; no hay entrega que confirmar."
    }

    fun descartarAviso() {
        _aviso.value = null
    }

    fun repartoIniciado() {
        _salioAReparto.value = null
    }

    private fun cambiar(numero: Int, operacion: suspend () -> Resultado<Pedido>) {
        viewModelScope.launch {
            carga.mientras(MensajesCarga.ACTUALIZANDO_PEDIDO) {
                when (val r = operacion()) {
                    is Resultado.Exito -> {
                        val pedido = r.valor
                        _aviso.value = "Pedido N° $numero: ${pedido.estado.etiqueta.lowercase()}."
                        if (pedido.estado == EstadoPedido.EN_CAMINO) _salioAReparto.value = numero
                        // El aviso hace que esta y las demás pantallas (y el Content Provider) se actualicen
                        avisos.avisarCambio(numero)
                    }
                    is Resultado.Error -> _aviso.value = r.mensajes.joinToString("\n")
                }
            }
        }
    }

    private suspend fun refrescar() {
        // Los más recientes primero
        _lista.value = pedidos.obtenerPedidos().map { it.aUi() }.sortedByDescending { it.numero }
        numeroDetalle?.let { numero ->
            val pedido = pedidos.obtenerPedido(numero)
            _detalle.value = pedido?.aUi()
            _detalleNoEncontrado.value = pedido == null
        }
    }
}
