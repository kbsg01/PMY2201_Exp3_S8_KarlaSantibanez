package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.utilidades.Resultado

// Contratos del Modelo (MVVM). Los ViewModels dependen de estas interfaces y no de una
// implementación concreta (principio de inversión de dependencias, la D de SOLID).
// Cada interfaz tiene una sola área de responsabilidad (segregación de interfaces, la I de SOLID).

interface RepositorioClientes {
    suspend fun obtenerClientes(): List<Cliente>
    suspend fun registrarCliente(nombre: String, telefono: String, correo: String): Resultado<Cliente>
}

interface RepositorioProductos {
    fun obtenerMenu(): List<Producto>
    suspend fun obtenerInventario(): Map<String, Int>
}

interface RepositorioPedidos {
    suspend fun obtenerPedidos(): List<Pedido>

    suspend fun obtenerPedido(numero: Int): Pedido?

    // cantidades: nombre del producto -> unidades pedidas (0 = no se pide)
    suspend fun registrarPedido(
        correoCliente: String,
        cantidades: Map<String, Int>,
        direccion: String? = null,
        notas: String? = null
    ): Resultado<Pedido>

    // Pasa el pedido a su siguiente estado. Al salir «En camino» se le asigna un repartidor.
    suspend fun avanzarEstado(numero: Int): Resultado<Pedido>

    suspend fun cancelarPedido(numero: Int): Resultado<Pedido>

    // Envía los pedidos al servidor central (simulado). Devuelve cuántos pedidos se sincronizaron.
    suspend fun sincronizar(): Int
}

interface RepositorioRepartidores {
    suspend fun obtenerRepartidores(): List<Repartidor>
}
