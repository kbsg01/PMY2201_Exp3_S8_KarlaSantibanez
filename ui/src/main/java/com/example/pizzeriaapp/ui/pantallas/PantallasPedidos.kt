package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme
import com.example.pizzeriaapp.viewmodel.PedidoUi

// Acciones que se pueden hacer sobre un pedido desde la lista o el detalle.
data class AccionesPedido(
    val onAvanzar: (Int) -> Unit = {},
    val onCancelar: (Int) -> Unit = {},
    val onCompartir: (PedidoUi) -> Unit = {},
    val onVerDetalle: (Int) -> Unit = {}
)

// Lista de pedidos (Paso 4): LazyColumn con una tarjeta por pedido. Cada tarjeta tiene título
// (cliente), descripción (estado) y botones para actualizar el estado, cancelar o compartir.
// LazyColumn solo compone las tarjetas visibles, así la lista sigue fluida con muchos pedidos.
@Composable
fun ContenidoListaPedidos(pedidos: List<PedidoUi>?, acciones: AccionesPedido) {
    // LazyColumn conserva la posición por clave: un pedido nuevo (arriba) quedaría fuera de la vista.
    // Cuando aparece uno más reciente, la lista vuelve al inicio para mostrarlo.
    val estadoLista = rememberLazyListState()
    val masReciente = pedidos?.firstOrNull()?.numero
    LaunchedEffect(masReciente) {
        if (masReciente != null) estadoLista.animateScrollToItem(0)
    }
    LazyColumn(
        state = estadoLista,
        modifier = Modifier
            .fillMaxSize()
            .testTag("lista-pedidos"),
        // Espacio extra abajo para que el botón flotante no tape la última tarjeta
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pedidos != null && pedidos.isEmpty()) {
            item { Text(stringResource(R.string.sin_pedidos), style = MaterialTheme.typography.bodyLarge) }
        }
        items(pedidos.orEmpty(), key = { it.numero }) { pedido ->
            TarjetaPedido(pedido, acciones, modifier = Modifier.animateItem())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarjetaPedido(pedido: PedidoUi, acciones: AccionesPedido, modifier: Modifier = Modifier) {
    ElevatedCard(
        onClick = { acciones.onVerDetalle(pedido.numero) },
        modifier = modifier
            .fillMaxWidth()
            .testTag("pedido-${pedido.numero}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Título: cliente y número del pedido
            FilaTexto(pedido.cliente, stringResource(R.string.etiqueta_numero_pedido, pedido.numero), destacado = true)
            // Descripción: estado actual, detalle y total
            EtiquetaEstado(pedido)
            Text(pedido.detalle, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.etiqueta_total, pedido.total), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            pedido.repartidor?.let { Text(stringResource(R.string.etiqueta_repartidor, it), style = MaterialTheme.typography.bodySmall) }
            // FlowRow: en pantallas angostas los botones bajan a una segunda línea en vez de cortarse
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                BotonesPedido(pedido, acciones)
            }
        }
    }
}

@Composable
private fun BotonesPedido(pedido: PedidoUi, acciones: AccionesPedido) {
    pedido.siguienteEstado?.let { siguiente ->
        Button(onClick = { acciones.onAvanzar(pedido.numero) }) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.boton_actualizar_estado, siguiente), modifier = Modifier.padding(start = 6.dp))
        }
    }
    if (pedido.sePuedeCancelar) {
        OutlinedButton(onClick = { acciones.onCancelar(pedido.numero) }) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.boton_cancelar), modifier = Modifier.padding(start = 6.dp))
        }
    }
    TextButton(onClick = { acciones.onCompartir(pedido) }) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.boton_compartir), modifier = Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun EtiquetaEstado(pedido: PedidoUi) {
    val colores = when {
        pedido.enCamino -> AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        pedido.siguienteEstado == null -> AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        else -> AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    }
    AssistChip(onClick = {}, label = { Text(stringResource(R.string.etiqueta_estado, pedido.estado)) }, colors = colores)
}

// Detalle de un pedido. Se abre con un intent explícito desde la lista o la notificación,
// o con el enlace externo pizzeriaapp://pedido/{número} (intent filter de DetallePedidoActivity).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContenidoDetallePedido(
    pedido: PedidoUi?,
    noEncontrado: Boolean,
    desdeEnlace: Boolean,
    acciones: AccionesPedido,
    onConfirmarEntrega: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (noEncontrado) {
            Text(stringResource(R.string.pedido_no_encontrado), style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        if (pedido == null) return@Column

        if (desdeEnlace) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirmacion-externa"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.titulo_confirmacion_externa), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.texto_confirmacion_externa), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { onConfirmarEntrega(pedido.numero) }, enabled = pedido.enCamino) {
                        Text(stringResource(R.string.boton_confirmar_entrega))
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TituloSeccion(pedido.cliente)
                EtiquetaEstado(pedido)
                Text(pedido.detalle, style = MaterialTheme.typography.bodyLarge)
                FilaTexto(stringResource(R.string.etiqueta_total, ""), pedido.total, destacado = true)
                Text(stringResource(R.string.etiqueta_fecha, pedido.fecha), style = MaterialTheme.typography.bodyMedium)
                pedido.direccion?.let { Text(stringResource(R.string.etiqueta_direccion, it), style = MaterialTheme.typography.bodyMedium) }
                pedido.notas?.let { Text(stringResource(R.string.etiqueta_notas, it), style = MaterialTheme.typography.bodyMedium) }
                pedido.repartidor?.let { Text(stringResource(R.string.etiqueta_repartidor, it), style = MaterialTheme.typography.bodyMedium) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BotonesPedido(pedido, acciones)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ListaPedidosPreview() {
    PizzeriaAppTheme {
        ContenidoListaPedidos(
            pedidos = listOf(
                PedidoUi(2, "Ana Morales", "2 x Margarita", "$21.420", "En camino", "Entregado", enCamino = true, repartidor = "Valentina Reyes"),
                PedidoUi(1, "Diego Fuentes", "1 x Pepperoni", "$11.900", "En preparación", "Listo", sePuedeCancelar = true)
            ),
            acciones = AccionesPedido()
        )
    }
}
