package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario

/** Sección Nuevo pedido: [FormularioPedido] con desplazamiento vertical. */
@Composable
fun PantallaNuevoPedido(
    estado: EstadoFormulario,
    sugerencias: List<Cliente>,
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    ultimoResultado: ResultadoSolicitud?,
    onCambiarDatoCliente: (CampoPedido, String) -> Unit,
    onElegirCliente: (Cliente) -> Unit,
    onPerderFoco: (CampoPedido) -> Unit,
    onContinuar: () -> Unit,
    onVolver: () -> Unit,
    onCambiarCantidad: (Producto, Int) -> Unit,
    onCambiarTamano: (TamanoPizza) -> Unit,
    onCambiarNotas: (String) -> Unit,
    onRegistrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        item {
            FormularioPedido(
                estado = estado,
                sugerencias = sugerencias,
                productos = productos,
                disponibilidad = disponibilidad,
                ultimoResultado = ultimoResultado,
                onCambiarDatoCliente = onCambiarDatoCliente,
                onElegirCliente = onElegirCliente,
                onPerderFoco = onPerderFoco,
                onContinuar = onContinuar,
                onVolver = onVolver,
                onCambiarCantidad = onCambiarCantidad,
                onCambiarTamano = onCambiarTamano,
                onCambiarNotas = onCambiarNotas,
                onRegistrar = onRegistrar
            )
        }
    }
}

/** Vista previa de [PantallaNuevoPedido] con el formulario vacío y sin productos. */
@Preview(showBackground = true)
@Composable
fun PantallaNuevoPedidoPreview() {
    PizzeriaAppTheme {
        PantallaNuevoPedido(
            estado = EstadoFormulario(),
            sugerencias = emptyList(),
            productos = emptyList(),
            disponibilidad = emptyMap(),
            ultimoResultado = null,
            onCambiarDatoCliente = { _: CampoPedido, _: String -> },
            onElegirCliente = { _: Cliente -> },
            onPerderFoco = { _: CampoPedido -> },
            onContinuar = {},
            onVolver = {},
            onCambiarCantidad = { _: Producto, _: Int -> },
            onCambiarTamano = { _: TamanoPizza -> },
            onCambiarNotas = { _: String -> },
            onRegistrar = {}
        )
    }
}
