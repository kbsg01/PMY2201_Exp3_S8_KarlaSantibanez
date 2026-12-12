package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.repositorio.DatosIniciales
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.datos.repositorio.RepositorioRepartidores
import com.example.pizzeriaapp.di.AvisosPedidos
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

// Repositorios falsos para probar los ViewModels sin el Modelo real.
// Son posibles porque los ViewModels dependen de interfaces (DIP).

class ClientesFalsos(iniciales: List<Cliente> = DatosIniciales.clientes()) : RepositorioClientes {
    val lista = iniciales.toMutableList()
    var errorAlRegistrar: List<String>? = null

    override suspend fun obtenerClientes(): List<Cliente> {
        delay(100) // simula la demora de la fuente de datos
        return lista.toList()
    }

    override suspend fun registrarCliente(nombre: String, telefono: String, correo: String): Resultado<Cliente> {
        delay(100)
        errorAlRegistrar?.let { return Resultado.Error(it) }
        return Cliente(nombre, telefono, correo).also { lista.add(it) }.let { Resultado.Exito(it) }
    }
}

class PedidosFalsos(private val clientes: ClientesFalsos) : RepositorioPedidos {
    val lista = mutableListOf<Pedido>()
    var ultimasCantidades: Map<String, Int>? = null
    var ultimaDireccion: String? = null
    var sincronizaciones = 0

    override suspend fun obtenerPedidos(): List<Pedido> {
        delay(100)
        return lista.toList()
    }

    override suspend fun obtenerPedido(numero: Int): Pedido? {
        delay(100)
        return lista.find { it.numero == numero }
    }

    override suspend fun registrarPedido(
        correoCliente: String,
        cantidades: Map<String, Int>,
        direccion: String?,
        notas: String?
    ): Resultado<Pedido> {
        delay(100)
        ultimasCantidades = cantidades
        ultimaDireccion = direccion
        return Resultado.Exito(agregar(clientes.lista.first { it.correo == correoCliente }, cantidades, direccion, notas))
    }

    override suspend fun avanzarEstado(numero: Int): Resultado<Pedido> {
        delay(100)
        val pedido = lista.find { it.numero == numero } ?: return Resultado.Error("No existe el pedido N° $numero.")
        val siguiente = pedido.estado.siguiente() ?: return Resultado.Error("El pedido N° $numero ya terminó.")
        pedido.cambiarEstado(siguiente)
        if (siguiente == EstadoPedido.EN_CAMINO) pedido.repartidor = "Valentina Reyes"
        return Resultado.Exito(pedido)
    }

    override suspend fun cancelarPedido(numero: Int): Resultado<Pedido> {
        delay(100)
        val pedido = lista.find { it.numero == numero } ?: return Resultado.Error("No existe el pedido N° $numero.")
        if (!pedido.estado.sePuedeCancelar) return Resultado.Error("El pedido N° $numero ya no se puede cancelar.")
        pedido.cambiarEstado(EstadoPedido.CANCELADO)
        return Resultado.Exito(pedido)
    }

    override suspend fun sincronizar(): Int {
        delay(100)
        sincronizaciones++
        return lista.size
    }

    // Atajo para preparar datos en las pruebas sin pasar por el tiempo virtual
    fun agregar(
        cliente: Cliente = clientes.lista.first(),
        cantidades: Map<String, Int> = mapOf("Margarita" to 1),
        direccion: String? = "Av. Matta 1250",
        notas: String? = null
    ): Pedido {
        val productos = cantidades.flatMap { (nombre, n) -> List(n) { DatosIniciales.menu.first { it.nombre == nombre } } }
        return Pedido(cliente, productos, numero = lista.size + 1, direccion = direccion, notas = notas).also { lista.add(it) }
    }
}

class ProductosFalsos : RepositorioProductos {
    override fun obtenerMenu(): List<Producto> = DatosIniciales.menu
    override suspend fun obtenerInventario(): Map<String, Int> {
        delay(100)
        return mapOf("masa" to 20, "aceitunas" to 2)
    }
}

class RepartidoresFalsos : RepositorioRepartidores {
    val lista = DatosIniciales.repartidores()
    override suspend fun obtenerRepartidores(): List<Repartidor> {
        delay(100)
        return lista.sortedBy { it.distanciaKm }
    }
}

// Avisos de cambio en memoria: registran lo emitido y lo reenvían a quien escucha
class AvisosFalsos : AvisosPedidos {
    val emitidos = mutableListOf<Int>()
    private val flujo = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    override val cambios: SharedFlow<Int> = flujo

    override fun avisarCambio(numeroPedido: Int) {
        emitidos += numeroPedido
        flujo.tryEmit(numeroPedido)
    }
}
