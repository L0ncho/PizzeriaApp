package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.esPromocionable
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda

private const val MARCA_PROMOCIONABLE: String = " ★"
private const val SIMBOLO_QUITAR: String = "−"
private const val SIMBOLO_AGREGAR: String = "+"
private const val OPACIDAD_NO_DISPONIBLE: Float = 0.4f

/**
 * Cuadro de una pizza con su nombre, precio (con " ★" si es promocionable), si está disponible y una fila
 * para quitar o agregar unidades. Si tiene [cantidad] mayor que 0 se destaca con borde y fondo del color
 * primario; si no está [disponible] se ve atenuado. "−" se deshabilita en 0 y "+" cuando no [puedeAgregar].
 */
@Composable
internal fun CuadroPizza(
    producto: Producto,
    disponible: Boolean,
    cantidad: Int,
    puedeAgregar: Boolean,
    alQuitar: () -> Unit,
    alAgregar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val elegida: Boolean = cantidad > 0
    val fondo: Color =
        if (elegida) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val marca: String = if (esPromocionable(producto)) MARCA_PROMOCIONABLE else ""
    val descripcionQuitar: String = stringResource(R.string.quitar_pizza, producto.nombre)
    val descripcionAgregar: String = stringResource(R.string.agregar_pizza, producto.nombre)
    Card(
        border = if (elegida) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = fondo),
        modifier = modifier.alpha(if (disponible) 1f else OPACIDAD_NO_DISPONIBLE)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = producto.nombre, style = MaterialTheme.typography.titleSmall)
            Text(text = "${FormatoMoneda.formatear(producto.precio)}$marca", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(if (disponible) R.string.disponible else R.string.no_disponible),
                color = if (disponible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = alQuitar,
                    enabled = cantidad > 0,
                    modifier = Modifier.semantics { contentDescription = descripcionQuitar }
                ) {
                    Text(text = SIMBOLO_QUITAR, style = MaterialTheme.typography.titleLarge)
                }
                Text(text = cantidad.toString(), style = MaterialTheme.typography.titleMedium)
                IconButton(
                    onClick = alAgregar,
                    enabled = puedeAgregar,
                    modifier = Modifier.semantics { contentDescription = descripcionAgregar }
                ) {
                    Text(text = SIMBOLO_AGREGAR, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
