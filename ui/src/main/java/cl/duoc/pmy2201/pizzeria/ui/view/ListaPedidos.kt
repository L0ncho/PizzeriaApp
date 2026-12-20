package cl.duoc.pmy2201.pizzeria.ui.view

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.CambioEstado
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import cl.duoc.pmy2201.pizzeria.util.formatearHora

/**
 * Retorna las pizzas de [items] como texto, por ejemplo "2 x Pepperoni (Familiar), 1 x Napolitana"; el tamaño
 * va solo si [nombreTamano] le da nombre. Recibe [nombreTamano] para probarse sin recursos de Android.
 */
fun textoPizzas(items: List<ItemPedido>, nombreTamano: (TamanoPizza) -> String?): String =
    items.joinToString(", ") { item: ItemPedido ->
        val base: String = "${item.cantidad} x ${item.producto.nombre}"
        nombreTamano(item.tamano)?.let { nombre: String -> "$base ($nombre)" } ?: base
    }

/** Retorna el texto de [tamano] en strings.xml, o null para [TamanoPizza.MEDIANA], que no se escribe. */
@StringRes
fun recursoTamano(tamano: TamanoPizza): Int? = when (tamano) {
    TamanoPizza.MEDIANA -> null
    TamanoPizza.FAMILIAR -> R.string.tamano_familiar
}

/** Retorna el nombre de [tamano] leído de strings.xml con [contexto], o null si no se escribe (ver [recursoTamano]). */
fun nombreTamano(tamano: TamanoPizza, contexto: Context): String? =
    recursoTamano(tamano)?.let { id: Int -> contexto.getString(id) }

/** Retorna el texto de [estado] en strings.xml, que reemplaza a [EstadoPedido.descripcion] en pantalla. */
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
 * Tarjeta de un pedido: cliente, número y total, estado (en color de error si está cancelado), pizzas, dirección
 * de entrega y repartidor si tiene. Debajo, los botones que admite su estado:
 * - Recepcionado: pasar a preparación. En preparación: enviar a reparto, o "Esperando repartidor" deshabilitado
 *   si no [hayRepartidorDisponible]. En camino: deshabilitado, porque la entrega la registra `EntregaService`.
 * - Cancelar mientras se pueda; En camino lo muestra deshabilitado. Entregado y cancelados no tienen estos botones.
 * - Eliminar, solo en pedidos terminados (ver [EstadoPedido.enCurso]). Compartir, en todos los estados; va como
 *   hijo directo de la tarjeta porque las pruebas de la app reconocen el botón de cada pedido por el nombre del cliente.
 * - "Ver historial" despliega con un fundido cada cambio de estado con su hora; si está abierto es estado visual
 *   y se guarda con `rememberSaveable`.
 *
 * Solo avisa con el id del pedido: [onAvanzar], [onSolicitarCancelar] y [onPedirEliminar] (estos dos piden
 * confirmación). Si está [destacada] lleva borde primario y lo informa en su semántica como seleccionada.
 * Con [soloLectura] (vista del cliente) solo quedan los datos y "Ver historial".
 */
@Composable
fun TarjetaPedido(
    pedido: Pedido,
    hayRepartidorDisponible: Boolean,
    destacada: Boolean,
    onAvanzar: (Int) -> Unit,
    onSolicitarCancelar: (Int) -> Unit,
    onPedirEliminar: (Int) -> Unit,
    onCompartir: (Pedido) -> Unit,
    modifier: Modifier = Modifier,
    soloLectura: Boolean = false
) {
    val contexto: Context = LocalContext.current
    val cancelado: Boolean = pedido.estado == EstadoPedido.CANCELADO_EN_RECEPCION ||
        pedido.estado == EstadoPedido.CANCELADO_EN_PREPARACION
    val repartidor: Repartidor? = pedido.repartidor
    val puedeAvanzar: Boolean = pedido.siguienteEstado() != null
    val puedeCancelar: Boolean = pedido.estadoCancelacion() != null
    val enCamino: Boolean = pedido.estado == EstadoPedido.EN_CAMINO
    var historialAbierto: Boolean by rememberSaveable { mutableStateOf(false) }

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
                text = stringResource(
                    R.string.pedido_pizzas,
                    textoPizzas(pedido.items) { tamano: TamanoPizza -> nombreTamano(tamano, contexto) }
                ),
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
            if (!soloLectura && (puedeAvanzar || puedeCancelar)) {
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
            AnimatedVisibility(
                visible = historialAbierto,
                enter = fadeIn(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS)),
                exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS))
            ) {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    pedido.historial.forEach { cambio: CambioEstado ->
                        Text(
                            text = "${stringResource(recursoEstado(cambio.estado))} · ${formatearHora(cambio.momento)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { historialAbierto = !historialAbierto }) {
                    Text(
                        text = stringResource(
                            if (historialAbierto) R.string.boton_ocultar_historial else R.string.boton_ver_historial
                        )
                    )
                }
                if (!soloLectura && !pedido.estado.enCurso) {
                    TextButton(
                        onClick = { onPedirEliminar(pedido.idPedido) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(text = stringResource(R.string.boton_eliminar))
                    }
                }
            }
            if (!soloLectura) {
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
}

/** Botón para avanzar [pedido]; deshabilitado En camino, y En preparación si no [hayRepartidorDisponible]. */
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
