package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.viewmodel.Aviso
import com.example.pizzeriaapp.viewmodel.ConsultaViewModel
import com.example.pizzeriaapp.viewmodel.FilaClienteUi
import com.example.pizzeriaapp.viewmodel.FormularioClienteUi
import com.example.pizzeriaapp.viewmodel.Origen
import com.example.pizzeriaapp.viewmodel.ProductoUi
import com.example.pizzeriaapp.viewmodel.RegistroViewModel
import com.example.pizzeriaapp.viewmodel.StockUi

// Pantallas de ClientesActivity y ProductosActivity conectadas a su ViewModel: observan el estado
// y reenvían los eventos del usuario. No tienen lógica: todo llega ya preparado desde el ViewModel.

@Composable
fun PantallaClientes(viewModel: RegistroViewModel) {
    val formulario by viewModel.formularioCliente.observeAsState(FormularioClienteUi())
    val clientes by viewModel.listaClientes.observeAsState(emptyList())
    val aviso by viewModel.aviso.observeAsState()
    val mensajeCarga by viewModel.mensajeCarga.observeAsState()

    ContenidoClientes(
        formulario = formulario,
        clientes = clientes,
        error = aviso?.takeIf { it.esError && it.origen == Origen.CLIENTE },
        cargando = mensajeCarga != null,
        onCambiarNombre = viewModel::cambiarNombre,
        onCambiarTelefono = viewModel::cambiarTelefono,
        onCambiarCorreo = viewModel::cambiarCorreo,
        onRegistrar = viewModel::registrarCliente
    )
}

@Composable
fun PantallaProductos(viewModel: ConsultaViewModel) {
    val inventario by viewModel.inventario.observeAsState(emptyList())
    ContenidoProductos(menu = viewModel.menu, inventario = inventario)
}

// Gestión de clientes: formulario de registro y listado dinámico (el más reciente primero).
@Composable
fun ContenidoClientes(
    formulario: FormularioClienteUi,
    clientes: List<FilaClienteUi>,
    error: Aviso?,
    cargando: Boolean,
    onCambiarNombre: (String) -> Unit,
    onCambiarTelefono: (String) -> Unit,
    onCambiarCorreo: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            FormularioCliente(
                formulario = formulario,
                habilitado = !cargando,
                error = error,
                onCambiarNombre = onCambiarNombre,
                onCambiarTelefono = onCambiarTelefono,
                onCambiarCorreo = onCambiarCorreo,
                onRegistrar = onRegistrar
            )
        }
        item { TituloSeccion(stringResource(R.string.titulo_clientes_registrados, clientes.size)) }
        items(clientes, key = { it.correo }) { cliente -> FilaCliente(cliente) }
    }
}

// Productos: el menú con precios e ingredientes y el stock actual del inventario.
@Composable
fun ContenidoProductos(menu: List<ProductoUi>, inventario: List<StockUi>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { TituloSeccion(stringResource(R.string.titulo_menu)) }
        items(menu, key = { it.nombre }) { producto ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FilaTexto(producto.nombre, producto.precio, destacado = true)
                    Text(producto.categoria, style = MaterialTheme.typography.labelMedium)
                    if (producto.ingredientes.isNotEmpty()) {
                        Text(producto.ingredientes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item { TituloSeccion(stringResource(R.string.titulo_inventario)) }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (inventario.isEmpty()) {
                        Text(stringResource(R.string.inventario_vacio), style = MaterialTheme.typography.bodyMedium)
                    }
                    inventario.forEach { stock ->
                        FilaTexto(stock.ingrediente, stringResource(R.string.etiqueta_unidades, stock.unidades))
                    }
                }
            }
        }
    }
}

@Composable
fun FilaCliente(cliente: FilaClienteUi) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            FilaTexto(cliente.nombre, stringResource(R.string.etiqueta_pedidos_cliente, cliente.pedidos), destacado = true)
            Text(cliente.contacto, style = MaterialTheme.typography.bodySmall)
        }
    }
}
