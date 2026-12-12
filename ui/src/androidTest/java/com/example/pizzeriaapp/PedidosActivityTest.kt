package com.example.pizzeriaapp

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtraWithKey
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.DetallePedidoActivity
import com.example.pizzeriaapp.actividades.EXTRA_NUMERO_PEDIDO
import com.example.pizzeriaapp.actividades.FormularioPedidoActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.componentes.SeguimientoPedidoService
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.di.EventosPedidos
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith

// PedidosActivity: LazyColumn de pedidos, botones de actualizar/cancelar, intents explícitos
// (nuevo pedido, detalle), intent implícito de compartir y arranque del Service de seguimiento.
@RunWith(AndroidJUnit4::class)
class PedidosActivityTest {

    @get:Rule(order = 0) val permisos: TestRule = permisoNotificaciones()
    @get:Rule(order = 1) val regla = createEmptyComposeRule()

    private lateinit var escenario: ActivityScenario<PedidosActivity>

    @Before
    fun abrir() {
        ContenedorApp.reiniciar(latenciaMs = 200)
        SeguimientoPedidoService.duracionTrayectoMs = 1_500
        crearPedido(cantidades = mapOf("Margarita" to 2))
        crearPedido(correo = "diego.fuentes@outlook.com", cantidades = mapOf("Pepperoni" to 1))
        escenario = ActivityScenario.launch(PedidosActivity::class.java)
        regla.esperarSinProgreso()
        Intents.init()
    }

    @After
    fun cerrar() {
        Intents.release()
        escenario.close()
        SeguimientoPedidoService.duracionTrayectoMs = 12_000
    }

    // La tarjeta es clicable y fusiona (merge) sus textos: el texto puede estar en la tarjeta misma
    // o en uno de sus botones o etiquetas, que son nodos aparte
    private fun deLaTarjeta(numero: Int, texto: String) =
        hasText(texto) and (hasTestTag("pedido-$numero") or hasAnyAncestor(hasTestTag("pedido-$numero")))

    private fun enTarjeta(numero: Int, texto: String) = regla.onNode(deLaTarjeta(numero, texto))

    private fun existe(numero: Int, texto: String) = regla.onAllNodes(deLaTarjeta(numero, texto)).fetchSemanticsNodes().isNotEmpty()

    private fun botonEnTarjeta(numero: Int, texto: String) =
        regla.onNode(hasText(texto) and hasClickAction() and hasAnyAncestor(hasTestTag("pedido-$numero")))

    @Test
    fun cadaTarjetaMuestraTituloDescripcionYAcciones() {
        // Los más recientes primero: el pedido 2 es el de Diego
        enTarjeta(2, "Diego Fuentes").assertIsDisplayed()
        enTarjeta(2, "Estado: En preparación").assertIsDisplayed()
        enTarjeta(1, "Ana Morales").assertIsDisplayed()
        enTarjeta(1, "2 x Margarita").assertIsDisplayed()
        botonEnTarjeta(1, "Pasar a «Listo»").assertIsDisplayed()
        botonEnTarjeta(1, "Cancelar").assertIsDisplayed()
        botonEnTarjeta(1, "Compartir").assertIsDisplayed()
    }

    @Test
    fun actualizarYCancelarCambianElEstadoEnLaLista() {
        botonEnTarjeta(2, "Pasar a «Listo»").performClick()
        regla.esperarSinProgreso()
        regla.waitUntil(5_000) { existe(2, "Estado: Listo") }

        botonEnTarjeta(1, "Cancelar").performClick()
        regla.esperarSinProgreso()
        regla.waitUntil(5_000) { existe(1, "Estado: Cancelado") }
        assertEquals("Cancelado", estadoDe(1))
    }

    @Test
    fun alSalirARepartoElServiceEntregaElPedidoEnSegundoPlano() {
        avanzar(1, 1) // queda «Listo»
        EventosPedidos.avisarCambio(1)
        regla.waitUntil(5_000) { existe(1, "Estado: Listo") }

        botonEnTarjeta(1, "Pasar a «En camino»").performClick()
        regla.esperarSinProgreso()
        regla.waitUntil(5_000) { existe(1, "Estado: En camino") }
        enTarjeta(1, "Repartidor: Valentina Reyes").assertIsDisplayed()

        // El Service simula el trayecto (1,5 s en la prueba), marca el pedido como entregado
        // y avisa: la lista se actualiza sola, sin tocar nada.
        regla.waitUntil(10_000) { existe(1, "Estado: Entregado") }
        assertEquals("Entregado", estadoDe(1))
    }

    @Test
    fun nuevoPedidoYVerDetalleUsanIntentsExplicitos() {
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null))

        regla.onNodeWithContentDescription("Nuevo pedido").performClick()
        intended(hasComponent(FormularioPedidoActivity::class.java.name))

        enTarjeta(1, "Ana Morales").performClick()
        intended(allOf(hasComponent(DetallePedidoActivity::class.java.name), hasExtra(EXTRA_NUMERO_PEDIDO, 1)))
    }

    @Test
    fun compartirUsaUnIntentImplicitoConElSelectorDeApps() {
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        botonEnTarjeta(2, "Compartir").performClick()
        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(
                    equalTo(Intent.EXTRA_INTENT),
                    allOf(hasAction(Intent.ACTION_SEND), hasType("text/plain"), hasExtra(equalTo(Intent.EXTRA_TEXT), containsString("Pedido N° 2 · Diego Fuentes")))
                )
            )
        )

        // El resumen de la barra superior se arma leyendo el Content Provider
        regla.onNodeWithContentDescription("Compartir resumen de pedidos").performClick()
        // La lectura del provider corre en otro hilo: se espera a que salga el segundo intent
        esperarHasta { Intents.getIntents().count { it.action == Intent.ACTION_CHOOSER } >= 2 }
        intended(
            allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtraWithKey(Intent.EXTRA_INTENT),
                hasExtra(
                    equalTo(Intent.EXTRA_INTENT),
                    hasExtra(equalTo(Intent.EXTRA_TEXT), containsString("Resumen de pedidos (2)"))
                )
            )
        )
    }

    @Test
    fun laListaEsDesplazableConMuchosPedidos() {
        repeat(12) { crearPedido(cantidades = mapOf("Bebida 1,5 L" to 1)) }
        avanzar(1, 1)
        EventosPedidos.avisarCambio(1) // la lista se recarga sola con el aviso
        regla.waitUntil(5_000) { regla.onAllNodes(hasTestTag("pedido-14")).fetchSemanticsNodes().isNotEmpty() }

        // El pedido 1 queda al final: hay que desplazarse para verlo
        regla.onNodeWithTag("lista-pedidos").performScrollToNode(hasTestTag("pedido-1"))
        regla.onNodeWithTag("pedido-1").assertIsDisplayed()
        regla.waitUntil(5_000) { existe(1, "Estado: Listo") }
    }
}
