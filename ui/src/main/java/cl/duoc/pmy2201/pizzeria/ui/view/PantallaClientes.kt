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
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Pantalla con los clientes registrados en el día, cada uno en una tarjeta con su nombre,
 * su teléfono formateado ([Cliente.telefonoParaMostrar]) y su correo, si lo tiene.
 * Si no hay clientes muestra un aviso, con el mismo estilo que el de [ListaPedidos].
 */
@Composable
fun PantallaClientes(clientes: List<Cliente>, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (clientes.isEmpty()) {
            item { Text(text = stringResource(R.string.clientes_vacio), style = MaterialTheme.typography.bodyLarge) }
        } else {
            items(clientes) { cliente: Cliente ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(text = cliente.nombre, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = stringResource(R.string.cliente_telefono, cliente.telefonoParaMostrar()),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        cliente.correo?.let { correo: String ->
                            Text(
                                text = correo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Vista previa de [PantallaClientes] sin clientes. */
@Preview(showBackground = true)
@Composable
fun PantallaClientesPreview() {
    PizzeriaAppTheme {
        PantallaClientes(clientes = emptyList())
    }
}
