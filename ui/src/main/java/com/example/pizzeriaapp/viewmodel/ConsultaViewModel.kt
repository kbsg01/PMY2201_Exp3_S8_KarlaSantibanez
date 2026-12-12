package com.example.pizzeriaapp.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pizzeriaapp.datos.repositorio.RepositorioProductos
import com.example.pizzeriaapp.ui.navegacion.MensajesCarga
import com.example.pizzeriaapp.utilidades.formatearPesos
import kotlinx.coroutines.launch

// ViewModel de la consulta de productos: menú con precios e inventario de ingredientes.
class ConsultaViewModel(private val productos: RepositorioProductos) : ViewModel() {

    // El menú no cambia mientras la app está abierta: se prepara una sola vez
    val menu: List<ProductoUi> = productos.obtenerMenu().map { producto ->
        ProductoUi(
            nombre = producto.nombre,
            precio = formatearPesos(producto.precio),
            categoria = producto.categoria.etiqueta,
            ingredientes = producto.ingredientes.joinToString(", ")
        )
    }

    private val _inventario = MutableLiveData<List<StockUi>>(emptyList())
    val inventario: LiveData<List<StockUi>> = _inventario

    private val carga = IndicadorCarga()
    val mensajeCarga: LiveData<String?> = carga.mensaje

    fun cargar() {
        viewModelScope.launch {
            carga.mientras(MensajesCarga.CARGANDO_PRODUCTOS) {
                _inventario.value = productos.obtenerInventario().map { (ingrediente, unidades) ->
                    StockUi(ingrediente.replaceFirstChar { it.uppercase() }, unidades)
                }
            }
        }
    }
}
