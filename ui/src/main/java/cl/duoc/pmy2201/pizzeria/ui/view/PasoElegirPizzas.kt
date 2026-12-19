package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario
import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda
import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import cl.duoc.pmy2201.pizzeria.util.formatearTelefono
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono

/**
 * Paso 2 del formulario: el cliente de [estado] con "Cambiar datos", el tamaño (Mediana o Familiar con su recargo),
 * un [CuadroPizza] por producto en filas de 2, el total de pizzas, los errores de pizzas, la leyenda, las preferencias
 * de entrega, "Registrar" y el [mensaje] del último resultado.
 * "+" se deshabilita si la pizza no está disponible según [disponibilidad] o el total llegó a [RANGO_CANTIDAD_PIZZAS].
 */
@Composable
internal fun PasoElegirPizzas(
    estado: EstadoFormulario,
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    mensaje: MensajeOperador?,
    onVolver: () -> Unit,
    onCambiarCantidad: (Producto, Int) -> Unit,
    onCambiarTamano: (TamanoPizza) -> Unit,
    onCambiarNotas: (String) -> Unit,
    onRegistrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = stringResource(R.string.titulo_elegir_pizza), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cliente_nombre, estado.nombre.trim()),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.cliente_telefono,
                            normalizarTelefono(estado.telefono)?.let { normalizado: String -> formatearTelefono(normalizado) }
                                ?: estado.telefono
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                TextButton(onClick = onVolver) {
                    Text(text = stringResource(R.string.boton_cambiar_datos))
                }
            }

            Text(text = stringResource(R.string.etiqueta_tamano), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = estado.tamano == TamanoPizza.MEDIANA,
                    onClick = { onCambiarTamano(TamanoPizza.MEDIANA) },
                    label = { Text(text = stringResource(R.string.tamano_mediana)) }
                )
                FilterChip(
                    selected = estado.tamano == TamanoPizza.FAMILIAR,
                    onClick = { onCambiarTamano(TamanoPizza.FAMILIAR) },
                    label = {
                        Text(
                            text = stringResource(
                                R.string.tamano_familiar_recargo,
                                FormatoMoneda.formatear(TamanoPizza.FAMILIAR.recargo)
                            )
                        )
                    }
                )
            }

            productos.chunked(2).forEach { fila: List<Producto> ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    fila.forEach { producto: Producto ->
                        val disponible: Boolean = disponibilidad[producto] == true
                        val cantidad: Int = estado.cantidades[producto] ?: 0
                        CuadroPizza(
                            producto = producto,
                            disponible = disponible,
                            cantidad = cantidad,
                            puedeAgregar = disponible && estado.totalPizzas < RANGO_CANTIDAD_PIZZAS.last,
                            alQuitar = { onCambiarCantidad(producto, cantidad - 1) },
                            alAgregar = { onCambiarCantidad(producto, cantidad + 1) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }

            Text(
                text = stringResource(R.string.total_pizzas, estado.totalPizzas),
                style = MaterialTheme.typography.titleSmall
            )
            if (CampoPedido.PRODUCTO in estado.camposConError) {
                Text(
                    text = stringResource(R.string.error_pizza),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (CampoPedido.CANTIDAD in estado.camposConError) {
                Text(
                    text = stringResource(R.string.error_cantidad),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(text = stringResource(R.string.leyenda_promocionable), style = MaterialTheme.typography.bodySmall)

            CampoTexto(
                valor = estado.notas,
                alCambiar = onCambiarNotas,
                etiqueta = R.string.campo_notas,
                error = null,
                conError = false,
                unaLinea = false
            )
            Button(onClick = onRegistrar, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.boton_registrar))
            }
            if (mensaje != null) TextoMensaje(mensaje = mensaje)
        }
    }
}
