package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TipoPizza
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda

/** Retorna los nombres de los ingredientes de la receta de [producto], en su orden y separados por coma. */
fun textoIngredientes(producto: Producto): String = producto.ingredientes.keys.joinToString(", ")

/** Retorna el texto del chip de [tipo] en strings.xml; null es el chip "Todas". */
@StringRes
internal fun recursoFiltroProductos(tipo: TipoPizza?): Int = when (tipo) {
    null -> R.string.filtro_todas
    TipoPizza.CLASICA -> R.string.filtro_clasicas
    TipoPizza.ESPECIAL -> R.string.filtro_especiales
    TipoPizza.DE_LA_CASA -> R.string.filtro_de_la_casa
}

/**
 * Sección Productos: un chip por tipo de pizza ("Todas" y uno por [TipoPizza]) y una tarjeta por producto con
 * nombre, precio, ingredientes y disponibilidad. [productos] ya viene filtrado; si queda vacío con un [filtro]
 * elegido muestra "Sin resultados". Un producto que no aparece en [disponibilidad] se muestra como no disponible.
 *
 * @param filtro Tipo elegido, o null para "Todas".
 * @param onCambiarFiltro Se llama con el tipo del chip tocado (null para "Todas").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaProductos(
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    filtro: TipoPizza?,
    onCambiarFiltro: (TipoPizza?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<TipoPizza?>(null) + TipoPizza.entries).forEach { opcion: TipoPizza? ->
                    FilterChip(
                        selected = filtro == opcion,
                        onClick = { onCambiarFiltro(opcion) },
                        label = { Text(text = stringResource(recursoFiltroProductos(opcion))) }
                    )
                }
            }
        }
        if (productos.isEmpty() && filtro != null) {
            item {
                Text(text = stringResource(R.string.sin_resultados), style = MaterialTheme.typography.bodyLarge)
            }
        }
        items(productos, key = { producto: Producto -> producto.nombre }) { producto: Producto ->
            val disponible: Boolean = disponibilidad[producto] == true
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(text = producto.nombre, style = MaterialTheme.typography.titleSmall)
                    Text(text = FormatoMoneda.formatear(producto.precio), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = stringResource(R.string.producto_ingredientes, textoIngredientes(producto)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(if (disponible) R.string.disponible else R.string.no_disponible),
                        color = if (disponible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

/** Vista previa de [PantallaProductos] sin productos. */
@Preview(showBackground = true)
@Composable
fun PantallaProductosPreview() {
    PizzeriaAppTheme {
        PantallaProductos(
            productos = emptyList(),
            disponibilidad = emptyMap(),
            filtro = null,
            onCambiarFiltro = { _: TipoPizza? -> }
        )
    }
}
