package com.example.pizzeriaapp.actividades

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.pizzeriaapp.R

// Intents implícitos: no se indica la clase destino, sino la acción. Android busca las apps
// que la declaran en su intent filter (compartir con WhatsApp, correo, etc.; abrir el marcador).

const val EXTRA_NUMERO_PEDIDO = "com.example.pizzeriaapp.extra.NUMERO_PEDIDO"

fun Activity.compartirTexto(texto: String) {
    val enviar = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    // createChooser muestra siempre el selector de apps, aunque haya una predeterminada
    iniciarOAvisar(Intent.createChooser(enviar, getString(R.string.elegir_app_compartir)), R.string.sin_app_para_compartir)
}

fun Activity.abrirMarcador(telefono: String) {
    val marcar = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + telefono.filter { it.isDigit() || it == '+' }))
    iniciarOAvisar(marcar, R.string.sin_app_telefono)
}

private fun Activity.iniciarOAvisar(intent: Intent, mensajeSinApp: Int) {
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, mensajeSinApp, Toast.LENGTH_SHORT).show()
    }
}
