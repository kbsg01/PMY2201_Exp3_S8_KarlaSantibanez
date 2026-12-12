package com.example.pizzeriaapp.ui.navegacion

// Mensajes que acompañan al indicador de progreso mientras se cargan datos del Modelo.
// Desde la semana 8 cada sección es una Activity, por eso ya no existe el enum de pantallas
// de la navegación interna: ahora se navega con intents explícitos.
object MensajesCarga {
    const val CARGANDO_DATOS = "Cargando datos..."
    const val GENERANDO_RESUMEN = "Generando resumen..."
    const val CARGANDO_CLIENTES = "Cargando clientes..."
    const val CARGANDO_PRODUCTOS = "Cargando productos e inventario..."
    const val CARGANDO_PEDIDOS = "Cargando pedidos..."
    const val CARGANDO_REPARTIDORES = "Cargando repartidores..."
    const val REGISTRANDO_CLIENTE = "Registrando cliente..."
    const val REGISTRANDO_PEDIDO = "Registrando pedido..."
    const val ACTUALIZANDO_PEDIDO = "Actualizando pedido..."
}
