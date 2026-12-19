package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.service.CampoCliente
import cl.duoc.pmy2201.pizzeria.service.FiltroClientes
import cl.duoc.pmy2201.pizzeria.service.OrdenClientes
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.AvisoClientes
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ClienteEnVista
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoClientes

/**
 * Sección Clientes: la lista con búsqueda, filtro y orden, o el formulario para crear o editar un cliente,
 * según [EstadoClientes.formularioAbierto], con un fundido entre ambos. Si hay un cliente por eliminar,
 * muestra el diálogo de confirmación. Con el formulario abierto, Atrás del sistema llama a [onCancelarFormulario].
 * Solo muestra [estado] y avisa los eventos.
 */
@Composable
fun PantallaClientes(
    estado: EstadoClientes,
    onCambiarBusqueda: (String) -> Unit,
    onCambiarFiltro: (FiltroClientes) -> Unit,
    onCambiarOrden: (OrdenClientes) -> Unit,
    onNuevoCliente: () -> Unit,
    onEditar: (Cliente) -> Unit,
    onPedirEliminar: (Cliente) -> Unit,
    onCambiarCampo: (CampoCliente, String) -> Unit,
    onCambiarPreferencias: (String) -> Unit,
    onPerderFoco: (CampoCliente) -> Unit,
    onGuardar: () -> Unit,
    onCancelarFormulario: () -> Unit,
    onConfirmarEliminar: () -> Unit,
    onCancelarEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = estado.formularioAbierto) { onCancelarFormulario() }

    Crossfade(
        targetState = estado.formularioAbierto,
        modifier = modifier,
        animationSpec = tween(durationMillis = DURACION_FADE_MILLIS),
        label = "listaOFormularioClientes"
    ) { formularioAbierto: Boolean ->
        if (formularioAbierto) {
            FormularioCliente(
                estado = estado,
                onCambiarCampo = onCambiarCampo,
                onCambiarPreferencias = onCambiarPreferencias,
                onPerderFoco = onPerderFoco,
                onGuardar = onGuardar,
                onCancelar = onCancelarFormulario
            )
        } else {
            ListaClientes(
                estado = estado,
                onCambiarBusqueda = onCambiarBusqueda,
                onCambiarFiltro = onCambiarFiltro,
                onCambiarOrden = onCambiarOrden,
                onNuevoCliente = onNuevoCliente,
                onEditar = onEditar,
                onPedirEliminar = onPedirEliminar
            )
        }
    }

    val porEliminar: Cliente? = estado.clienteAEliminar
    if (porEliminar != null) {
        AlertDialog(
            onDismissRequest = onCancelarEliminar,
            title = { Text(text = stringResource(R.string.dialogo_eliminar_titulo, porEliminar.nombre)) },
            confirmButton = {
                TextButton(onClick = onConfirmarEliminar) {
                    Text(text = stringResource(R.string.dialogo_si_eliminar))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelarEliminar) {
                    Text(text = stringResource(R.string.boton_cancelar))
                }
            }
        )
    }
}

/** Retorna el texto que se muestra para [aviso]. */
@StringRes
internal fun textoDeAviso(aviso: AvisoClientes): Int = when (aviso) {
    AvisoClientes.Guardado -> R.string.aviso_cliente_guardado
    AvisoClientes.Eliminado -> R.string.aviso_cliente_eliminado
    AvisoClientes.ConPedidosEnCurso -> R.string.aviso_cliente_con_pedidos
    AvisoClientes.Duplicado -> R.string.aviso_cliente_duplicado
}

/**
 * Lista de clientes con la búsqueda, los filtros y el orden arriba, y el botón flotante "Nuevo cliente".
 * El padding inferior deja espacio para que el botón no tape la última tarjeta.
 */
@Composable
private fun ListaClientes(
    estado: EstadoClientes,
    onCambiarBusqueda: (String) -> Unit,
    onCambiarFiltro: (FiltroClientes) -> Unit,
    onCambiarOrden: (OrdenClientes) -> Unit,
    onNuevoCliente: () -> Unit,
    onEditar: (Cliente) -> Unit,
    onPedirEliminar: (Cliente) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = estado.busqueda,
                    onValueChange = onCambiarBusqueda,
                    label = { Text(text = stringResource(R.string.clientes_buscar)) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = estado.filtro == FiltroClientes.TODOS,
                        onClick = { onCambiarFiltro(FiltroClientes.TODOS) },
                        label = { Text(text = stringResource(R.string.filtro_todos)) }
                    )
                    FilterChip(
                        selected = estado.filtro == FiltroClientes.FRECUENTES,
                        onClick = { onCambiarFiltro(FiltroClientes.FRECUENTES) },
                        label = { Text(text = stringResource(R.string.filtro_frecuentes)) }
                    )
                }
            }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.etiqueta_ordenar), style = MaterialTheme.typography.bodyMedium)
                    FilterChip(
                        selected = estado.orden == OrdenClientes.NOMBRE,
                        onClick = { onCambiarOrden(OrdenClientes.NOMBRE) },
                        label = { Text(text = stringResource(R.string.orden_nombre)) }
                    )
                    FilterChip(
                        selected = estado.orden == OrdenClientes.RECIENTES,
                        onClick = { onCambiarOrden(OrdenClientes.RECIENTES) },
                        label = { Text(text = stringResource(R.string.orden_recientes)) }
                    )
                }
            }
            if (estado.clientes.isEmpty()) {
                item {
                    Text(text = stringResource(R.string.sin_resultados), style = MaterialTheme.typography.bodyLarge)
                }
            }
            items(estado.clientes, key = { enVista: ClienteEnVista -> claveDe(enVista.cliente) }) { enVista: ClienteEnVista ->
                TarjetaCliente(enVista = enVista, onEditar = onEditar, onPedirEliminar = onPedirEliminar)
            }
        }
        ExtendedFloatingActionButton(
            text = { Text(text = stringResource(R.string.nuevo_cliente)) },
            icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
            onClick = onNuevoCliente,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

/**
 * Tarjeta de un cliente: nombre, etiqueta "Frecuente" si corresponde, teléfono formateado, correo y preferencias
 * si los tiene, y los botones Editar y Eliminar.
 */
@Composable
private fun TarjetaCliente(
    enVista: ClienteEnVista,
    onEditar: (Cliente) -> Unit,
    onPedirEliminar: (Cliente) -> Unit
) {
    val cliente: Cliente = enVista.cliente
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = cliente.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                if (enVista.frecuente) {
                    Text(
                        text = stringResource(R.string.etiqueta_frecuente),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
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
            if (cliente.preferencias.isNotBlank()) {
                Text(
                    text = cliente.preferencias,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onEditar(cliente) }) {
                    Text(text = stringResource(R.string.boton_editar))
                }
                TextButton(onClick = { onPedirEliminar(cliente) }) {
                    Text(text = stringResource(R.string.boton_eliminar))
                }
            }
        }
    }
}

/**
 * Formulario para crear o editar un cliente, con el error de cada campo que esté en
 * [EstadoClientes.camposConError]. El correo se muestra deshabilitado si el cliente editado ya tiene correo
 * (ver [EstadoClientes.correoEditable]).
 */
@Composable
private fun FormularioCliente(
    estado: EstadoClientes,
    onCambiarCampo: (CampoCliente, String) -> Unit,
    onCambiarPreferencias: (String) -> Unit,
    onPerderFoco: (CampoCliente) -> Unit,
    onGuardar: () -> Unit,
    onCancelar: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(
                        if (estado.editando == null) R.string.nuevo_cliente else R.string.titulo_editar_cliente
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
                CampoTexto(
                    valor = estado.nombre,
                    alCambiar = { valor: String -> onCambiarCampo(CampoCliente.NOMBRE, valor) },
                    etiqueta = R.string.campo_nombre,
                    error = R.string.error_nombre,
                    conError = CampoCliente.NOMBRE in estado.camposConError,
                    alPerderFoco = { onPerderFoco(CampoCliente.NOMBRE) }
                )
                CampoTexto(
                    valor = estado.telefono,
                    alCambiar = { valor: String -> onCambiarCampo(CampoCliente.TELEFONO, valor) },
                    etiqueta = R.string.campo_telefono,
                    error = R.string.error_telefono,
                    conError = CampoCliente.TELEFONO in estado.camposConError,
                    tipoTeclado = KeyboardType.Phone,
                    alPerderFoco = { onPerderFoco(CampoCliente.TELEFONO) }
                )
                CampoTexto(
                    valor = estado.correo,
                    alCambiar = { valor: String -> onCambiarCampo(CampoCliente.CORREO, valor) },
                    etiqueta = R.string.campo_correo,
                    error = R.string.error_correo,
                    conError = CampoCliente.CORREO in estado.camposConError,
                    tipoTeclado = KeyboardType.Email,
                    habilitado = estado.correoEditable,
                    alPerderFoco = { onPerderFoco(CampoCliente.CORREO) }
                )
                CampoTexto(
                    valor = estado.direccion,
                    alCambiar = { valor: String -> onCambiarCampo(CampoCliente.DIRECCION, valor) },
                    etiqueta = R.string.campo_direccion,
                    error = R.string.error_direccion,
                    conError = CampoCliente.DIRECCION in estado.camposConError,
                    alPerderFoco = { onPerderFoco(CampoCliente.DIRECCION) }
                )
                CampoTexto(
                    valor = estado.preferencias,
                    alCambiar = onCambiarPreferencias,
                    etiqueta = R.string.campo_preferencias,
                    error = null,
                    conError = false
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCancelar, modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.boton_cancelar))
                    }
                    Button(onClick = onGuardar, modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.boton_guardar))
                    }
                }
            }
        }
    }
}

/**
 * Clave de [cliente] en la lista. Como el cliente no tiene id, se arma con los mismos datos que definen
 * su igualdad (nombre y correo, o teléfono si no tiene correo), así es única dentro de la lista.
 */
private fun claveDe(cliente: Cliente): String {
    val contacto: String = cliente.correo?.let { correo: String -> "correo:${correo.lowercase()}" }
        ?: "telefono:${cliente.telefono}"
    return "${cliente.nombre.trim().lowercase()}|$contacto"
}

/** Vista previa de [PantallaClientes] con el estado inicial: lista vacía. */
@Preview(showBackground = true)
@Composable
fun PantallaClientesPreview() {
    PizzeriaAppTheme {
        PantallaClientes(
            estado = EstadoClientes(),
            onCambiarBusqueda = { _: String -> },
            onCambiarFiltro = { _: FiltroClientes -> },
            onCambiarOrden = { _: OrdenClientes -> },
            onNuevoCliente = {},
            onEditar = { _: Cliente -> },
            onPedirEliminar = { _: Cliente -> },
            onCambiarCampo = { _: CampoCliente, _: String -> },
            onCambiarPreferencias = { _: String -> },
            onPerderFoco = { _: CampoCliente -> },
            onGuardar = {},
            onCancelarFormulario = {},
            onConfirmarEliminar = {},
            onCancelarEliminar = {}
        )
    }
}
