package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.FiltroPedidos
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/** Items antes de la primera tarjeta (título, búsqueda y filtros), para desplazarse hasta el pedido destacado. */
private const val ITEMS_ANTES_DE_LOS_PEDIDOS: Int = 3

/** Retorna el texto del chip de [filtro] en strings.xml. */
@StringRes
internal fun recursoFiltro(filtro: FiltroPedidos): Int = when (filtro) {
    FiltroPedidos.TODOS -> R.string.filtro_todos
    FiltroPedidos.EN_CURSO -> R.string.filtro_en_curso
    FiltroPedidos.ENTREGADOS -> R.string.filtro_entregados
    FiltroPedidos.CANCELADOS -> R.string.filtro_cancelados
}

/**
 * Sección Pedidos: título, búsqueda por cliente, un chip por [FiltroPedidos] y una [TarjetaPedido] por pedido.
 * [pedidos] ya viene filtrado; sin pedidos muestra "Aún no hay pedidos" o, con filtro o búsqueda, "Sin resultados".
 *
 * Cancelar abre antes un diálogo que indica si los ingredientes vuelven al inventario (Recepcionado) o no
 * (En preparación); solo "Sí, cancelar" llama a [onCancelar]. El pedido por cancelar es estado visual y se guarda
 * con `rememberSaveable`, así el diálogo sigue abierto al girar. Con [pedidoAEliminar] muestra el diálogo de
 * eliminar: "Sí, eliminar" llama a [onConfirmarEliminar], y "No" o cerrarlo, a [onCancelarEliminar].
 *
 * Cuando el pedido [idDestacado] está en la lista, se desplaza hasta su tarjeta, aunque los pedidos lleguen
 * después que el id.
 *
 * @param hayRepartidorDisponible Si es false, los pedidos En preparación no pueden enviarse a reparto.
 * @param onAvanzar Se llama con el id del pedido que se quiere avanzar.
 * @param onCompartir Se llama con el texto del pedido armado con [textoCompartirPedido].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaPedidos(
    pedidos: List<Pedido>,
    hayRepartidorDisponible: Boolean,
    idDestacado: Int?,
    filtro: FiltroPedidos,
    busqueda: String,
    pedidoAEliminar: Int?,
    onAvanzar: (Int) -> Unit,
    onCancelar: (Int) -> Unit,
    onCompartir: (String) -> Unit,
    onCambiarFiltro: (FiltroPedidos) -> Unit,
    onCambiarBusqueda: (String) -> Unit,
    onPedirEliminar: (Int) -> Unit,
    onConfirmarEliminar: () -> Unit,
    onCancelarEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var idPorCancelar: Int? by rememberSaveable { mutableStateOf(null) }
    val contexto: Context = LocalContext.current
    val estadoLista: LazyListState = rememberLazyListState()
    val indiceDestacado: Int = pedidos.indexOfFirst { pedido: Pedido -> pedido.idPedido == idDestacado }

    LaunchedEffect(idDestacado, indiceDestacado) {
        if (indiceDestacado >= 0) {
            estadoLista.animateScrollToItem(indiceDestacado + ITEMS_ANTES_DE_LOS_PEDIDOS)
        }
    }

    LazyColumn(
        modifier = modifier,
        state = estadoLista,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(text = stringResource(R.string.titulo_pedidos), style = MaterialTheme.typography.titleMedium)
        }
        item {
            OutlinedTextField(
                value = busqueda,
                onValueChange = onCambiarBusqueda,
                label = { Text(text = stringResource(R.string.pedidos_buscar)) },
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FiltroPedidos.entries.forEach { opcion: FiltroPedidos ->
                    FilterChip(
                        selected = filtro == opcion,
                        onClick = { onCambiarFiltro(opcion) },
                        label = { Text(text = stringResource(recursoFiltro(opcion))) }
                    )
                }
            }
        }
        if (pedidos.isEmpty()) {
            item {
                val sinCriterios: Boolean = filtro == FiltroPedidos.TODOS && busqueda.isBlank()
                Text(
                    text = stringResource(if (sinCriterios) R.string.pedidos_vacio else R.string.sin_resultados),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        items(pedidos, key = { pedido: Pedido -> pedido.idPedido }) { pedido: Pedido ->
            TarjetaPedido(
                pedido = pedido,
                hayRepartidorDisponible = hayRepartidorDisponible,
                destacada = pedido.idPedido == idDestacado,
                onAvanzar = onAvanzar,
                onSolicitarCancelar = { idPedido: Int -> idPorCancelar = idPedido },
                onPedirEliminar = onPedirEliminar,
                onCompartir = { pedidoCompartido: Pedido ->
                    onCompartir(textoCompartirPedido(pedidoCompartido, contexto))
                }
            )
        }
    }

    val pedidoPorCancelar: Pedido? = pedidos.find { pedido: Pedido -> pedido.idPedido == idPorCancelar }
    if (pedidoPorCancelar != null) {
        AlertDialog(
            onDismissRequest = { idPorCancelar = null },
            title = { Text(text = stringResource(R.string.dialogo_cancelar_titulo, pedidoPorCancelar.idPedido)) },
            text = {
                Text(
                    text = stringResource(
                        if (pedidoPorCancelar.estado == EstadoPedido.RECEPCIONADO) {
                            R.string.dialogo_cancelar_devuelve
                        } else {
                            R.string.dialogo_cancelar_no_devuelve
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        idPorCancelar = null
                        onCancelar(pedidoPorCancelar.idPedido)
                    }
                ) {
                    Text(text = stringResource(R.string.dialogo_si_cancelar))
                }
            },
            dismissButton = {
                TextButton(onClick = { idPorCancelar = null }) {
                    Text(text = stringResource(R.string.dialogo_no))
                }
            }
        )
    }

    if (pedidoAEliminar != null) {
        AlertDialog(
            onDismissRequest = onCancelarEliminar,
            title = { Text(text = stringResource(R.string.dialogo_eliminar_pedido_titulo, pedidoAEliminar)) },
            text = { Text(text = stringResource(R.string.dialogo_eliminar_pedido_texto)) },
            confirmButton = {
                TextButton(onClick = onConfirmarEliminar) {
                    Text(text = stringResource(R.string.dialogo_si_eliminar))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelarEliminar) {
                    Text(text = stringResource(R.string.dialogo_no))
                }
            }
        )
    }
}

/** Vista previa de [PantallaPedidos] sin pedidos. */
@Preview(showBackground = true)
@Composable
fun PantallaPedidosPreview() {
    PizzeriaAppTheme {
        PantallaPedidos(
            pedidos = emptyList(),
            hayRepartidorDisponible = true,
            idDestacado = null,
            filtro = FiltroPedidos.TODOS,
            busqueda = "",
            pedidoAEliminar = null,
            onAvanzar = { _: Int -> },
            onCancelar = { _: Int -> },
            onCompartir = { _: String -> },
            onCambiarFiltro = { _: FiltroPedidos -> },
            onCambiarBusqueda = { _: String -> },
            onPedirEliminar = { _: Int -> },
            onConfirmarEliminar = {},
            onCancelarEliminar = {}
        )
    }
}
