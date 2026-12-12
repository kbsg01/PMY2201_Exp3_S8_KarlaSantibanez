package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    private val clientes = ClientesFalsos()
    private val pedidos = PedidosFalsos(clientes).apply {
        agregar(cantidades = mapOf("Margarita" to 2))
        agregar(cliente = clientes.lista.last(), cantidades = mapOf("Pepperoni" to 1))
    }
    private val avisos = AvisosFalsos()
    // lazy: el init del ViewModel lanza una corrutina y Dispatchers.Main debe estar reemplazado antes (ReglaCorrutinas)
    private val vm by lazy { PedidosViewModel(pedidos, avisos) }

    @Test
    fun antesDeCargarLaListaEsNullYLuegoMuestraLosMasRecientesPrimero() = runTest(corrutinas.despachador) {
        assertNull(vm.lista.value)
        vm.cargar()
        advanceTimeBy(50)
        assertEquals(MensajesCarga.CARGANDO_PEDIDOS, vm.mensajeCarga.value)
        advanceUntilIdle()

        val lista = vm.lista.value!!
        assertEquals(listOf(2, 1), lista.map { it.numero })
        assertEquals("Diego Fuentes", lista.first().cliente) // título de la tarjeta
        assertEquals("En preparación", lista.first().estado) // descripción
        assertEquals("Listo", lista.first().siguienteEstado) // texto del botón «Actualizar»
        assertTrue(lista.first().sePuedeCancelar)
    }

    @Test
    fun actualizarHastaEnCaminoPideIniciarElServiceYRefrescaLaLista() = runTest(corrutinas.despachador) {
        vm.cargar()
        advanceUntilIdle()

        vm.avanzarEstado(1) // En preparación -> Listo
        advanceUntilIdle()
        assertNull(vm.salioAReparto.value)
        assertEquals("Listo", vm.lista.value!!.first { it.numero == 1 }.estado)

        vm.avanzarEstado(1) // Listo -> En camino
        advanceUntilIdle()
        assertEquals(1, vm.salioAReparto.value)
        val enCamino = vm.lista.value!!.first { it.numero == 1 }
        assertTrue(enCamino.enCamino)
        assertFalse(enCamino.sePuedeCancelar)
        assertEquals("Valentina Reyes", enCamino.repartidor)
        assertEquals(listOf(1, 1), avisos.emitidos)

        vm.repartoIniciado()
        assertNull(vm.salioAReparto.value)
    }

    @Test
    fun cancelarUnPedidoEnCaminoMuestraElErrorDelModelo() = runTest(corrutinas.despachador) {
        vm.avanzarEstado(2)
        vm.avanzarEstado(2)
        advanceUntilIdle()
        vm.cancelar(2)
        advanceUntilIdle()
        assertTrue(vm.aviso.value!!.contains("ya no se puede cancelar"))

        vm.descartarAviso()
        vm.cancelar(1)
        advanceUntilIdle()
        assertEquals("Pedido N° 1: cancelado.", vm.aviso.value)
        assertNull(vm.lista.value!!.first { it.numero == 1 }.siguienteEstado)
    }

    @Test
    fun elDetalleSeActualizaCuandoOtroComponenteCambiaElPedido() = runTest(corrutinas.despachador) {
        vm.cargarDetalle(2)
        advanceUntilIdle()
        assertEquals("Diego Fuentes", vm.detalle.value!!.cliente)
        assertEquals("Av. Matta 1250", vm.detalle.value!!.direccion)

        // El Service u otra pantalla cambia el pedido y avisa
        pedidos.lista.first { it.numero == 2 }.cambiarEstado(EstadoPedido.EN_CAMINO)
        avisos.avisarCambio(2)
        advanceUntilIdle()
        assertTrue(vm.detalle.value!!.enCamino)

        // La confirmación desde el enlace externo marca el pedido como entregado
        vm.confirmarEntrega(2)
        advanceUntilIdle()
        assertEquals("Entregado", vm.detalle.value!!.estado)

        // Volver a confirmar no aplica: ya no está en camino
        vm.confirmarEntrega(2)
        assertTrue(vm.aviso.value!!.contains("no está en camino"))
    }

    @Test
    fun unPedidoInexistenteSeInformaComoNoEncontrado() = runTest(corrutinas.despachador) {
        vm.cargarDetalle(99)
        advanceUntilIdle()
        assertNull(vm.detalle.value)
        assertTrue(vm.detalleNoEncontrado.value!!)
    }

    @Test
    fun elTextoParaCompartirIncluyeLosDatosDelPedido() = runTest(corrutinas.despachador) {
        vm.cargar()
        advanceUntilIdle()
        val texto = vm.lista.value!!.first { it.numero == 1 }.textoParaCompartir()
        assertTrue(texto.startsWith("Pedido N° 1 · Ana Morales"))
        assertTrue(texto.contains("2 x Margarita"))
        assertTrue(texto.contains("Entrega en: Av. Matta 1250"))
    }
}
