package com.example.pizzeriaapp.datos

import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.logica.armarProductos
import com.example.pizzeriaapp.datos.logica.totalEstimado
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.repositorio.DatosIniciales
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientesLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioRepartidoresLocal
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

// Pruebas del Modelo: los tres repositorios comparten el mismo almacén (como una base de datos)
// y se prueban sin latencia y sin Android.
class RepositoriosLocalesTest {

    private val almacen = AlmacenLocal(despachador = Dispatchers.Default, latenciaMs = 0)
    private val clientes = RepositorioClientesLocal(almacen)
    private val productos = RepositorioProductosLocal(almacen)
    private val pedidos = RepositorioPedidosLocal(almacen, productos, hoy = { LocalDate.of(2026, 12, 3) })

    @Test
    fun resumenInicialYActualizacionDinamica() = runBlocking {
        val inicial = ResumenSistema.de(clientes.obtenerClientes(), pedidos.obtenerPedidos())
        assertEquals(ResumenSistema(2, 0, "Diego Fuentes"), inicial)

        val camila = clientes.registrarCliente("  Camila   Rojas ", "+56 9 1234 5678", "Camila.Rojas@duocuc.cl")
        assertEquals("Camila Rojas", (camila as Resultado.Exito).valor.nombre)

        val pedido = pedidos.registrarPedido("camila.rojas@duocuc.cl", mapOf("Pepperoni" to 2, "Bebida 1,5 L" to 1))
        assertEquals(3, (pedido as Resultado.Exito).valor.productos.size)
        assertEquals(6, productos.obtenerInventario()["pepperoni"])

        val final = ResumenSistema.de(clientes.obtenerClientes(), pedidos.obtenerPedidos())
        assertTrue(final.mensaje().contains("Clientes registrados: 3 · Pedidos realizados: 1 · Último cliente: Camila Rojas"))
    }

    @Test
    fun rechazaClientesInvalidosODuplicados() = runBlocking {
        val invalido = clientes.registrarCliente("", "123", "correo")
        assertEquals(3, (invalido as Resultado.Error).mensajes.size)

        val duplicado = clientes.registrarCliente("Otra Ana", "+56 9 1111 2222", "ANA.MORALES@gmail.com")
        assertTrue((duplicado as Resultado.Error).mensajes.single().contains("Ya existe"))
        assertEquals(2, clientes.obtenerClientes().size)
    }

    @Test
    fun rechazaPedidosSinProductosOSinStock() = runBlocking {
        assertTrue(pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 0)) is Resultado.Error)
        assertTrue(pedidos.registrarPedido("nadie@correo.cl", mapOf("Margarita" to 1)) is Resultado.Error)

        // Solo hay 2 unidades de aceitunas: la tercera Veggie no se puede preparar.
        val sinStock = pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Veggie" to 3)) as Resultado.Error
        assertTrue(sinStock.mensajes.first().contains("ingredientes insuficientes"))
        assertEquals(0, pedidos.obtenerPedidos().size)
    }

    @Test
    fun registrosConcurrentesNoSePierden() = runBlocking {
        (1..20).map {
            async(Dispatchers.Default) { pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Bebida 1,5 L" to 1)) }
        }.awaitAll()
        assertEquals(20, pedidos.obtenerPedidos().size)
    }

    @Test
    fun armadoYTotalEstimadoSonLogicaPura() {
        val menu = DatosIniciales.menu
        assertTrue(armarProductos(menu, mapOf("Margarita" to 101)) is Resultado.Error)
        assertTrue(armarProductos(menu, mapOf("Calzone" to 1)) is Resultado.Error)
        assertEquals(2, (armarProductos(menu, mapOf("Margarita" to 2)) as Resultado.Exito).valor.size)

        assertEquals(0, totalEstimado(menu, emptyMap(), null))
        assertTrue(totalEstimado(menu, mapOf("Margarita" to 1), null) > 7990) // incluye IVA
    }

    // --- Semana 8: correlativo, ciclo de estados, repartidores y datos de entrega ---

    @Test
    fun cicloDeEstadosConRepartidorAsignadoYLiberado() = runBlocking {
        val repartidores = RepositorioRepartidoresLocal(almacen)
        val pedido = (pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 1), "Av. Matta 1250", "Sin cebolla") as Resultado.Exito).valor
        assertEquals(1, pedido.numero)
        assertEquals("Av. Matta 1250", pedido.direccion)
        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)

        assertEquals(EstadoPedido.LISTO, (pedidos.avanzarEstado(1) as Resultado.Exito).valor.estado)
        val enCamino = (pedidos.avanzarEstado(1) as Resultado.Exito).valor
        assertEquals(EstadoPedido.EN_CAMINO, enCamino.estado)
        // Se asigna la repartidora disponible más cercana (Valentina, 1,1 km)
        assertEquals("Valentina Reyes", enCamino.repartidor)
        assertFalse(repartidores.obtenerRepartidores().first().disponible)

        assertEquals(EstadoPedido.ENTREGADO, (pedidos.avanzarEstado(1) as Resultado.Exito).valor.estado)
        assertTrue(repartidores.obtenerRepartidores().first().disponible)

        // Un pedido entregado ya no avanza ni se cancela
        assertTrue(pedidos.avanzarEstado(1) is Resultado.Error)
        assertTrue(pedidos.cancelarPedido(1) is Resultado.Error)
        assertEquals(1, pedidos.sincronizar())
    }

    @Test
    fun soloSeCancelaAntesDeSalirAReparto() = runBlocking {
        pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 1))
        pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 1))
        assertEquals(listOf(1, 2), pedidos.obtenerPedidos().map { it.numero }) // correlativo

        assertEquals(EstadoPedido.CANCELADO, (pedidos.cancelarPedido(1) as Resultado.Exito).valor.estado)
        pedidos.avanzarEstado(2)
        pedidos.avanzarEstado(2)
        val error = pedidos.cancelarPedido(2) as Resultado.Error
        assertTrue(error.mensajes.single().contains("ya no se puede cancelar"))
        assertTrue(pedidos.cancelarPedido(99) is Resultado.Error)
        assertEquals(2, pedidos.obtenerPedido(2)?.numero)
    }

    @Test
    fun sinRepartidoresDisponiblesElPedidoNoSaleAReparto() = runBlocking {
        repeat(4) { pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Bebida 1,5 L" to 1)) }
        (1..4).forEach { pedidos.avanzarEstado(it) } // todos quedan «Listo»
        (1..3).forEach { assertTrue(pedidos.avanzarEstado(it) is Resultado.Exito) } // 3 repartidores
        val sinRepartidor = pedidos.avanzarEstado(4) as Resultado.Error
        assertTrue(sinRepartidor.mensajes.single().contains("No hay repartidores"))
        assertEquals(EstadoPedido.LISTO, pedidos.obtenerPedido(4)?.estado)
    }

    @Test
    fun rechazaDatosDeEntregaInvalidos() = runBlocking {
        val sinNumero = pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 1), "Av. Matta") as Resultado.Error
        assertTrue(sinNumero.mensajes.single().contains("numeración"))
        val notasLargas = pedidos.registrarPedido("ana.morales@gmail.com", mapOf("Margarita" to 1), "Av. Matta 1250", "x".repeat(201)) as Resultado.Error
        assertTrue(notasLargas.mensajes.single().contains("200"))
        assertEquals(0, pedidos.obtenerPedidos().size)
    }
}
