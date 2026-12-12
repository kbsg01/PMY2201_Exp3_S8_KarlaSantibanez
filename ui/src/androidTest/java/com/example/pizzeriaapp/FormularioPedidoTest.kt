package com.example.pizzeriaapp

import android.app.Activity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.EXTRA_NUMERO_PEDIDO
import com.example.pizzeriaapp.actividades.FormularioPedidoActivity
import com.example.pizzeriaapp.di.ContenedorApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Formulario de pedido: OutlinedTextField con validación en tiempo real y botón de confirmación.
@RunWith(AndroidJUnit4::class)
class FormularioPedidoTest {

    @get:Rule val regla = createEmptyComposeRule()

    @Before
    fun preparar() = ContenedorApp.reiniciar(latenciaMs = 300)

    @Test
    fun laDireccionSeValidaMientrasSeEscribe() {
        ActivityScenario.launch(FormularioPedidoActivity::class.java).use {
            regla.esperarSinProgreso()
            val direccion = regla.onNodeWithTag("campo-direccion")

            // Antes de escribir solo se ve la ayuda, no un error
            regla.onNodeWithText("Calle y número, por ejemplo «Av. Matta 1250»").assertExists()

            direccion.performScrollTo().performTextInput("Av")
            regla.onNodeWithText("La dirección es muy corta.").assertExists()

            direccion.performTextInput(". Matta")
            regla.onNodeWithText("Incluye la numeración, por ejemplo «Av. Matta 1250».").assertExists()

            direccion.performTextInput(" 1250")
            regla.onAllNodesWithText("Incluye la numeración, por ejemplo «Av. Matta 1250».").fetchSemanticsNodes().let {
                assertEquals(0, it.size)
            }

            direccion.performTextClearance()
            regla.onNodeWithText("Ingresa la dirección de entrega.").assertExists()
        }
    }

    @Test
    fun confirmarDevuelveElNumeroDelPedidoALaActivityQueLoAbrio() {
        ActivityScenario.launchActivityForResult(FormularioPedidoActivity::class.java).use { escenario ->
            regla.esperarSinProgreso()
            val confirmar = regla.onNode(hasText("Confirmar pedido") and hasClickAction())

            // Sin productos el botón está deshabilitado
            confirmar.performScrollTo().assertIsNotEnabled()
            regla.onNodeWithContentDescription("Agregar una unidad de Margarita").performScrollTo().performClick()
            regla.onNodeWithContentDescription("Agregar una unidad de Margarita").performClick()
            confirmar.performScrollTo().assertIsEnabled()

            regla.onNodeWithTag("campo-direccion").performScrollTo().performTextInput("Av. Matta 1250")
            regla.onNodeWithTag("campo-notas").performScrollTo().performTextInput("Tocar el timbre")
            confirmar.performScrollTo().performClick()

            // La Activity se cierra con RESULT_OK y el número del pedido (result espera a que termine)
            assertEquals(Activity.RESULT_OK, escenario.result.resultCode)
            assertEquals(1, escenario.result.resultData.getIntExtra(EXTRA_NUMERO_PEDIDO, -1))
            val pedido = runBlocking { ContenedorApp.pedidos.obtenerPedido(1)!! }
            assertEquals("Av. Matta 1250", pedido.direccion)
            assertEquals("Tocar el timbre", pedido.notas)
            assertEquals(2, pedido.productos.size)
        }
    }

    @Test
    fun confirmarConDireccionInvalidaNoCierraElFormulario() {
        ActivityScenario.launch(FormularioPedidoActivity::class.java).use { escenario ->
            regla.esperarSinProgreso()
            regla.onNodeWithContentDescription("Agregar una unidad de Margarita").performScrollTo().performClick()
            regla.onNode(hasText("Confirmar pedido") and hasClickAction()).performScrollTo().performClick()
            regla.onNodeWithText("Ingresa la dirección de entrega.").assertExists()
            assertEquals(Lifecycle.State.RESUMED, escenario.state)
            assertEquals(null, runBlocking { ContenedorApp.pedidos.obtenerPedido(1) })
        }
    }
}
