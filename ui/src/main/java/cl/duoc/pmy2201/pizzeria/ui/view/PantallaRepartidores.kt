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
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RepartidorEnVista
import cl.duoc.pmy2201.pizzeria.util.FormatoDistancia
import cl.duoc.pmy2201.pizzeria.util.formatearTelefono

/**
 * Pantalla con los repartidores, cada uno en una tarjeta con su código y nombre, su teléfono formateado
 * con [formatearTelefono], su distancia con coma decimal ([FormatoDistancia]) y su estado:
 * - Disponible, en color primario.
 * - "En reparto" y el número del pedido que lleva, si no está disponible y lleva un pedido.
 * - "No disponible", si no está disponible y no lleva pedido (por ejemplo, un repartidor que ya parte ocupado).
 *
 * Si no hay repartidores muestra un aviso, con el mismo estilo que el de [PantallaClientes].
 */
@Composable
fun PantallaRepartidores(repartidores: List<RepartidorEnVista>, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (repartidores.isEmpty()) {
            item {
                Text(text = stringResource(R.string.repartidores_vacio), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            items(repartidores, key = { enVista: RepartidorEnVista -> enVista.repartidor.id }) { enVista: RepartidorEnVista ->
                TarjetaRepartidor(enVista = enVista)
            }
        }
    }
}

/** Tarjeta de un repartidor de [PantallaRepartidores]. */
@Composable
private fun TarjetaRepartidor(enVista: RepartidorEnVista, modifier: Modifier = Modifier) {
    val repartidor: Repartidor = enVista.repartidor
    val idPedidoEnReparto: Int? = enVista.idPedidoEnReparto

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(R.string.repartidor_codigo_nombre, repartidor.id, repartidor.nombre),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.repartidor_telefono, formatearTelefono(repartidor.telefono)),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = stringResource(R.string.repartidor_distancia, FormatoDistancia.formatear(repartidor.distanciaKm)),
                style = MaterialTheme.typography.bodyMedium
            )
            when {
                repartidor.disponible -> Text(
                    text = stringResource(R.string.disponible),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium
                )
                idPedidoEnReparto != null -> {
                    Text(
                        text = stringResource(R.string.repartidor_en_reparto),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = stringResource(R.string.repartidor_lleva_pedido, idPedidoEnReparto),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                else -> Text(
                    text = stringResource(R.string.no_disponible),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

/** Vista previa de [PantallaRepartidores] sin repartidores. */
@Preview(showBackground = true)
@Composable
fun PantallaRepartidoresPreview() {
    PizzeriaAppTheme {
        PantallaRepartidores(repartidores = emptyList())
    }
}
