package com.example.pizzeriaapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.anyIntent
import androidx.test.espresso.intent.matcher.IntentMatchers.hasComponent
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.app.Activity
import android.app.Instrumentation
import com.example.pizzeriaapp.actividades.ClientesActivity
import com.example.pizzeriaapp.actividades.MainActivity
import com.example.pizzeriaapp.actividades.PedidosActivity
import com.example.pizzeriaapp.actividades.ProductosActivity
import com.example.pizzeriaapp.actividades.RepartidoresActivity
import com.example.pizzeriaapp.di.ContenedorApp
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestRule
import org.junit.runner.RunWith

// MainActivity: logo, resumen y botones que abren cada Activity con un intent explícito.
@RunWith(AndroidJUnit4::class)
class PantallaPrincipalTest {

    @get:Rule(order = 0) val permisos: TestRule = permisoNotificaciones()
    @get:Rule(order = 1) val regla = createEmptyComposeRule()

    private lateinit var escenario: ActivityScenario<MainActivity>

    @Before
    fun abrir() {
        ContenedorApp.reiniciar()
        escenario = ActivityScenario.launch(MainActivity::class.java)
        regla.esperarSinProgreso()
        // Después de abrir MainActivity se interceptan los intents, para comprobarlos sin abrir
        // realmente las otras Activities (si se hace antes, se intercepta también el inicio de la prueba)
        Intents.init()
        intending(anyIntent()).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun cerrar() {
        Intents.release()
        escenario.close()
    }

    @Test
    fun muestraLogoResumenYBotones() {
        regla.onNodeWithContentDescription("Logo de la pizzería").assertIsDisplayed()
        regla.onNodeWithText("Resumen del sistema").assertIsDisplayed()
        regla.onNodeWithText("Diego Fuentes").assertIsDisplayed() // último cliente registrado
        listOf("Pedidos", "Clientes", "Repartidores", "Productos e inventario").forEach {
            regla.onNode(hasText(it) and hasClickAction()).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun cadaBotonAbreSuActivityConUnIntentExplicito() {
        mapOf(
            "Pedidos" to PedidosActivity::class.java.name,
            "Clientes" to ClientesActivity::class.java.name,
            "Repartidores" to RepartidoresActivity::class.java.name,
            "Productos e inventario" to ProductosActivity::class.java.name
        ).forEach { (boton, activity) ->
            regla.onNode(hasText(boton) and hasClickAction()).performScrollTo().performClick()
            intended(hasComponent(activity))
        }
    }

    @Test
    fun actualizarResumenMuestraLaNotificacionDeProgreso() {
        regla.onNode(hasText("Actualizar resumen") and hasClickAction()).performScrollTo().performClick()
        regla.onNodeWithText("Generando resumen...").assertIsDisplayed()
        regla.esperarSinProgreso()
    }
}
