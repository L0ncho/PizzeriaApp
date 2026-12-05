package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/** Pantalla con los pedidos registrados en el día ([ListaPedidos]), con desplazamiento vertical. */
@Composable
fun PantallaPedidos(pedidos: List<Pedido>, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        item { ListaPedidos(pedidos = pedidos) }
    }
}

/** Vista previa de [PantallaPedidos] sin pedidos. */
@Preview(showBackground = true)
@Composable
fun PantallaPedidosPreview() {
    PizzeriaAppTheme {
        PantallaPedidos(pedidos = emptyList())
    }
}
