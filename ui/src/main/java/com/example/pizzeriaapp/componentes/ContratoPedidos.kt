package com.example.pizzeriaapp.componentes

import android.content.ContentUris
import android.net.Uri

// Contrato público del Content Provider: autoridad, URIs, tipos MIME, columnas y permiso.
// Es lo único que otra aplicación necesita conocer para leer los pedidos.
object ContratoPedidos {
    const val AUTORIDAD = "com.example.pizzeriaapp.pedidos"
    const val RUTA_PEDIDOS = "pedidos"
    val URI_PEDIDOS: Uri = Uri.parse("content://$AUTORIDAD/$RUTA_PEDIDOS")

    // Permiso de nivel «signature»: solo apps firmadas con el mismo certificado pueden leer
    const val PERMISO_LECTURA = "com.example.pizzeriaapp.permission.LEER_PEDIDOS"

    const val TIPO_LISTA = "vnd.android.cursor.dir/vnd.$AUTORIDAD.pedido"
    const val TIPO_PEDIDO = "vnd.android.cursor.item/vnd.$AUTORIDAD.pedido"

    // Única selección admitida: filtrar por estado («estado = ?» con el texto del estado)
    const val SELECCION_POR_ESTADO = "${Columnas.ESTADO} = ?"

    object Columnas {
        const val ID = "_id" // número del pedido
        const val CLIENTE = "cliente"
        const val ESTADO = "estado"
        const val TOTAL = "total" // en pesos, sin formato
        const val DIRECCION = "direccion"
        const val REPARTIDOR = "repartidor"
        const val FECHA = "fecha" // ISO-8601 (yyyy-MM-dd)

        val TODAS = arrayOf(ID, CLIENTE, ESTADO, TOTAL, DIRECCION, REPARTIDOR, FECHA)
    }

    fun uriDePedido(numero: Int): Uri = ContentUris.withAppendedId(URI_PEDIDOS, numero.toLong())
}
