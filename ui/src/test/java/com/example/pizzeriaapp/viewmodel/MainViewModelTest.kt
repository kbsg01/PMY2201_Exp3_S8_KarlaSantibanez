package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    private val clientes = ClientesFalsos()
    private val pedidos = PedidosFalsos(clientes)

    @Test
    fun alIniciarMuestraProgresoYLuegoElResumen() = runTest(corrutinas.despachador) {
        val vm = MainViewModel(clientes, pedidos)
        advanceTimeBy(50)
        assertEquals(MensajesCarga.CARGANDO_DATOS, vm.mensajeCarga.value)

        advanceUntilIdle()
        assertNull(vm.mensajeCarga.value)
        assertEquals(ResumenSistema(2, 0, "Diego Fuentes"), vm.resumen.value)
    }

    @Test
    fun actualizarResumenIncluyeLoRegistradoEnOtrasActivities() = runTest(corrutinas.despachador) {
        val vm = MainViewModel(clientes, pedidos)
        advanceUntilIdle()

        // Simula lo que se registró en ClientesActivity y PedidosActivity
        clientes.lista.add(Cliente("Camila Rojas", "+56 9 1234 5678", "camila@duocuc.cl"))
        pedidos.agregar()

        vm.actualizarResumen()
        advanceTimeBy(50)
        assertEquals(MensajesCarga.GENERANDO_RESUMEN, vm.mensajeCarga.value)
        advanceUntilIdle()
        assertEquals(ResumenSistema(3, 1, "Camila Rojas"), vm.resumen.value)
    }
}
