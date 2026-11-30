package cl.duoc.pmy2201.pizzeria.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Pantalla para registrar un pedido: muestra [FormularioPedido] con desplazamiento vertical.
 * Recibe los mismos datos y acciones que el formulario.
 */
@Composable
fun PantallaNuevoPedido(
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    cargando: Boolean,
    ultimoResultado: ResultadoSolicitud?,
    onValidarCliente: (nombre: String, telefono: String, correo: String, direccion: String) -> Set<CampoPedido>,
    onRegistrar: (SolicitudPedido) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier, contentPadding = PaddingValues(16.dp)) {
        item {
            FormularioPedido(
                productos = productos,
                disponibilidad = disponibilidad,
                cargando = cargando,
                ultimoResultado = ultimoResultado,
                onValidarCliente = onValidarCliente,
                onRegistrar = onRegistrar
            )
        }
    }
}

/** Vista previa de [PantallaNuevoPedido] sin productos. */
@Preview(showBackground = true)
@Composable
fun PantallaNuevoPedidoPreview() {
    PizzeriaAppTheme {
        PantallaNuevoPedido(
            productos = emptyList(),
            disponibilidad = emptyMap(),
            cargando = false,
            ultimoResultado = null,
            onValidarCliente = { _: String, _: String, _: String, _: String -> emptySet() },
            onRegistrar = { _: SolicitudPedido -> }
        )
    }
}
