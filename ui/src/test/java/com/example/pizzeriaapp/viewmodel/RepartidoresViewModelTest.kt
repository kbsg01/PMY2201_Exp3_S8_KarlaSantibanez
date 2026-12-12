package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RepartidoresViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    @Test
    fun listaDelMasCercanoAlMasLejanoConElPedidoQueLleva() = runTest(corrutinas.despachador) {
        val clientes = ClientesFalsos()
        val repartidores = RepartidoresFalsos()
        val pedidos = PedidosFalsos(clientes).apply {
            agregar().apply {
                cambiarEstado(EstadoPedido.EN_CAMINO)
                repartidor = "Valentina Reyes"
            }
        }
        repartidores.lista.first { it.nombre == "Valentina Reyes" }.disponible = false
        val vm = RepartidoresViewModel(repartidores, pedidos)

        vm.cargar()
        advanceUntilIdle()

        val lista = vm.lista.value!!
        assertEquals(listOf("Valentina Reyes", "Matías Soto", "Joaquín Pérez"), lista.map { it.nombre })
        assertEquals("1,1 km", lista.first().distancia)
        assertFalse(lista.first().disponible)
        assertEquals(1, lista.first().pedidoEnCurso)
        assertNull(lista[1].pedidoEnCurso)
    }
}
