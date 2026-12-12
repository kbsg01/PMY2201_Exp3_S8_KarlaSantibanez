package com.example.pizzeriaapp.utilidades

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilidadesTest {

    @Test
    fun formateaPesosChilenos() {
        assertEquals("\$12.990", formatearPesos(12990))
        assertEquals("\$990", formatearPesos(990))
    }

    @Test
    fun normalizaTelefonosChilenos() {
        assertEquals("+56 (987) 654-321", formatearTelefono("+56 9 8765 4321"))
        assertNull(formatearTelefono("abc123"))
    }

    @Test
    fun validaNombres() {
        assertTrue(esNombreValido("María José O'Higgins"))
        assertFalse(esNombreValido("A"))
        assertFalse(esNombreValido("Robert'); DROP TABLE--"))
        assertEquals("Ana Morales", normalizarNombre("  Ana   Morales "))
    }

    @Test
    fun erroresDeClienteListaCadaCampoInvalido() {
        assertTrue(erroresDeCliente("Ana Morales", "+56 9 8765 4321", "ana@correo.cl").isEmpty())
        assertEquals(3, erroresDeCliente("", "12", "sin-arroba").size)
    }

    @Test
    fun intentarConvierteExcepcionesEnError() {
        val ok = intentar { ingresarPrecio("1500") }
        val error = intentar { ingresarPrecio("-5") }
        assertEquals(Resultado.Exito(1500), ok)
        assertTrue(error is Resultado.Error)
        assertEquals(Resultado.Exito(3000), ok.mapear { it * 2 })
    }

    @Test
    fun validaLaDireccionDeEntregaYLasNotas() {
        assertEquals("Ingresa la dirección de entrega.", errorDeDireccion("   "))
        assertEquals("La dirección es muy corta.", errorDeDireccion("A 1"))
        assertTrue(errorDeDireccion("Av. Matta")!!.contains("numeración"))
        assertTrue(errorDeDireccion("Calle 1 " + "x".repeat(LARGO_MAXIMO_DIRECCION))!!.contains("120"))
        assertNull(errorDeDireccion("  Av. Matta 1250, depto 302 "))

        assertNull(errorDeNotas(""))
        assertNotNull(errorDeNotas("x".repeat(LARGO_MAXIMO_NOTAS + 1)))
        // Ambos opcionales en el Modelo: null significa que no se ingresaron
        assertTrue(erroresDeEntrega(null, null).isEmpty())
        assertEquals(2, erroresDeEntrega("Av", "x".repeat(300)).size)
    }
}

