package com.example.pizzeriaapp.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientesLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioRepartidoresLocal
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Prueba de integración Modelo ↔ ViewModels: todos usan los repositorios reales sobre un mismo
// almacén, como en la app. Recorre el flujo completo de un pedido entre las distintas Activities.
@OptIn(ExperimentalCoroutinesApi::class)
class IntegracionModeloViewModelTest {

    @get:Rule val liveDataSincrono = InstantTaskExecutorRule()
    @get:Rule val corrutinas = ReglaCorrutinas()

    private val almacen = AlmacenLocal(despachador = corrutinas.despachador, latenciaMs = 900)
    private val clientes = RepositorioClientesLocal(almacen)
    private val productos = RepositorioProductosLocal(almacen)
    private val pedidos = RepositorioPedidosLocal(almacen, productos)
    private val repartidores = RepositorioRepartidoresLocal(almacen)
    private val avisos = AvisosFalsos()

    @Test
    fun flujoCompletoDeUnPedidoEntreActivities() = runTest(corrutinas.despachador) {
        val main = MainViewModel(clientes, pedidos)
        val registro = RegistroViewModel(clientes, pedidos, productos, avisos)
        val listaPedidos = PedidosViewModel(pedidos, avisos)
        val consulta = ConsultaViewModel(productos)
        val equipo = RepartidoresViewModel(repartidores, pedidos)
        advanceUntilIdle()
        assertEquals(ResumenSistema(2, 0, "Diego Fuentes"), main.resumen.value)

        // ClientesActivity: registro de una clienta (el Modelo normaliza nombre y correo)
        registro.cambiarNombre("  camila   rojas ")
        registro.cambiarTelefono("+56 9 1234 5678")
        registro.cambiarCorreo("Camila.Rojas@duocuc.cl")
        registro.registrarCliente()
        advanceUntilIdle()
        assertEquals("camila rojas", registro.listaClientes.value!!.first().nombre.lowercase())

        // FormularioPedidoActivity: 2 Pepperoni para la nueva clienta (se propone por defecto)
        registro.cambiarCantidad("Pepperoni", 2)
        registro.cambiarDireccion("Av. Matta 1250")
        registro.registrarPedido()
        advanceUntilIdle()
        assertEquals(1, registro.pedidoRegistrado.value)

        // PedidosActivity se entera por el aviso, sin recargar a mano
        assertEquals("En preparación", listaPedidos.lista.value!!.single().estado)

        // Actualizar hasta «En camino»: se asigna la repartidora más cercana
        listaPedidos.avanzarEstado(1)
        advanceUntilIdle()
        listaPedidos.avanzarEstado(1)
        advanceUntilIdle()
        assertEquals(1, listaPedidos.salioAReparto.value)
        assertEquals("Valentina Reyes", listaPedidos.lista.value!!.single().repartidor)
        equipo.cargar()
        advanceUntilIdle()
        assertEquals(1, equipo.lista.value!!.first { it.nombre == "Valentina Reyes" }.pedidoEnCurso)

        // Entrega: el pedido termina y la repartidora queda disponible de nuevo
        listaPedidos.avanzarEstado(1)
        advanceUntilIdle()
        assertEquals("Entregado", listaPedidos.lista.value!!.single().estado)
        equipo.cargar()
        advanceUntilIdle()
        assertTrue(equipo.lista.value!!.first { it.nombre == "Valentina Reyes" }.disponible)

        // MainActivity al volver: el resumen incluye ambos registros
        main.actualizarResumen()
        advanceUntilIdle()
        assertTrue(main.resumen.value!!.mensaje().contains("Clientes registrados: 3 · Pedidos realizados: 1"))

        // ProductosActivity: inventario descontado (8 - 2 pepperoni)
        consulta.cargar()
        advanceUntilIdle()
        assertEquals(6, consulta.inventario.value!!.first { it.ingrediente == "Pepperoni" }.unidades)
    }

    @Test
    fun losErroresDeValidacionDelModeloLleganAlFormulario() = runTest(corrutinas.despachador) {
        val registro = RegistroViewModel(clientes, pedidos, productos, avisos)
        registro.cambiarCorreo("ana.morales@gmail.com")
        registro.cambiarNombre("Ana Morales")
        registro.cambiarTelefono("+56 9 1111 2222")
        registro.registrarCliente()
        advanceUntilIdle()
        assertTrue(registro.aviso.value!!.lineas.single().contains("Ya existe un cliente"))
    }
}
