package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.utilidades.LARGO_MAXIMO_NOTAS
import com.example.pizzeriaapp.viewmodel.Aviso
import com.example.pizzeriaapp.viewmodel.BorradorPedido
import com.example.pizzeriaapp.viewmodel.FilaClienteUi
import com.example.pizzeriaapp.viewmodel.FormularioClienteUi

// Formularios sin estado propio (state hoisting): muestran lo que tiene el ViewModel y avisan
// cada cambio. La validación la hace el Modelo; aquí solo se muestran los errores que devuelve.
// Como el estado vive en el ViewModel, lo escrito se conserva al rotar la pantalla.

@Composable
fun FormularioCliente(
    formulario: FormularioClienteUi,
    habilitado: Boolean,
    error: Aviso?,
    onCambiarNombre: (String) -> Unit,
    onCambiarTelefono: (String) -> Unit,
    onCambiarCorreo: (String) -> Unit,
    onRegistrar: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloSeccion(stringResource(R.string.titulo_registrar_cliente))
            OutlinedTextField(
                value = formulario.nombre,
                onValueChange = onCambiarNombre,
                label = { Text(stringResource(R.string.campo_nombre)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = formulario.telefono,
                onValueChange = onCambiarTelefono,
                label = { Text(stringResource(R.string.campo_telefono)) },
                placeholder = { Text("+56 9 1234 5678") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = formulario.correo,
                onValueChange = onCambiarCorreo,
                label = { Text(stringResource(R.string.campo_correo)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth()
            )
            MensajesError(error)
            Button(onClick = onRegistrar, enabled = habilitado, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.boton_registrar_cliente))
            }
        }
    }
}

// Formulario de pedido (FormularioPedidoActivity): cliente, cantidades, dirección y notas.
// Los OutlinedTextField se validan en tiempo real: el ViewModel recalcula el error con cada letra
// y aquí solo se muestra (isError + supportingText). El total estimado llega listo del ViewModel.
@Composable
fun FormularioPedido(
    clientes: List<FilaClienteUi>,
    productos: List<String>,
    precios: Map<String, String>,
    borrador: BorradorPedido,
    habilitado: Boolean,
    error: Aviso?,
    onElegirCliente: (String) -> Unit,
    onCambiarCantidad: (String, Int) -> Unit,
    onCambiarDireccion: (String) -> Unit,
    onCambiarNotas: (String) -> Unit,
    onConfirmar: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.etiqueta_elige_cliente), style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(clientes, key = { it.correo }) { cliente ->
                        FilterChip(
                            selected = cliente.correo == borrador.correoCliente,
                            onClick = { onElegirCliente(cliente.correo) },
                            label = { Text(cliente.nombre) }
                        )
                    }
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.etiqueta_productos), style = MaterialTheme.typography.titleMedium)
                productos.forEach { producto ->
                    SelectorCantidad(
                        producto = producto,
                        precio = precios[producto].orEmpty(),
                        cantidad = borrador.cantidadDe(producto),
                        onCambiar = { nueva -> onCambiarCantidad(producto, nueva) }
                    )
                }
                FilaTexto(stringResource(R.string.etiqueta_total_estimado), borrador.total, destacado = true)
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = borrador.direccion,
                    onValueChange = onCambiarDireccion,
                    label = { Text(stringResource(R.string.campo_direccion)) },
                    singleLine = true,
                    isError = borrador.errorDireccion != null,
                    supportingText = {
                        Text(borrador.errorDireccion ?: stringResource(R.string.ayuda_direccion))
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campo-direccion")
                )
                OutlinedTextField(
                    value = borrador.notas,
                    onValueChange = onCambiarNotas,
                    label = { Text(stringResource(R.string.campo_notas)) },
                    minLines = 2,
                    maxLines = 4,
                    isError = borrador.errorNotas != null,
                    supportingText = {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(borrador.errorNotas.orEmpty(), modifier = Modifier.weight(1f))
                            Text(stringResource(R.string.contador_caracteres, borrador.notas.trim().length, LARGO_MAXIMO_NOTAS))
                        }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campo-notas")
                )
            }
        }
        MensajesError(error)
        if (!borrador.tieneProductos) {
            Text(stringResource(R.string.aviso_sin_productos), style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = onConfirmar,
            enabled = habilitado && borrador.correoCliente != null && borrador.tieneProductos,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(stringResource(R.string.boton_confirmar_pedido))
        }
    }
}

@Composable
private fun SelectorCantidad(producto: String, precio: String, cantidad: Int, onCambiar: (Int) -> Unit) {
    val restar = stringResource(R.string.accion_restar, producto)
    val sumar = stringResource(R.string.accion_sumar, producto)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(producto, fontWeight = FontWeight.Medium)
            Text(precio, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(
            onClick = { onCambiar(cantidad - 1) },
            enabled = cantidad > 0,
            modifier = Modifier.semantics { contentDescription = restar }
        ) { Text("−") }
        Text(
            text = cantidad.toString(),
            textAlign = TextAlign.Center,
            modifier = Modifier.width(40.dp)
        )
        OutlinedButton(
            onClick = { onCambiar(cantidad + 1) },
            modifier = Modifier.semantics { contentDescription = sumar }
        ) { Text("+") }
    }
}

// Lista de errores devuelta por la validación; liveRegion hace que TalkBack la lea al aparecer.
@Composable
fun MensajesError(error: Aviso?) {
    if (error == null) return
    Column(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        error.lineas.forEach { linea ->
            Text(linea, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
