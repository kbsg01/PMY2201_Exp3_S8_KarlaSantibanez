package com.example.pizzeriaapp.datos.logica

import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.utilidades.RANGO_CANTIDAD
import com.example.pizzeriaapp.utilidades.Resultado

// Convierte las cantidades elegidas en la lista de productos del pedido, validando cada cantidad.
fun armarProductos(menu: List<Producto>, cantidades: Map<String, Int>): Resultado<List<Producto>> {
    val pedidas = cantidades.filterValues { it > 0 }
    if (pedidas.isEmpty()) return Resultado.Error("Agrega al menos un producto al pedido.")

    val productos = mutableListOf<Producto>()
    for ((nombre, cantidad) in pedidas) {
        if (cantidad !in RANGO_CANTIDAD) {
            return Resultado.Error("La cantidad de $nombre debe estar entre ${RANGO_CANTIDAD.first} y ${RANGO_CANTIDAD.last}.")
        }
        val producto = menu.find { it.nombre == nombre }
            ?: return Resultado.Error("El producto $nombre no está en el menú.")
        repeat(cantidad) { productos.add(producto) }
    }
    return Resultado.Exito(productos)
}

// Total estimado de un pedido en preparación (con descuentos e IVA); 0 si aún no tiene productos.
fun totalEstimado(menu: List<Producto>, cantidades: Map<String, Int>, cliente: Cliente?): Int {
    val productos = menu.flatMap { producto -> List(cantidades[producto.nombre] ?: 0) { producto } }
    return if (productos.isEmpty()) 0 else calcularTotales(Pedido(cliente, productos)).total
}
