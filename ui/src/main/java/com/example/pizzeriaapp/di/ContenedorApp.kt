package com.example.pizzeriaapp.di

import androidx.annotation.VisibleForTesting
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.pizzeriaapp.datos.fuente.AlmacenLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientes
import com.example.pizzeriaapp.datos.repositorio.RepositorioClientesLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidos
import com.example.pizzeriaapp.datos.repositorio.RepositorioPedidosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductosLocal
import com.example.pizzeriaapp.datos.repositorio.RepositorioRepartidores
import com.example.pizzeriaapp.datos.repositorio.RepositorioRepartidoresLocal
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.MainViewModel
import com.example.pizzeriaapp.viewmodel.PedidosViewModel
import com.example.pizzeriaapp.viewmodel.RegistroViewModel
import com.example.pizzeriaapp.viewmodel.RepartidoresViewModel

// Demora que simula la consulta a una base de datos; permite ver el indicador de progreso.
private const val LATENCIA_SIMULADA_MS = 900L

// Contenedor de dependencias manual (sin librerías, para mantenerlo simple - KISS).
// Es el único lugar que conoce las implementaciones concretas. Lo usan los ViewModels (por
// constructor) y también los componentes de Android que no tienen ViewModel: el Service, el
// Content Provider y el Broadcast Receiver. Así todos trabajan sobre los mismos datos.
object ContenedorApp {

    private class Repositorios(latenciaMs: Long) {
        private val almacen = AlmacenLocal(latenciaMs = latenciaMs)
        val clientes: RepositorioClientes = RepositorioClientesLocal(almacen)
        val productos: RepositorioProductos = RepositorioProductosLocal(almacen)
        val pedidos: RepositorioPedidos = RepositorioPedidosLocal(almacen, productos)
        val repartidores: RepositorioRepartidores = RepositorioRepartidoresLocal(almacen)
    }

    private var repositorios = Repositorios(LATENCIA_SIMULADA_MS)

    val clientes: RepositorioClientes get() = repositorios.clientes
    val productos: RepositorioProductos get() = repositorios.productos
    val pedidos: RepositorioPedidos get() = repositorios.pedidos
    val repartidores: RepositorioRepartidores get() = repositorios.repartidores

    val fabricaViewModels: ViewModelProvider.Factory = viewModelFactory {
        initializer { MainViewModel(clientes, pedidos) }
        initializer { RegistroViewModel(clientes, pedidos, productos, EventosPedidos) }
        initializer { ConsultaViewModel(productos) }
        initializer { PedidosViewModel(pedidos, EventosPedidos) }
        initializer { RepartidoresViewModel(repartidores, pedidos) }
    }

    // Las pruebas instrumentadas parten cada caso con los datos iniciales (y sin demora, si lo piden)
    @VisibleForTesting
    fun reiniciar(latenciaMs: Long = LATENCIA_SIMULADA_MS) {
        repositorios = Repositorios(latenciaMs)
        Sincronizacion.reiniciar()
    }
}
