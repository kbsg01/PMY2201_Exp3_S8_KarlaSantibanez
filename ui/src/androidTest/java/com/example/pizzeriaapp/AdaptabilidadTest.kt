package com.example.pizzeriaapp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.ui.pantallas.ANCHO_MAXIMO_CONTENIDO
import com.example.pizzeriaapp.ui.pantallas.ContenidoPrincipal
import com.example.pizzeriaapp.ui.pantallas.PantallaBase
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Adaptabilidad a distintos tamaños de pantalla: se fija el tamaño disponible y se revisa
// la disposición resultante (una columna en teléfono, dos columnas en tablet u horizontal).
// requiredSize impone ese tamaño aunque el emulador sea más angosto.
@RunWith(AndroidJUnit4::class)
class AdaptabilidadTest {

    @get:Rule val regla = createComposeRule()

    private fun mostrarPrincipal(ancho: Int, alto: Int) {
        regla.setContent {
            PizzeriaAppTheme {
                Box(Modifier.requiredSize(ancho.dp, alto.dp)) {
                    ContenidoPrincipal(ResumenSistema(2, 0, "Diego Fuentes"), null, false, {}, {})
                }
            }
        }
    }

    private fun limitesBotonPedidos() = regla.onNode(hasText("Pedidos") and hasClickAction()).getBoundsInRoot()

    @Test
    fun enTelefonoLosBotonesQuedanDebajoDelLogo() {
        mostrarPrincipal(ancho = 400, alto = 2_000)
        val logo = regla.onNodeWithTag("logo").getBoundsInRoot()
        val boton = limitesBotonPedidos()
        assertTrue("El botón debería estar bajo el logo", boton.top > logo.bottom)
    }

    @Test
    fun enTabletLosBotonesQuedanEnUnaSegundaColumna() {
        mostrarPrincipal(ancho = 1_000, alto = 700)
        val resumen = regla.onNodeWithTag("resumen").getBoundsInRoot()
        val boton = limitesBotonPedidos()
        assertTrue("El botón debería estar a la derecha del resumen", boton.left >= resumen.right)
    }

    @Test
    fun elContenidoNoSuperaElAnchoMaximoEnPantallasGrandes() {
        regla.setContent {
            PizzeriaAppTheme {
                Box(Modifier.requiredSize(1_280.dp, 800.dp)) {
                    PantallaBase(titulo = "Prueba", mensajeCarga = null) { Box(Modifier.fillMaxSize()) }
                }
            }
        }
        val ancho = regla.onNodeWithTag("contenido").getBoundsInRoot().let { it.right - it.left }
        assertTrue("El contenido mide $ancho", ancho <= ANCHO_MAXIMO_CONTENIDO)
    }
}
