package com.example.pizzeriaapp

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Build
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pizzeriaapp.actividades.MainActivity
import com.example.pizzeriaapp.componentes.DetectorWifi
import com.example.pizzeriaapp.componentes.Notificaciones
import com.example.pizzeriaapp.componentes.ReceptorConectividad
import com.example.pizzeriaapp.componentes.SeguimientoPedidoService
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.di.Sincronizacion
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// Service de seguimiento y Broadcast Receiver de conectividad, probados en el dispositivo.
@RunWith(AndroidJUnit4::class)
class ComponentesSegundoPlanoTest {

    @get:Rule val permisos: TestRule = permisoNotificaciones()

    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val notificaciones = contexto.getSystemService(NotificationManager::class.java)

    @Before
    fun preparar() {
        ContenedorApp.reiniciar(latenciaMs = 0)
        notificaciones.cancelAll()
    }

    @After
    fun restaurar() {
        SeguimientoPedidoService.duracionTrayectoMs = 12_000
    }

    private fun notificacionActiva(id: Int) = notificaciones.activeNotifications.firstOrNull { it.id == id }

    @Test
    fun elServiceNotificaEnCaminoYLuegoEntregadoAunqueLaActivitySeCierre() {
        SeguimientoPedidoService.duracionTrayectoMs = 3_000
        crearPedido()
        avanzar(1, 2) // En camino

        // Se inicia desde una Activity visible, como en la app (Android 12+ restringe hacerlo en segundo plano)
        val escenario = ActivityScenario.launch(MainActivity::class.java)
        escenario.onActivity { SeguimientoPedidoService.iniciar(it, 1) }

        // Notificación persistente del servicio y aviso «en camino»
        esperarHasta(5_000) {
            notificacionActiva(Notificaciones.ID_SERVICIO) != null && notificacionActiva(Notificaciones.idDePedido(1)) != null
        }
        val enCamino = notificacionActiva(Notificaciones.idDePedido(1))!!
        assertEquals("Pedido N° 1 en camino", enCamino.notification.extras.getString("android.title"))

        // La Activity se cierra: el servicio sigue trabajando en segundo plano
        escenario.close()
        esperarHasta(10_000) { estadoDe(1) == "Entregado" }
        esperarHasta(5_000) {
            notificacionActiva(Notificaciones.idDePedido(1))?.notification?.extras?.getString("android.title") == "Pedido N° 1 entregado"
        }
        // Sin pedidos pendientes el servicio se detiene solo y retira su notificación
        esperarHasta(5_000) { notificacionActiva(Notificaciones.ID_SERVICIO) == null }
    }

    @Test
    fun seguirEntregaNoRepiteUnPedidoQueYaSeConfirmo() = runBlocking {
        crearPedido()
        avanzar(1, 3) // ya entregado (por ejemplo, desde el enlace externo)
        SeguimientoPedidoService.seguirEntrega(contexto, 1, duracionMs = 0)
        assertEquals("Entregado", estadoDe(1))
        assertNull(notificacionActiva(Notificaciones.idDePedido(1)))
    }

    @Test
    fun elReceptorSincronizaYAvisaSoloAlConectarseAWifi() {
        var wifi = false
        val llamadas = CountDownLatch(1)
        var conteo = 0
        val receptor = ReceptorConectividad(
            detector = DetectorWifi().apply { registrarEstadoInicial(false) },
            consultarWifi = { wifi },
            alConectarWifi = { conteo++; llamadas.countDown() }
        )
        @Suppress("DEPRECATION")
        val cambioDeRed = Intent(ConnectivityManager.CONNECTIVITY_ACTION)

        receptor.onReceive(contexto, cambioDeRed) // sigue sin Wi-Fi: nada
        wifi = true
        receptor.onReceive(contexto, cambioDeRed) // se conectó: sincroniza
        assertTrue(llamadas.await(5, TimeUnit.SECONDS))
        receptor.onReceive(contexto, cambioDeRed) // mismo Wi-Fi, otro broadcast: no repite
        receptor.onReceive(contexto, Intent("otra.accion"))
        Thread.sleep(300)
        assertEquals(1, conteo)
    }

    @Test
    fun alConectarseSeSincronizanLosPedidosYSeNotifica() = runBlocking {
        crearPedido()
        crearPedido()
        ReceptorConectividad.sincronizarYAvisar(contexto)

        InstrumentationRegistry.getInstrumentation().waitForIdleSync() // postValue llega en el hilo principal
        assertEquals(2, Sincronizacion.ultima.value?.pedidos)
        // notify() se encola en el sistema: la notificación aparece unos milisegundos después
        esperarHasta(5_000) { notificacionActiva(Notificaciones.ID_WIFI) != null }
        val aviso = notificacionActiva(Notificaciones.ID_WIFI)!!
        assertEquals("Conectado a Wi-Fi", aviso.notification.extras.getString("android.title"))
    }

    @Test
    fun losCanalesDeNotificacionEstanCreados() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        listOf(Notificaciones.CANAL_PEDIDOS, Notificaciones.CANAL_SERVICIO, Notificaciones.CANAL_CONECTIVIDAD).forEach {
            assertTrue("Falta el canal $it", notificaciones.getNotificationChannel(it) != null)
        }
    }
}
