package com.example.pizzeriaapp.di

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

// Aviso de que un pedido cambió fuera de la pantalla que lo muestra (por ejemplo, el Service
// lo marcó como entregado en segundo plano). Los ViewModels lo escuchan para recargar la lista
// y la Application para avisar a quienes observan el Content Provider.
interface AvisosPedidos {
    val cambios: SharedFlow<Int>
    fun avisarCambio(numeroPedido: Int)
}

object EventosPedidos : AvisosPedidos {
    private val _cambios = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    override val cambios: SharedFlow<Int> = _cambios.asSharedFlow()

    override fun avisarCambio(numeroPedido: Int) {
        _cambios.tryEmit(numeroPedido)
    }
}
