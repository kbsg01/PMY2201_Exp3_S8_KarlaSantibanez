package com.example.pizzeriaapp.componentes

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.di.ContenedorApp
import kotlinx.coroutines.runBlocking

// Content Provider de solo lectura que comparte los pedidos con otras aplicaciones autorizadas
// (por ejemplo, una app de cocina o de reparto de la misma empresa). La lectura está protegida
// con el permiso de firma LEER_PEDIDOS (ver AndroidManifest). Insertar, actualizar o borrar
// desde fuera no está permitido: los pedidos solo cambian dentro de la app.
class PedidosProvider : ContentProvider() {

    private val rutas = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(ContratoPedidos.AUTORIDAD, ContratoPedidos.RUTA_PEDIDOS, LISTA)
        addURI(ContratoPedidos.AUTORIDAD, "${ContratoPedidos.RUTA_PEDIDOS}/#", PEDIDO)
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val ruta = rutas.match(uri)
        require(ruta != UriMatcher.NO_MATCH) { "URI no soportada: $uri" }
        val columnas = validarColumnas(projection)
        val estado = estadoFiltrado(selection, selectionArgs)

        // query() se ejecuta en un hilo del binder (o en el hilo de quien llama, dentro de la app),
        // nunca en el hilo principal de la app que lo publica; por eso se puede esperar al repositorio.
        val pedidos = runBlocking { ContenedorApp.pedidos.obtenerPedidos() }
            .filter { ruta == LISTA || it.numero.toLong() == uri.lastPathSegment?.toLongOrNull() }
            .filter { estado == null || it.estado.etiqueta.equals(estado, ignoreCase = true) }
            .sortedBy { it.numero }

        return MatrixCursor(columnas, pedidos.size).apply {
            pedidos.forEach { pedido -> addRow(columnas.map { valor(pedido, it) }) }
            // Quien observe esta URI recibe un aviso cuando cambian los pedidos (notifyChange)
            setNotificationUri(context?.contentResolver, ContratoPedidos.URI_PEDIDOS)
        }
    }

    override fun getType(uri: Uri): String? = when (rutas.match(uri)) {
        LISTA -> ContratoPedidos.TIPO_LISTA
        PEDIDO -> ContratoPedidos.TIPO_PEDIDO
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = soloLectura()

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = soloLectura()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = soloLectura()

    private fun soloLectura(): Nothing = throw UnsupportedOperationException("El proveedor de pedidos es de solo lectura.")

    // Solo se aceptan columnas del contrato: evita que se pidan datos que no existen
    private fun validarColumnas(projection: Array<out String>?): Array<String> {
        if (projection == null) return ContratoPedidos.Columnas.TODAS
        val desconocidas = projection.filterNot { it in ContratoPedidos.Columnas.TODAS }
        require(desconocidas.isEmpty()) { "Columnas no válidas: $desconocidas" }
        return arrayOf(*projection)
    }

    // No hay SQL detrás: la única selección aceptada es la del contrato, con su argumento.
    // Cualquier otra se rechaza en vez de interpretarse (sin riesgo de inyección).
    private fun estadoFiltrado(selection: String?, args: Array<out String>?): String? {
        if (selection.isNullOrBlank()) return null
        require(selection.trim() == ContratoPedidos.SELECCION_POR_ESTADO && args?.size == 1) {
            "Selección no soportada. Usa \"${ContratoPedidos.SELECCION_POR_ESTADO}\" con un argumento."
        }
        return args[0]
    }

    private fun valor(pedido: Pedido, columna: String): Any? = when (columna) {
        ContratoPedidos.Columnas.ID -> pedido.numero
        ContratoPedidos.Columnas.CLIENTE -> pedido.nombreCliente()
        ContratoPedidos.Columnas.ESTADO -> pedido.estado.etiqueta
        ContratoPedidos.Columnas.TOTAL -> pedido.totales().total
        ContratoPedidos.Columnas.DIRECCION -> pedido.direccion
        ContratoPedidos.Columnas.REPARTIDOR -> pedido.repartidor
        ContratoPedidos.Columnas.FECHA -> pedido.fecha.toString()
        else -> null
    }

    private companion object {
        const val LISTA = 1
        const val PEDIDO = 2
    }
}
