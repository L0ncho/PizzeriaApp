package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda

/**
 * Devuelve las pizzas de [items] como texto, en el orden de los items: cantidad, " x " y nombre,
 * separados por ", ". Ejemplo: "2 x Pepperoni, 1 x Napolitana".
 */
fun textoPizzas(items: List<ItemPedido>): String =
    items.joinToString(", ") { item: ItemPedido -> "${item.cantidad} x ${item.producto.nombre}" }

/**
 * Retorna el texto de [estado] en strings.xml. El texto se toma de los recursos y no de
 * [EstadoPedido.descripcion] para que todos los textos de pantalla estén en strings.xml.
 */
@StringRes
fun recursoEstado(estado: EstadoPedido): Int = when (estado) {
    EstadoPedido.RECEPCIONADO -> R.string.estado_recepcionado
    EstadoPedido.EN_PREPARACION -> R.string.estado_en_preparacion
    EstadoPedido.EN_CAMINO -> R.string.estado_en_camino
    EstadoPedido.ENTREGADO -> R.string.estado_entregado
    EstadoPedido.CANCELADO_EN_RECEPCION -> R.string.estado_cancelado_en_recepcion
    EstadoPedido.CANCELADO_EN_PREPARACION -> R.string.estado_cancelado_en_preparacion
}

/**
 * Tarjeta de un pedido: nombre del cliente, número y total formateado, estado (en color de error si está
 * cancelado), pizzas (ver [textoPizzas]), dirección de entrega y, si tiene, su repartidor.
 *
 * Debajo, los botones que admite su estado según [Pedido.siguienteEstado] y [Pedido.estadoCancelacion]:
 * - Recepcionado: pasar a preparación. En preparación: enviar a reparto, o deshabilitado y "Esperando repartidor"
 *   si no [hayRepartidorDisponible]. En camino: deshabilitado, porque la entrega no se registra desde aquí.
 * - Cancelar pedido mientras se pueda cancelar; En camino lo muestra deshabilitado porque ya salió a reparto.
 * - Entregado y los cancelados no tienen botones de avance ni de cancelación.
 * - Compartir aparece en todos los estados y avisa con [onCompartir], que recibe el pedido.
 *
 * No decide si el cambio procede: solo avisa con [onAvanzar] y [onSolicitarCancelar], que reciben el id del pedido.
 * [onSolicitarCancelar] pide confirmar la cancelación; no cancela directamente.
 *
 * Si está [destacada], la tarjeta lleva un borde de 2 dp en el color primario. Además, todas las tarjetas
 * informan en su semántica si están seleccionadas, así los lectores de pantalla y las pruebas saben cuál
 * es la destacada.
 */
@Composable
fun TarjetaPedido(
    pedido: Pedido,
    hayRepartidorDisponible: Boolean,
    destacada: Boolean,
    onAvanzar: (Int) -> Unit,
    onSolicitarCancelar: (Int) -> Unit,
    onCompartir: (Pedido) -> Unit,
    modifier: Modifier = Modifier
) {
    val cancelado: Boolean = pedido.estado == EstadoPedido.CANCELADO_EN_RECEPCION ||
        pedido.estado == EstadoPedido.CANCELADO_EN_PREPARACION
    val repartidor: Repartidor? = pedido.repartidor
    val puedeAvanzar: Boolean = pedido.siguienteEstado() != null
    val puedeCancelar: Boolean = pedido.estadoCancelacion() != null
    val enCamino: Boolean = pedido.estado == EstadoPedido.EN_CAMINO

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { selected = destacada },
        border = if (destacada) BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = pedido.cliente.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(
                    R.string.pedido_numero_total,
                    pedido.idPedido,
                    FormatoMoneda.formatear(pedido.calcularTotal().total)
                ),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = stringResource(recursoEstado(pedido.estado)),
                style = MaterialTheme.typography.labelLarge,
                color = if (cancelado) MaterialTheme.colorScheme.error else Color.Unspecified
            )
            Text(
                text = stringResource(R.string.pedido_pizzas, textoPizzas(pedido.items)),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = stringResource(R.string.pedido_entrega, pedido.direccionEntrega),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (repartidor != null) {
                Text(
                    text = stringResource(R.string.pedido_repartidor, repartidor.id, repartidor.nombre),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (puedeAvanzar || puedeCancelar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (puedeAvanzar) {
                        BotonAvanzar(
                            pedido = pedido,
                            hayRepartidorDisponible = hayRepartidorDisponible,
                            onAvanzar = onAvanzar,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (puedeCancelar) {
                        OutlinedButton(
                            onClick = { onSolicitarCancelar(pedido.idPedido) },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.error),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(text = stringResource(R.string.boton_cancelar_pedido))
                        }
                    } else if (enCamino) {
                        OutlinedButton(onClick = {}, modifier = Modifier.weight(1f), enabled = false) {
                            Text(text = stringResource(R.string.boton_ya_salio))
                        }
                    }
                }
            }
            TextButton(
                onClick = { onCompartir(pedido) },
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = stringResource(R.string.boton_compartir))
            }
        }
    }
}

/**
 * Botón para avanzar [pedido] a su siguiente estado. En preparación queda deshabilitado con
 * "Esperando repartidor" si no [hayRepartidorDisponible]; En camino siempre queda deshabilitado.
 */
@Composable
private fun BotonAvanzar(
    pedido: Pedido,
    hayRepartidorDisponible: Boolean,
    onAvanzar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    @StringRes val texto: Int = when (pedido.estado) {
        EstadoPedido.EN_PREPARACION ->
            if (hayRepartidorDisponible) R.string.boton_enviar_reparto else R.string.boton_esperando_repartidor
        EstadoPedido.EN_CAMINO -> R.string.boton_en_reparto
        else -> R.string.boton_pasar_preparacion
    }
    val habilitado: Boolean = when (pedido.estado) {
        EstadoPedido.EN_PREPARACION -> hayRepartidorDisponible
        EstadoPedido.EN_CAMINO -> false
        else -> true
    }
    Button(onClick = { onAvanzar(pedido.idPedido) }, modifier = modifier, enabled = habilitado) {
        Text(text = stringResource(texto))
    }
}
