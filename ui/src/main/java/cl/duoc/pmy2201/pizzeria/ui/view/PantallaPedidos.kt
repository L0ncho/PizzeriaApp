package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/** Items de la lista antes de la primera tarjeta: solo el título, porque el aviso aparece solo sin pedidos. */
private const val ITEMS_ANTES_DE_LOS_PEDIDOS: Int = 1

/**
 * Pantalla con los pedidos registrados en el día, con desplazamiento vertical: el título, un aviso si no hay
 * pedidos y una [TarjetaPedido] por pedido, con los botones que admite su estado y el de compartir.
 *
 * Avanzar llama directo a [onAvanzar]. Cancelar abre antes un diálogo de confirmación que indica si los
 * ingredientes vuelven al inventario (Recepcionado) o no (En preparación); solo "Sí, cancelar" llama a [onCancelar].
 * El id del pedido por cancelar se guarda con `rememberSaveable`, así el diálogo sigue abierto al girar la pantalla.
 * Si ese pedido ya no está en [pedidos], el diálogo no se muestra.
 *
 * Cuando cambia [idDestacado] y ese pedido está en [pedidos], la lista se desplaza con animación hasta su tarjeta,
 * que se muestra destacada. El índice del pedido también es clave del efecto, así el desplazamiento ocurre aunque
 * los pedidos lleguen después que el id. Antes de las tarjetas solo está el título: el aviso de lista vacía
 * nunca aparece junto a una tarjeta.
 *
 * @param hayRepartidorDisponible Si es false, los pedidos En preparación no pueden enviarse a reparto.
 * @param idDestacado Id del pedido que se muestra destacado, o null si no hay ninguno.
 * @param onAvanzar Se llama con el id del pedido que se quiere avanzar.
 * @param onCancelar Se llama con el id del pedido cuya cancelación se confirmó.
 * @param onCompartir Se llama con el texto del pedido que se quiere compartir, armado con [textoCompartirPedido].
 */
@Composable
fun PantallaPedidos(
    pedidos: List<Pedido>,
    hayRepartidorDisponible: Boolean,
    idDestacado: Int?,
    onAvanzar: (Int) -> Unit,
    onCancelar: (Int) -> Unit,
    onCompartir: (String) -> Unit,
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
        if (pedidos.isEmpty()) {
            item {
                Text(text = stringResource(R.string.pedidos_vacio), style = MaterialTheme.typography.bodyLarge)
            }
        }
        items(pedidos, key = { pedido: Pedido -> pedido.idPedido }) { pedido: Pedido ->
            TarjetaPedido(
                pedido = pedido,
                hayRepartidorDisponible = hayRepartidorDisponible,
                destacada = pedido.idPedido == idDestacado,
                onAvanzar = onAvanzar,
                onSolicitarCancelar = { idPedido: Int -> idPorCancelar = idPedido },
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
            onAvanzar = { _: Int -> },
            onCancelar = { _: Int -> },
            onCompartir = { _: String -> }
        )
    }
}
