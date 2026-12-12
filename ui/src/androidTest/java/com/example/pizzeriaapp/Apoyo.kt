package com.example.pizzeriaapp

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.rule.GrantPermissionRule
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.di.ContenedorApp
import com.example.pizzeriaapp.utilidades.Resultado
import kotlinx.coroutines.runBlocking
import org.junit.rules.RuleChain
import org.junit.rules.TestRule

// Utilidades comunes de las pruebas instrumentadas.

// En Android 13+ se concede el permiso de notificaciones para que no aparezca el diálogo del sistema
fun permisoNotificaciones(): TestRule =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        RuleChain.emptyRuleChain()
    }

// Espera a que termine cualquier carga (desaparece la notificación de progreso)
fun ComposeTestRule.esperarSinProgreso(timeoutMs: Long = 8_000) {
    waitUntil(timeoutMs) { onAllNodes(hasTestTag("notificacion-progreso")).fetchSemanticsNodes().isEmpty() }
}

// Prepara un pedido directamente en el Modelo (sin pasar por la UI)
fun crearPedido(
    correo: String = "ana.morales@gmail.com",
    cantidades: Map<String, Int> = mapOf("Margarita" to 1),
    direccion: String = "Av. Matta 1250"
): Pedido = runBlocking {
    (ContenedorApp.pedidos.registrarPedido(correo, cantidades, direccion) as Resultado.Exito).valor
}

fun avanzar(numero: Int, veces: Int) = runBlocking {
    repeat(veces) { ContenedorApp.pedidos.avanzarEstado(numero) }
}

fun estadoDe(numero: Int): String? = runBlocking { ContenedorApp.pedidos.obtenerPedido(numero)?.estado?.etiqueta }

// Espera activa para condiciones fuera de Compose (por ejemplo, el trabajo del Service)
fun esperarHasta(timeoutMs: Long = 10_000, condicion: () -> Boolean) {
    val limite = System.currentTimeMillis() + timeoutMs
    while (!condicion()) {
        check(System.currentTimeMillis() < limite) { "La condición no se cumplió en $timeoutMs ms" }
        Thread.sleep(100)
    }
}
