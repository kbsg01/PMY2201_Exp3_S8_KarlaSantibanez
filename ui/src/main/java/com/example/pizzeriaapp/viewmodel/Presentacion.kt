package com.example.pizzeriaapp.viewmodel

import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.utilidades.formatearPesos
import java.time.format.DateTimeFormatter

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy")

// Conversión de un pedido del Modelo a lo que muestra la Vista. La usan la lista de pedidos,
// el detalle y el formulario, así el formato es el mismo en todas las pantallas (DRY).
fun Pedido.aUi(): PedidoUi = PedidoUi(
    numero = numero,
    cliente = nombreCliente(),
    detalle = productos.groupingBy { it.nombre }.eachCount().entries
        .joinToString { (nombre, cantidad) -> "$cantidad x $nombre" },
    total = formatearPesos(totales().total),
    estado = estado.etiqueta,
    siguienteEstado = estado.siguiente()?.etiqueta,
    sePuedeCancelar = estado.sePuedeCancelar,
    enCamino = estado == EstadoPedido.EN_CAMINO,
    repartidor = repartidor,
    direccion = direccion,
    notas = notas,
    fecha = fecha.format(FORMATO_FECHA)
)
