package com.example.pizzeriaapp.ui.pantallas

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.R
import com.example.pizzeriaapp.datos.repositorio.ResumenSistema
import com.example.pizzeriaapp.di.Sincronizacion
import com.example.pizzeriaapp.ui.theme.PizzeriaAppTheme

// Secciones a las que lleva cada botón de la pantalla principal (cada una es una Activity).
enum class Seccion(val texto: Int, val icono: ImageVector) {
    PEDIDOS(R.string.boton_pedidos, Icons.Filled.ShoppingCart),
    CLIENTES(R.string.boton_clientes, Icons.Filled.Person),
    REPARTIDORES(R.string.boton_repartidores, Icons.Filled.Face),
    PRODUCTOS(R.string.boton_productos, Icons.AutoMirrored.Filled.List)
}

// Pantalla principal (Paso 4): logo (Image), resumen del sistema (Text) y botones (Button)
// que abren las demás Activities. En pantallas anchas (tablet u horizontal) usa dos columnas.
@Composable
fun ContenidoPrincipal(
    resumen: ResumenSistema,
    sincronizacion: Sincronizacion.Registro?,
    cargando: Boolean,
    onAbrir: (Seccion) -> Unit,
    onActualizar: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val ancha = maxWidth >= 600.dp
        if (ancha) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Encabezado()
                    TarjetaResumen(resumen, sincronizacion)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BotonesSecciones(cargando, onAbrir, onActualizar)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Encabezado()
                TarjetaResumen(resumen, sincronizacion)
                BotonesSecciones(cargando, onAbrir, onActualizar)
            }
        }
    }
}

@Composable
private fun Encabezado() {
    Image(
        painter = painterResource(R.drawable.logo_pizzeria),
        contentDescription = stringResource(R.string.descripcion_logo),
        modifier = Modifier
            .size(140.dp)
            .testTag("logo")
    )
    Text(
        text = stringResource(R.string.mensaje_bienvenida),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { heading() }
    )
}

@Composable
private fun BotonesSecciones(cargando: Boolean, onAbrir: (Seccion) -> Unit, onActualizar: () -> Unit) {
    TituloSeccion(stringResource(R.string.titulo_accesos))
    Seccion.entries.forEach { seccion ->
        // El botón de pedidos es el principal; los demás usan la variante tonal (jerarquía visual)
        val contenido: @Composable () -> Unit = {
            Icon(seccion.icono, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(seccion.texto), modifier = Modifier.padding(start = 8.dp))
        }
        val modificador = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
        if (seccion == Seccion.PEDIDOS) {
            Button(onClick = { onAbrir(seccion) }, modifier = modificador) { contenido() }
        } else {
            FilledTonalButton(onClick = { onAbrir(seccion) }, modifier = modificador) { contenido() }
        }
    }
    OutlinedButton(onClick = onActualizar, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.boton_generar_resumen), modifier = Modifier.padding(start = 8.dp))
    }
}

// Resumen: total de clientes, total de pedidos, último cliente y última sincronización por Wi-Fi.
@Composable
fun TarjetaResumen(resumen: ResumenSistema, sincronizacion: Sincronizacion.Registro? = null) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("resumen"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.titulo_resumen), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Indicador(stringResource(R.string.etiqueta_total_clientes), resumen.totalClientes.toString(), Modifier.weight(1f))
                Indicador(stringResource(R.string.etiqueta_total_pedidos), resumen.totalPedidos.toString(), Modifier.weight(1f))
            }
            Indicador(
                stringResource(R.string.etiqueta_ultimo_cliente),
                resumen.ultimoCliente ?: stringResource(R.string.sin_clientes),
                Modifier.fillMaxWidth()
            )
            Text(
                text = sincronizacion?.let { stringResource(R.string.ultima_sincronizacion, it.hora, it.pedidos) }
                    ?: stringResource(R.string.sin_sincronizacion),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun Indicador(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
        Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun TituloSeccion(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.semantics { heading() }
    )
}

// Fila con un texto a la izquierda y un valor a la derecha
@Composable
fun FilaTexto(etiqueta: String, valor: String, destacado: Boolean = false) {
    val peso = if (destacado) FontWeight.Bold else FontWeight.Normal
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = etiqueta, fontWeight = peso, modifier = Modifier.weight(1f))
        Text(text = valor, fontWeight = peso)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ContenidoPrincipalPreview() {
    PizzeriaAppTheme {
        ContenidoPrincipal(
            resumen = ResumenSistema(2, 1, "Diego Fuentes"),
            sincronizacion = Sincronizacion.Registro("20:15", 1),
            cargando = false,
            onAbrir = {},
            onActualizar = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 1000, heightDp = 640)
@Composable
private fun ContenidoPrincipalTabletPreview() {
    PizzeriaAppTheme {
        ContenidoPrincipal(
            resumen = ResumenSistema(2, 1, "Diego Fuentes"),
            sincronizacion = null,
            cargando = false,
            onAbrir = {},
            onActualizar = {}
        )
    }
}
