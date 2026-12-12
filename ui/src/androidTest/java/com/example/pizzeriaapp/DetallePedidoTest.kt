package com.example.pizzeriaapp

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.DetallePedidoActivity
import com.example.pizzeriaapp.actividades.EnlacePedido
import com.example.pizzeriaapp.componentes.SeguimientoPedidoService
import com.example.pizzeriaapp.di.ContenedorApp
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith

// Detalle del pedido y enlace externo de confirmación (intent filter VIEW pizzeriaapp://pedido/{n}).
@RunWith(AndroidJUnit4::class)
class DetallePedidoTest {

    @get:Rule(order = 0) val permisos: TestRule = permisoNotificaciones()
    @get:Rule(order = 1) val regla = createEmptyComposeRule()

    private val contexto = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun preparar() {
        ContenedorApp.reiniciar(latenciaMs = 200)
        SeguimientoPedidoService.duracionTrayectoMs = 60_000 // en estas pruebas confirma la persona, no el Service
        crearPedido(cantidades = mapOf("Pepperoni" to 1), direccion = "Los Leones 450")
    }

    private fun enlace(texto: String) =
        Intent(Intent.ACTION_VIEW, Uri.parse(texto)).setPackage(contexto.packageName)

    @Test
    fun elSistemaResuelveElEnlaceHaciaElDetalle() {
        // Sin indicar la clase: Android usa los intent filter del manifest para elegir la Activity
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(EnlacePedido.de(1))).addCategory(Intent.CATEGORY_BROWSABLE)
        val destinos = contexto.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .filter { it.activityInfo.packageName == contexto.packageName }
        assertEquals(DetallePedidoActivity::class.java.name, destinos.single().activityInfo.name)
    }

    @Test
    fun abiertoConIntentExplicitoMuestraElDetalleSinConfirmacion() {
        ActivityScenario.launch<DetallePedidoActivity>(DetallePedidoActivity.intent(contexto, 1)).use {
            regla.esperarSinProgreso()
            regla.onNodeWithText("Pedido N° 1").assertIsDisplayed() // título de la barra
            regla.onNodeWithText("Entrega en: Los Leones 450").assertIsDisplayed()
            regla.onNodeWithText("1 x Pepperoni").assertIsDisplayed()
            assertEquals(0, regla.onAllNodes(hasText("Abierto desde un enlace")).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun elEnlaceExternoPermiteConfirmarLaEntrega() {
        avanzar(1, 2) // En camino
        ActivityScenario.launch<DetallePedidoActivity>(enlace("pizzeriaapp://pedido/1")).use {
            regla.esperarSinProgreso()
            regla.onNodeWithTag("confirmacion-externa").assertIsDisplayed()
            regla.onNodeWithText("Estado: En camino").assertIsDisplayed()

            regla.onNode(hasText("Confirmar entrega") and hasClickAction()).performScrollTo().performClick()
            regla.esperarSinProgreso()
            regla.waitUntil(5_000) { regla.onAllNodes(hasText("Estado: Entregado")).fetchSemanticsNodes().isNotEmpty() }
            assertEquals("Entregado", estadoDe(1))
        }
    }

    @Test
    fun unEnlaceInvalidoNoAbreNingunPedido() {
        listOf("pizzeriaapp://pedido/abc", "pizzeriaapp://pedido/99").forEach { texto ->
            ActivityScenario.launch<DetallePedidoActivity>(enlace(texto)).use {
                regla.esperarSinProgreso()
                regla.onNodeWithText("No existe el pedido solicitado.").assertIsDisplayed()
            }
        }
    }
}
