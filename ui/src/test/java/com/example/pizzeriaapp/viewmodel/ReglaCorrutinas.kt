package com.example.pizzeriaapp.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

// Reemplaza el hilo principal por un despachador de prueba: viewModelScope corre en él
// y el tiempo virtual (delay) se avanza a mano con advanceTimeBy / advanceUntilIdle.
@OptIn(ExperimentalCoroutinesApi::class)
class ReglaCorrutinas(val despachador: TestDispatcher = StandardTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(despachador)
    override fun finished(description: Description) = Dispatchers.resetMain()
}
