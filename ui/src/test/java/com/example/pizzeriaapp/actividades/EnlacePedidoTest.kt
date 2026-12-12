package com.example.pizzeriaapp.actividades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Validación del enlace externo que recibe el intent filter de DetallePedidoActivity.
class EnlacePedidoTest {

    @Test
    fun leeElNumeroDeUnEnlaceValido() {
        assertEquals(3, EnlacePedido.numero("pizzeriaapp://pedido/3"))
        assertEquals(12, EnlacePedido.numero("pizzeriaapp://pedido/12/"))
        assertEquals("pizzeriaapp://pedido/7", EnlacePedido.de(7))
    }

    @Test
    fun rechazaEnlacesConOtraFormaOValoresFueraDeRango() {
        listOf(
            null,
            "",
            "pizzeriaapp://pedido/",
            "pizzeriaapp://pedido/0",
            "pizzeriaapp://pedido/-4",
            "pizzeriaapp://pedido/abc",
            "pizzeriaapp://pedido/3?borrar=1",
            "pizzeriaapp://pedido/1234567",
            "https://pedido/3",
            "pizzeriaapp://cliente/3"
        ).forEach { assertNull("Debió rechazar: $it", EnlacePedido.numero(it)) }
    }
}
