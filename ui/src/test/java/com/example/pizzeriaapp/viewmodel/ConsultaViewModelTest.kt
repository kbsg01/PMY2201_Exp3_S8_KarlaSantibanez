package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConsultaViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    @Test
    fun preparaElMenuYElInventarioParaMostrarse() = runTest(corrutinas.despachador) {
        val vm = ConsultaViewModel(ProductosFalsos())
        val margarita = vm.menu.first()
        assertEquals("Margarita", margarita.nombre)
        assertEquals("Pizza", margarita.categoria)
        assertEquals("masa, salsa de tomate, queso mozzarella, albahaca", margarita.ingredientes)

        vm.cargar()
        advanceUntilIdle()
        assertEquals(listOf(StockUi("Masa", 20), StockUi("Aceitunas", 2)), vm.inventario.value)
    }
}
