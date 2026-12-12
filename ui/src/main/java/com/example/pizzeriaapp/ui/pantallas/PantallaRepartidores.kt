package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.viewmodel.RepartidorUi

// Repartidores de turno, del más cercano al más lejano. «Llamar» abre el marcador del teléfono
// con un intent implícito (ACTION_DIAL): no hace falta el permiso CALL_PHONE.
@Composable
fun ContenidoRepartidores(repartidores: List<RepartidorUi>, onLlamar: (RepartidorUi) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(repartidores, key = { it.nombre }) { repartidor ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(repartidor.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.repartidor_distancia, repartidor.distancia), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = repartidor.pedidoEnCurso?.let { stringResource(R.string.repartidor_lleva_pedido, it) }
                                ?: stringResource(if (repartidor.disponible) R.string.repartidor_disponible else R.string.repartidor_ocupado),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (repartidor.disponible) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                    val descripcion = stringResource(R.string.accion_llamar, repartidor.nombre)
                    FilledTonalButton(
                        onClick = { onLlamar(repartidor) },
                        modifier = Modifier.semantics { contentDescription = descripcion }
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.boton_llamar), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}
