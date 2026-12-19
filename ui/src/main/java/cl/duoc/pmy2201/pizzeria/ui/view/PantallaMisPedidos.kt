package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Pantalla del cliente con su título "Mis pedidos" y una tarjeta con la promoción vigente. Por ahora solo indica
 * que aún no tiene pedidos; la lista de sus pedidos se agrega en otra sección. El botón "Cerrar sesión" llama a
 * [onCerrarSesion].
 */
@Composable
fun PantallaMisPedidos(onCerrarSesion: () -> Unit, modifier: Modifier = Modifier) {
    ContenedorCuenta(modifier = modifier) {
        TituloCuenta(texto = R.string.titulo_mis_pedidos)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Text(
                text = stringResource(R.string.promocion_descuento),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(12.dp)
            )
        }
        Text(text = stringResource(R.string.mis_pedidos_vacio), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.opcion_cerrar_sesion))
        }
    }
}

/** Vista previa de [PantallaMisPedidos]. */
@Preview(showBackground = true)
@Composable
fun PantallaMisPedidosPreview() {
    PizzeriaAppTheme {
        PantallaMisPedidos(onCerrarSesion = {})
    }
}
