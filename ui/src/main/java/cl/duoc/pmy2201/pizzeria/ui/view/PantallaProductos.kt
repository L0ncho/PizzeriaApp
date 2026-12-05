package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda

/**
 * Pantalla con la carta: cada producto en una tarjeta con su nombre, su precio formateado con [FormatoMoneda]
 * y si está disponible según [disponibilidad]. Un producto que no aparece en [disponibilidad] se muestra
 * como no disponible.
 */
@Composable
fun PantallaProductos(
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(productos) { producto: Producto ->
            val disponible: Boolean = disponibilidad[producto] == true
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(text = producto.nombre, style = MaterialTheme.typography.titleSmall)
                    Text(text = FormatoMoneda.formatear(producto.precio), style = MaterialTheme.typography.bodyMedium)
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
        PantallaProductos(productos = emptyList(), disponibilidad = emptyMap())
    }
}
