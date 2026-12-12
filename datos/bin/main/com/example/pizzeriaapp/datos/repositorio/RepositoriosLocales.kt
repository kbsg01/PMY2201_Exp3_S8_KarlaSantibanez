package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.catalogo.aceptarPedido
import com.example.pizzeriaapp.datos.catalogo.pasosReabastecimiento
import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.logica.armarProductos
import com.example.pizzeriaapp.datos.logica.asignarRepartidor
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.utilidades.Resultado
import com.example.pizzeriaapp.utilidades.erroresDeCliente
import com.example.pizzeriaapp.utilidades.erroresDeEntrega
import com.example.pizzeriaapp.utilidades.normalizarNombre
import java.time.LocalDate

// Implementaciones de los repositorios sobre el almacén local. Son intermediarias entre los datos
// y los ViewModels: aplican las reglas de negocio y devuelven Resultado (éxito o lista de errores).

class RepositorioClientesLocal(private val almacen: AlmacenLocal) : RepositorioClientes {

    override suspend fun obtenerClientes(): List<Cliente> = almacen.transaccion { clientes.listar() }

    override suspend fun registrarCliente(nombre: String, telefono: String, correo: String): Resultado<Cliente> =
        almacen.transaccion {
            val errores = erroresDeCliente(nombre, telefono, correo)
            if (errores.isNotEmpty()) return@transaccion Resultado.Error(errores)

            val correoNormalizado = correo.trim().lowercase()
            if (clientes.listar().any { it.correo == correoNormalizado }) {
                return@transaccion Resultado.Error("Ya existe un cliente con el correo $correoNormalizado.")
            }
            val cliente = Cliente(normalizarNombre(nombre), telefono, correoNormalizado)
            clientes.registrar(cliente)
            Resultado.Exito(cliente)
        }
}

class RepositorioProductosLocal(private val almacen: AlmacenLocal) : RepositorioProductos {

    override fun obtenerMenu(): List<Producto> = DatosIniciales.menu

    override suspend fun obtenerInventario(): Map<String, Int> = almacen.transaccion { inventario.toMap() }
}

class RepositorioPedidosLocal(
    private val almacen: AlmacenLocal,
    private val productos: RepositorioProductos,
    private val hoy: () -> LocalDate = { LocalDate.now() }
) : RepositorioPedidos {

    override suspend fun obtenerPedidos(): List<Pedido> = almacen.transaccion { pedidos.toList() }

    override suspend fun obtenerPedido(numero: Int): Pedido? = almacen.transaccion { pedidos.find { it.numero == numero } }

    override suspend fun registrarPedido(
        correoCliente: String,
        cantidades: Map<String, Int>,
        direccion: String?,
        notas: String?
    ): Resultado<Pedido> =
        almacen.transaccion {
            val cliente = clientes.listar().find { it.correo == correoCliente }
                ?: return@transaccion Resultado.Error("Selecciona un cliente registrado.")

            // La dirección y las notas son opcionales, pero si vienen deben ser válidas
            val erroresEntrega = erroresDeEntrega(direccion, notas)
            if (erroresEntrega.isNotEmpty()) return@transaccion Resultado.Error(erroresEntrega)

            // Validar cantidades y convertirlas en productos es lógica pura de :datos/logica
            val productosPedidos = when (val armado = armarProductos(productos.obtenerMenu(), cantidades)) {
                is Resultado.Exito -> armado.valor
                is Resultado.Error -> return@transaccion armado
            }

            val pedido = Pedido(
                cliente = cliente,
                productos = productosPedidos,
                fecha = hoy(),
                numero = ultimoNumeroPedido + 1,
                direccion = direccion?.trim()?.takeIf { it.isNotEmpty() },
                notas = notas?.trim()?.takeIf { it.isNotEmpty() }
            )
            val resultado = aceptarPedido(pedido, inventario) // valida y descuenta ingredientes
            if (!resultado.aceptado) return@transaccion Resultado.Error(pasosReabastecimiento(resultado.faltantes))

            ultimoNumeroPedido = pedido.numero
            pedidos.add(pedido)
            Resultado.Exito(pedido)
        }

    override suspend fun avanzarEstado(numero: Int): Resultado<Pedido> =
        almacen.transaccion {
            val pedido = pedidos.find { it.numero == numero }
                ?: return@transaccion Resultado.Error("No existe el pedido N° $numero.")
            val siguiente = pedido.estado.siguiente()
                ?: return@transaccion Resultado.Error("El pedido N° $numero ya está ${pedido.estado.etiqueta.lowercase()}.")

            when (siguiente) {
                EstadoPedido.EN_CAMINO -> {
                    // asignarRepartidor elige al disponible más cercano y cambia el estado a «En camino»
                    val repartidor = asignarRepartidor(pedido, repartidores)
                        ?: return@transaccion Resultado.Error("No hay repartidores disponibles en este momento.")
                    pedido.repartidor = repartidor.nombre
                }
                EstadoPedido.ENTREGADO -> {
                    pedido.cambiarEstado(EstadoPedido.ENTREGADO)
                    liberarRepartidor(pedido)
                }
                else -> pedido.cambiarEstado(siguiente)
            }
            Resultado.Exito(pedido)
        }

    override suspend fun cancelarPedido(numero: Int): Resultado<Pedido> =
        almacen.transaccion {
            val pedido = pedidos.find { it.numero == numero }
                ?: return@transaccion Resultado.Error("No existe el pedido N° $numero.")
            if (!pedido.estado.sePuedeCancelar) {
                return@transaccion Resultado.Error("El pedido N° $numero está ${pedido.estado.etiqueta.lowercase()} y ya no se puede cancelar.")
            }
            pedido.cambiarEstado(EstadoPedido.CANCELADO)
            Resultado.Exito(pedido)
        }

    override suspend fun sincronizar(): Int = almacen.transaccion { pedidos.size }

    private fun AlmacenLocal.liberarRepartidor(pedido: Pedido) {
        repartidores.find { it.nombre == pedido.repartidor }?.disponible = true
    }
}

class RepositorioRepartidoresLocal(private val almacen: AlmacenLocal) : RepositorioRepartidores {

    override suspend fun obtenerRepartidores(): List<Repartidor> = almacen.transaccion { repartidores.sortedBy { it.distanciaKm } }
}
