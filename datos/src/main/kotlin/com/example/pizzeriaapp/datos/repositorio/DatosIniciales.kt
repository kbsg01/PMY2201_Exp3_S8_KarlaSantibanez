package com.example.pizzeriaapp.datos.repositorio

import com.example.pizzeriaapp.datos.catalogo.BebidaLitro
import com.example.pizzeriaapp.datos.catalogo.PizzaHawaiana
import com.example.pizzeriaapp.datos.catalogo.PizzaMargarita
import com.example.pizzeriaapp.datos.catalogo.PizzaPepperoni
import com.example.pizzeriaapp.datos.catalogo.PizzaVeggie
import com.example.pizzeriaapp.datos.modelo.Cliente
import com.example.pizzeriaapp.datos.modelo.EstadoPedido
import com.example.pizzeriaapp.datos.modelo.Pedido
import com.example.pizzeriaapp.datos.modelo.Producto
import com.example.pizzeriaapp.datos.modelo.Repartidor
import java.time.LocalDate

// Datos con los que parte la aplicación (simulan lo que vendría de una base de datos o API).
object DatosIniciales {
    val menu: List<Producto> = listOf(
        PizzaMargarita(), PizzaPepperoni(), PizzaHawaiana(), PizzaVeggie(), BebidaLitro()
    )

    // Stock por ingrediente (unidades para una pizza); se descuenta con cada pedido aceptado.
    fun inventario(): MutableMap<String, Int> = mutableMapOf(
        "masa" to 20,
        "salsa de tomate" to 20,
        "queso mozzarella" to 20,
        "albahaca" to 10,
        "pepperoni" to 8,
        "jamón" to 8,
        "piña" to 6,
        "champiñones" to 5,
        "aceitunas" to 2
    )

    fun clientes(): List<Cliente> = listOf(
        Cliente("Ana Morales", "+56 9 8765 4321", "ana.morales@gmail.com"),
        Cliente("Diego Fuentes", "+56 9 7654 3210", "diego.fuentes@outlook.com")
    )

    // Repartidores de turno; se asigna el disponible más cercano (asignarRepartidor).
    fun repartidores(): List<Repartidor> = listOf(
        Repartidor("Matías Soto", "+56 9 5555 1111", "matias.soto@pizzeria.cl", distanciaKm = 2.4),
        Repartidor("Valentina Reyes", "+56 9 5555 2222", "valentina.reyes@pizzeria.cl", distanciaKm = 1.1),
        Repartidor("Joaquín Pérez", "+56 9 5555 3333", "joaquin.perez@pizzeria.cl", distanciaKm = 3.8)
    )

    // Pedido usado en las pruebas de la lógica de cálculo (semana 4).
    fun pedidoEjemplo(): Pedido = Pedido(
        cliente = Cliente("Ana Morales", "+56 9 8765 4321", "ana.morales@gmail.com"),
        productos = listOf(PizzaPepperoni(), PizzaPepperoni(), PizzaMargarita(), BebidaLitro()),
        estado = EstadoPedido.LISTO,
        fecha = LocalDate.of(2026, 11, 13)
    )
}
