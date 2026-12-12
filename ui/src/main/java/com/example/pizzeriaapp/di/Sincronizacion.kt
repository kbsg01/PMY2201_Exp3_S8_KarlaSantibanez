package com.example.pizzeriaapp.di

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.time.LocalTime
import java.time.format.DateTimeFormatter

// Última sincronización de pedidos hecha por el Broadcast Receiver al conectarse a Wi-Fi.
// La pantalla principal la muestra; postValue permite actualizarla desde cualquier hilo.
object Sincronizacion {
    data class Registro(val hora: String, val pedidos: Int)

    private val _ultima = MutableLiveData<Registro?>(null)
    val ultima: LiveData<Registro?> = _ultima

    fun registrar(pedidos: Int, hora: LocalTime = LocalTime.now()) {
        _ultima.postValue(Registro(hora.format(DateTimeFormatter.ofPattern("HH:mm")), pedidos))
    }

    internal fun reiniciar() {
        _ultima.postValue(null)
    }
}
