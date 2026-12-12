package com.example.pizzeriaapp.datos.fuente

import com.example.pizzeriaapp.datos.catalogo.RegistroUnico
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Repartidor
import com.example.pizzeriaapp.datos.repositorio.DatosIniciales
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Fuente de datos local en memoria (simula una base de datos).
// Su única responsabilidad es guardar los datos y dar acceso exclusivo a ellos (SRP):
// no valida ni calcula nada. Si mañana se cambia por Room o una API, solo cambia esta clase.
class AlmacenLocal(
    private val despachador: CoroutineDispatcher = Dispatchers.IO,
    private val latenciaMs: Long = 400
) {
    private val mutex = Mutex()

    internal val clientes = RegistroUnico<Cliente>().apply { DatosIniciales.clientes().forEach { registrar(it) } }
    internal val pedidos = mutableListOf<Pedido>()
    internal val inventario: MutableMap<String, Int> = DatosIniciales.inventario()
    internal val repartidores: List<Repartidor> = DatosIniciales.repartidores()

    // Correlativo de pedidos (como una secuencia o columna AUTOINCREMENT de una base de datos)
    internal var ultimoNumeroPedido = 0

    // Ejecuta el bloque fuera del hilo principal, con la demora de una base de datos real
    // y sin que dos operaciones modifiquen las listas al mismo tiempo (Mutex).
    internal suspend fun <T> transaccion(bloque: AlmacenLocal.() -> T): T = withContext(despachador) {
        delay(latenciaMs)
        mutex.withLock { bloque() }
    }
}
