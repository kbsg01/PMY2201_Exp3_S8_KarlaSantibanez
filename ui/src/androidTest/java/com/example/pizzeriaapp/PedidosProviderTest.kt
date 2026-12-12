package com.example.pizzeriaapp

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.componentes.ContratoPedidos
import com.example.pizzeriaapp.componentes.ContratoPedidos.Columnas
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.di.EventosPedidos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// Content Provider de pedidos: consultas, tipos MIME, solo lectura, permiso y notificación de cambios.
@RunWith(AndroidJUnit4::class)
class PedidosProviderTest {

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val resolver = contexto.contentResolver

    @Before
    fun preparar() {
        ContenedorApp.reiniciar(latenciaMs = 0)
        crearPedido(cantidades = mapOf("Margarita" to 2), direccion = "Av. Matta 1250")
        crearPedido(correo = "diego.fuentes@outlook.com", cantidades = mapOf("Pepperoni" to 1), direccion = "Los Leones 450")
        avanzar(2, 2) // En camino
    }

    private fun consultar(uri: Uri, columnas: Array<String>? = null, seleccion: String? = null, args: Array<String>? = null) =
        resolver.query(uri, columnas, seleccion, args, null)!!.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.columnNames.associateWith { cursor.getString(cursor.getColumnIndexOrThrow(it)) })
                }
            }
        }

    @Test
    fun listaTodosLosPedidosConLasColumnasDelContrato() {
        val filas = consultar(ContratoPedidos.URI_PEDIDOS)
        assertEquals(2, filas.size)
        assertEquals(Columnas.TODAS.toSet(), filas.first().keys)
        assertEquals("Ana Morales", filas[0][Columnas.CLIENTE])
        assertEquals("En camino", filas[1][Columnas.ESTADO])
        assertEquals("Valentina Reyes", filas[1][Columnas.REPARTIDOR])
        assertEquals("Los Leones 450", filas[1][Columnas.DIRECCION])
    }

    @Test
    fun consultaUnPedidoPorSuUriYFiltraPorEstado() {
        val uno = consultar(ContratoPedidos.uriDePedido(1), arrayOf(Columnas.ID, Columnas.TOTAL))
        assertEquals(listOf("1"), uno.map { it[Columnas.ID] })
        assertTrue(uno.single()[Columnas.TOTAL]!!.toInt() > 0)

        val enCamino = consultar(ContratoPedidos.URI_PEDIDOS, seleccion = ContratoPedidos.SELECCION_POR_ESTADO, args = arrayOf("En camino"))
        assertEquals(listOf("2"), enCamino.map { it[Columnas.ID] })
        assertTrue(consultar(ContratoPedidos.uriDePedido(99)).isEmpty())
    }

    @Test
    fun informaLosTiposMime() {
        assertEquals(ContratoPedidos.TIPO_LISTA, resolver.getType(ContratoPedidos.URI_PEDIDOS))
        assertEquals(ContratoPedidos.TIPO_PEDIDO, resolver.getType(ContratoPedidos.uriDePedido(1)))
    }

    @Test
    fun esDeSoloLecturaYRechazaConsultasFueraDelContrato() {
        assertThrows(UnsupportedOperationException::class.java) {
            resolver.insert(ContratoPedidos.URI_PEDIDOS, ContentValues().apply { put(Columnas.CLIENTE, "X") })
        }
        assertThrows(UnsupportedOperationException::class.java) { resolver.delete(ContratoPedidos.uriDePedido(1), null, null) }
        assertThrows(IllegalArgumentException::class.java) {
            resolver.query(ContratoPedidos.URI_PEDIDOS, null, "1=1; DROP TABLE pedidos", null, null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            resolver.query(ContratoPedidos.URI_PEDIDOS, arrayOf("contrasena"), null, null, null)
        }
    }

    @Test
    fun estaProtegidoConUnPermisoDeFirma() {
        val pm = contexto.packageManager
        val proveedor = pm.resolveContentProvider(ContratoPedidos.AUTORIDAD, 0)!!
        assertEquals(ContratoPedidos.PERMISO_LECTURA, proveedor.readPermission)
        assertTrue(proveedor.exported)

        val permiso = pm.getPermissionInfo(ContratoPedidos.PERMISO_LECTURA, 0)
        @Suppress("DEPRECATION")
        assertEquals(PermissionInfo.PROTECTION_SIGNATURE, permiso.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE)
        // La propia app lo tiene (misma firma)
        assertEquals(PackageManager.PERMISSION_GRANTED, contexto.checkSelfPermission(ContratoPedidos.PERMISO_LECTURA))
    }

    @Test
    fun avisaAQuienObservaCuandoCambiaUnPedido() {
        val aviso = CountDownLatch(1)
        val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = aviso.countDown()
        }
        resolver.registerContentObserver(ContratoPedidos.URI_PEDIDOS, true, observador)
        try {
            avanzar(1, 1)
            EventosPedidos.avisarCambio(1) // lo hacen los ViewModels y el Service tras cada cambio
            assertTrue("No llegó notifyChange", aviso.await(5, TimeUnit.SECONDS))
        } finally {
            resolver.unregisterContentObserver(observador)
        }
    }
}
