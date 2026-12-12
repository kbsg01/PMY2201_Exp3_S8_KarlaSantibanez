package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.utilidades.formatearPesos

// Modelos de presentación: datos ya preparados para mostrarse (textos y montos formateados).
// Así los Composables solo dibujan y no necesitan conocer las reglas del negocio (KISS).

// Formulario que originó un aviso: cada error se muestra junto a su formulario.
enum class Origen { CLIENTE, PEDIDO }

data class Aviso(val lineas: List<String>, val esError: Boolean, val origen: Origen)

data class FormularioClienteUi(val nombre: String = "", val telefono: String = "", val correo: String = "")

data class FilaClienteUi(val nombre: String, val contacto: String, val correo: String, val pedidos: Int)

// Un pedido tal como se muestra en la lista y en el detalle.
// siguienteEstado es el texto del botón «Actualizar» (null si el pedido ya terminó).
data class PedidoUi(
    val numero: Int,
    val cliente: String,
    val detalle: String,
    val total: String,
    val estado: String,
    val siguienteEstado: String? = null,
    val sePuedeCancelar: Boolean = false,
    val enCamino: Boolean = false,
    val repartidor: String? = null,
    val direccion: String? = null,
    val notas: String? = null,
    val fecha: String = ""
) {
    // Texto que se envía con el intent implícito de compartir (ACTION_SEND)
    fun textoParaCompartir(): String = buildString {
        append("Pedido N° $numero · $cliente\n")
        append("$detalle\n")
        append("Total: $total · Estado: $estado")
        direccion?.let { append("\nEntrega en: $it") }
        repartidor?.let { append("\nRepartidor: $it") }
    }
}

// Pedido en preparación (formulario de la semana 8): cliente, cantidades, dirección y notas.
// Los errores se calculan en tiempo real, pero solo se muestran cuando el campo ya se tocó.
data class BorradorPedido(
    val correoCliente: String? = null,
    val cantidades: Map<String, Int> = emptyMap(),
    val total: String = formatearPesos(0),
    val direccion: String = "",
    val notas: String = "",
    val errorDireccion: String? = null,
    val errorNotas: String? = null
) {
    fun cantidadDe(producto: String): Int = cantidades[producto] ?: 0

    val tieneProductos: Boolean get() = cantidades.values.any { it > 0 }

    val puedeConfirmar: Boolean
        get() = correoCliente != null && tieneProductos && errorDireccion == null && errorNotas == null && direccion.isNotBlank()
}

data class ProductoUi(val nombre: String, val precio: String, val categoria: String, val ingredientes: String)

data class StockUi(val ingrediente: String, val unidades: Int)

data class RepartidorUi(
    val nombre: String,
    val telefono: String,
    val distancia: String,
    val disponible: Boolean,
    val pedidoEnCurso: Int?
)
