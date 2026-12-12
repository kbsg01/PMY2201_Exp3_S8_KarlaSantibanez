package com.example.pizzeriaapp

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.actividades.RepartidoresActivity
import com.example.pizzeriaapp.di.ContenedorApp
import org.hamcrest.Matchers.allOf
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// RepartidoresActivity: lista por cercanía y llamada con intent implícito ACTION_DIAL.
@RunWith(AndroidJUnit4::class)
class RepartidoresActivityTest {

    @get:Rule val regla = createEmptyComposeRule()

    @Before
    fun preparar() {
        ContenedorApp.reiniciar(latenciaMs = 200)
        Intents.init()
    }

    @After
    fun liberar() = Intents.release()

    @Test
    fun muestraQuienLlevaCadaPedidoYPermiteLlamar() {
        crearPedido()
        avanzar(1, 2) // En camino: se asigna a Valentina (la más cercana)
        intending(hasAction(Intent.ACTION_DIAL)).respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))

        ActivityScenario.launch(RepartidoresActivity::class.java).use {
            regla.esperarSinProgreso()
            regla.onNodeWithText("Valentina Reyes").assertIsDisplayed()
            regla.onNodeWithText("Lleva el pedido N° 1").assertIsDisplayed()
            regla.onNodeWithText("A 1,1 km de la pizzería").assertIsDisplayed()

            regla.onNodeWithContentDescription("Llamar a Valentina Reyes").performClick()
            intended(allOf(hasAction(Intent.ACTION_DIAL), hasData(Uri.parse("tel:+56955552222"))))
        }
    }
}
