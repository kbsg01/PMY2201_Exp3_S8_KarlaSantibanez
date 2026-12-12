package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido

// Mensaje de resumen de la pantalla inicial (Paso 5 de la actividad).
data class ResumenSistema(
    val totalClientes: Int,
    val totalPedidos: Int,
    val ultimoCliente: String?
) {
    fun mensaje(): String =
        "Clientes registrados: $totalClientes · Pedidos realizados: $totalPedidos · " +
            "Último cliente: ${ultimoCliente ?: "ninguno"}"

    companion object {
        val VACIO = ResumenSistema(0, 0, null)

        // El resumen se obtiene siempre a partir de los datos actuales (no se guarda aparte)
        fun de(clientes: List<Cliente>, pedidos: List<Pedido>) =
            ResumenSistema(clientes.size, pedidos.size, clientes.lastOrNull()?.nombre)
    }
}
