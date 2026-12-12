package com.example.pizzeriaapp.componentes

import android.content.ContentResolver
import androidx.annotation.WorkerThread
import com.example.pizzeriaapp.utilidades.formatearPesos

// Consumidor del Content Provider dentro de la misma app: arma el resumen de pedidos que se
// comparte desde PedidosActivity. Lee igual que lo haría una app externa autorizada.
object LectorPedidos {

    @WorkerThread
    fun resumen(resolver: ContentResolver): String {
        val columnas = arrayOf(
            ContratoPedidos.Columnas.ID,
            ContratoPedidos.Columnas.CLIENTE,
            ContratoPedidos.Columnas.ESTADO,
            ContratoPedidos.Columnas.TOTAL
        )
        val lineas = mutableListOf<String>()
        resolver.query(ContratoPedidos.URI_PEDIDOS, columnas, null, null, null)?.use { cursor ->
            val id = cursor.getColumnIndexOrThrow(ContratoPedidos.Columnas.ID)
            val cliente = cursor.getColumnIndexOrThrow(ContratoPedidos.Columnas.CLIENTE)
            val estado = cursor.getColumnIndexOrThrow(ContratoPedidos.Columnas.ESTADO)
            val total = cursor.getColumnIndexOrThrow(ContratoPedidos.Columnas.TOTAL)
            while (cursor.moveToNext()) {
                lineas += "N° ${cursor.getInt(id)} · ${cursor.getString(cliente)} · ${cursor.getString(estado)} · " +
                    formatearPesos(cursor.getInt(total))
            }
        }
        return if (lineas.isEmpty()) {
            "PizzeriaApp: no hay pedidos registrados."
        } else {
            "PizzeriaApp · Resumen de pedidos (${lineas.size})\n" + lineas.joinToString("\n")
        }
    }
}
