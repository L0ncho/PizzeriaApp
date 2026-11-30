package cl.duoc.pmy2201.pizzeria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.pmy2201.pizzeria.R
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Estructura de la app: barra superior con el título y el menú de secciones, y debajo la pantalla de
 * [pantallaActual].
 *
 * - Título: en [Pantalla.INICIO] el mensaje de bienvenida; en las demás, el título de la sección ([tituloDe]).
 * - Fuera de [Pantalla.INICIO] se muestra una flecha para volver al inicio, y el botón Atrás del sistema
 *   hace lo mismo.
 * - El botón de menú abre un [DropdownMenu] con las [opcionesMenu]; al elegir una se cierra y se llama a [onNavegar].
 *
 * No guarda la pantalla actual: la recibe y avisa con [onNavegar], para que el ViewModel la conserve
 * al girar y para poder mostrarla en vistas previas sin ViewModel. Solo recuerda si el menú está abierto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(
    pantallaActual: Pantalla,
    onNavegar: (Pantalla) -> Unit,
    cargando: Boolean,
    resumen: ResumenDia,
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    pedidos: List<Pedido>,
    clientes: List<Cliente>,
    erroresCarga: List<String>,
    ultimoResultado: ResultadoSolicitud?,
    onValidarCliente: (nombre: String, telefono: String, correo: String, direccion: String) -> Set<CampoPedido>,
    onRegistrar: (SolicitudPedido) -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAbierto: Boolean by remember { mutableStateOf(false) }
    val enInicio: Boolean = pantallaActual == Pantalla.INICIO

    BackHandler(enabled = !enInicio) { onNavegar(Pantalla.INICIO) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(if (enInicio) R.string.mensaje_bienvenida else tituloDe(pantallaActual)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (!enInicio) {
                        IconButton(onClick = { onNavegar(Pantalla.INICIO) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.descripcion_volver)
                            )
                        }
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.descripcion_menu)
                            )
                        }
                        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                            opcionesMenu.forEach { opcion: OpcionMenu ->
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(opcion.titulo)) },
                                    leadingIcon = { Icon(imageVector = opcion.icono, contentDescription = null) },
                                    onClick = {
                                        menuAbierto = false
                                        onNavegar(opcion.pantalla)
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding: PaddingValues ->
        val modificadorContenido: Modifier = Modifier.padding(innerPadding)
        when (pantallaActual) {
            Pantalla.INICIO -> PantallaInicio(
                cargando = cargando,
                resumen = resumen,
                erroresCarga = erroresCarga,
                modifier = modificadorContenido
            )
            Pantalla.NUEVO_PEDIDO -> PantallaNuevoPedido(
                productos = productos,
                disponibilidad = disponibilidad,
                cargando = cargando,
                ultimoResultado = ultimoResultado,
                onValidarCliente = onValidarCliente,
                onRegistrar = onRegistrar,
                modifier = modificadorContenido
            )
            Pantalla.PEDIDOS -> PantallaPedidos(pedidos = pedidos, modifier = modificadorContenido)
            Pantalla.CLIENTES -> PantallaClientes(clientes = clientes, modifier = modificadorContenido)
            Pantalla.PRODUCTOS -> PantallaProductos(
                productos = productos,
                disponibilidad = disponibilidad,
                modifier = modificadorContenido
            )
        }
    }
}

/** Vista previa de [PantallaPrincipal] en el inicio, sin datos y con el resumen en 0. */
@Preview(showBackground = true)
@Composable
fun PantallaPrincipalPreview() {
    PizzeriaAppTheme {
        PantallaPrincipal(
            pantallaActual = Pantalla.INICIO,
            onNavegar = { _: Pantalla -> },
            cargando = false,
            resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
            productos = emptyList(),
            disponibilidad = emptyMap(),
            pedidos = emptyList(),
            clientes = emptyList(),
            erroresCarga = emptyList(),
            ultimoResultado = null,
            onValidarCliente = { _: String, _: String, _: String, _: String -> emptySet() },
            onRegistrar = { _: SolicitudPedido -> }
        )
    }
}
