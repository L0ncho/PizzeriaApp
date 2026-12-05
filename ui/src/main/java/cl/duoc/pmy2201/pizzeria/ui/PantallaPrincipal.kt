package cl.duoc.pmy2201.pizzeria.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.service.SolicitudPedido
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Duración, en milisegundos, de cada Fade In y Fade Out entre el indicador de carga y las pantallas.
 * 400 ms es lo bastante largo para que el cambio se perciba como una transición suave y lo bastante corto
 * para no demorar al operador. También se usa como retraso del Fade In, para que la vista nueva empiece
 * a aparecer justo cuando la anterior terminó de desvanecerse y las dos no se vean superpuestas.
 */
private const val DURACION_FADE_MILLIS: Int = 400

/**
 * Estructura de la app: barra superior con el título y el menú de secciones, y debajo el indicador de carga
 * o la pantalla de [pantallaActual].
 *
 * - Título: en [Pantalla.INICIO] el mensaje de bienvenida; en las demás, el título de la sección ([tituloDe]).
 * - Fuera de [Pantalla.INICIO] se muestra una flecha para volver al inicio, y el botón Atrás del sistema
 *   hace lo mismo.
 * - El botón de menú abre un [DropdownMenu] con las [opcionesMenu]; al elegir una se cierra y se llama a [onNavegar].
 *   Queda deshabilitado mientras [etapaCarga] no es [EtapaCarga.LISTA].
 * - Mientras [etapaCarga] no es [EtapaCarga.LISTA] se muestra [IndicadorCarga] en vez de las pantallas.
 *
 * El indicador y cada pantalla están en su propio [AnimatedVisibility], apilados, con Fade In y Fade Out
 * de [DURACION_FADE_MILLIS]. La transición es secuencial: el Fade In espera [DURACION_FADE_MILLIS] antes de
 * empezar. Al terminar la carga, primero se desvanece el indicador y después aparece Inicio; al navegar,
 * primero se desvanece la pantalla anterior y después aparece la nueva.
 *
 * Cada pantalla se muestra dentro de un `SaveableStateProvider` con el nombre de la pantalla como clave.
 * Al navegar, la pantalla anterior sale de la composición y su estado de `rememberSaveable` se perdería.
 * El [SaveableStateHolder] lo guarda con esa clave y lo restaura al volver. Así, el formulario de
 * Nuevo pedido conserva lo escrito al ir a otra pantalla y regresar.
 *
 * No guarda la pantalla actual: la recibe y avisa con [onNavegar], para que el ViewModel la conserve
 * al girar y para poder mostrarla en vistas previas sin ViewModel. Solo recuerda si el menú está abierto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(
    pantallaActual: Pantalla,
    onNavegar: (Pantalla) -> Unit,
    etapaCarga: EtapaCarga,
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
    val listo: Boolean = etapaCarga == EtapaCarga.LISTA
    val estadosPantallas: SaveableStateHolder = rememberSaveableStateHolder()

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
                        IconButton(onClick = { menuAbierto = true }, enabled = listo) {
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
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            AnimatedVisibility(
                visible = !listo,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = DURACION_FADE_MILLIS, delayMillis = DURACION_FADE_MILLIS)
                ),
                exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS))
            ) {
                IndicadorCarga(etapa = etapaCarga)
            }
            Pantalla.entries.forEach { pantalla: Pantalla ->
                AnimatedVisibility(
                    visible = listo && pantallaActual == pantalla,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = DURACION_FADE_MILLIS, delayMillis = DURACION_FADE_MILLIS)
                    ),
                    exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS))
                ) {
                    estadosPantallas.SaveableStateProvider(key = pantalla.name) {
                        ContenidoPantalla(
                            pantalla = pantalla,
                            onNavegar = onNavegar,
                            resumen = resumen,
                            productos = productos,
                            disponibilidad = disponibilidad,
                            pedidos = pedidos,
                            clientes = clientes,
                            erroresCarga = erroresCarga,
                            ultimoResultado = ultimoResultado,
                            onValidarCliente = onValidarCliente,
                            onRegistrar = onRegistrar
                        )
                    }
                }
            }
        }
    }
}

/** Muestra la pantalla que corresponde a [pantalla], ocupando todo el espacio disponible. */
@Composable
private fun ContenidoPantalla(
    pantalla: Pantalla,
    onNavegar: (Pantalla) -> Unit,
    resumen: ResumenDia,
    productos: List<Producto>,
    disponibilidad: Map<Producto, Boolean>,
    pedidos: List<Pedido>,
    clientes: List<Cliente>,
    erroresCarga: List<String>,
    ultimoResultado: ResultadoSolicitud?,
    onValidarCliente: (nombre: String, telefono: String, correo: String, direccion: String) -> Set<CampoPedido>,
    onRegistrar: (SolicitudPedido) -> Unit
) {
    val modificador: Modifier = Modifier.fillMaxSize()
    when (pantalla) {
        Pantalla.INICIO -> PantallaInicio(
            resumen = resumen,
            erroresCarga = erroresCarga,
            onNavegar = onNavegar,
            modifier = modificador
        )
        Pantalla.NUEVO_PEDIDO -> PantallaNuevoPedido(
            productos = productos,
            disponibilidad = disponibilidad,
            ultimoResultado = ultimoResultado,
            onValidarCliente = onValidarCliente,
            onRegistrar = onRegistrar,
            modifier = modificador
        )
        Pantalla.PEDIDOS -> PantallaPedidos(pedidos = pedidos, modifier = modificador)
        Pantalla.CLIENTES -> PantallaClientes(clientes = clientes, modifier = modificador)
        Pantalla.PRODUCTOS -> PantallaProductos(
            productos = productos,
            disponibilidad = disponibilidad,
            modifier = modificador
        )
    }
}

/** Vista previa de [PantallaPrincipal] en el inicio, con la carga terminada, sin datos y con el resumen en 0. */
@Preview(showBackground = true)
@Composable
fun PantallaPrincipalPreview() {
    PizzeriaAppTheme {
        PantallaPrincipal(
            pantallaActual = Pantalla.INICIO,
            onNavegar = { _: Pantalla -> },
            etapaCarga = EtapaCarga.LISTA,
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
