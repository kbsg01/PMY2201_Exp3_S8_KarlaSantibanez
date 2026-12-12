package com.example.pizzeriaapp.datos.modelo

// Ciclo de vida de un pedido. El orden de las constantes es el orden del flujo normal:
// En preparación → Listo → En camino → Entregado. Cancelado es un estado final aparte.
enum class EstadoPedido(val etiqueta: String) {
    EN_PREPARACION("En preparación"),
    LISTO("Listo"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    // Estado al que pasa con el botón «Actualizar»; null si ya es un estado final.
    fun siguiente(): EstadoPedido? = when (this) {
        EN_PREPARACION -> LISTO
        LISTO -> EN_CAMINO
        EN_CAMINO -> ENTREGADO
        ENTREGADO, CANCELADO -> null
    }

    // Solo se cancela lo que todavía no sale de la pizzería.
    val sePuedeCancelar: Boolean get() = this == EN_PREPARACION || this == LISTO

    val esFinal: Boolean get() = this == ENTREGADO || this == CANCELADO
}
