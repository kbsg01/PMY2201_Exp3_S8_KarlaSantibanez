package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

// Estado de carga reutilizable por los ViewModels (composición en vez de herencia).
// Publica el mensaje mientras hay operaciones en curso y null cuando terminan todas.
// Se usa siempre desde viewModelScope (hilo principal), por eso el contador no necesita sincronización.
class IndicadorCarga {
    private val _mensaje = MutableLiveData<String?>(null)
    val mensaje: LiveData<String?> = _mensaje

    private var operacionesActivas = 0

    suspend fun <T> mientras(mensaje: String, bloque: suspend () -> T): T {
        operacionesActivas++
        _mensaje.value = mensaje
        try {
            return bloque()
        } finally {
            operacionesActivas--
            if (operacionesActivas == 0) _mensaje.value = null
        }
    }
}
