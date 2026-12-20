package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/**
 * Duración, en milisegundos, de todos los fundidos de la app. En [MarcoPantalla] también es el retraso del Fade In,
 * para que el contenido aparezca cuando el indicador ya se desvaneció y no se vean superpuestos.
 */
internal const val DURACION_FADE_MILLIS: Int = 400

/**
 * Marco común de las secciones del operador: barra superior con título y menú, y debajo [IndicadorCarga]
 * mientras [etapaCarga] no es [EtapaCarga.LISTA], o el [contenido] de la sección, que debe ocupar todo el espacio.
 *
 * - Título: en [Pantalla.INICIO] el mensaje de bienvenida; en las demás, [tituloDe] la sección.
 * - Fuera de Inicio, una flecha llama a [onAtras]. El botón Atrás del sistema siempre llama a [onAtras], también
 *   en Inicio, para que la Activity decida si vuelve a Inicio o cierra la app.
 * - El menú, deshabilitado durante la carga, lista las [opcionesMenu] (avisa [onNavegar]) y al final
 *   "Cerrar sesión" (avisa [onCerrarSesion]).
 * - El contenido reserva el espacio del teclado: con edge-to-edge la ventana no se achica y el teclado taparía
 *   el campo activo.
 * - Con [snackbarHostState] muestra los Snackbars que lance quien llama.
 *
 * El indicador y el contenido se cambian con fundidos secuenciales de [DURACION_FADE_MILLIS].
 * Solo recuerda si el menú está abierto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarcoPantalla(
    pantalla: Pantalla,
    etapaCarga: EtapaCarga,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
    contenido: @Composable () -> Unit
) {
    var menuAbierto: Boolean by remember { mutableStateOf(false) }
    val enInicio: Boolean = pantalla == Pantalla.INICIO
    val listo: Boolean = etapaCarga == EtapaCarga.LISTA

    BackHandler { onAtras() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(if (enInicio) R.string.mensaje_bienvenida else tituloDe(pantalla)),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (!enInicio) {
                        IconButton(onClick = onAtras) {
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
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.opcion_cerrar_sesion)) },
                                leadingIcon = {
                                    Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                                },
                                onClick = {
                                    menuAbierto = false
                                    onCerrarSesion()
                                }
                            )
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
        },
        snackbarHost = {
            if (snackbarHostState != null) {
                SnackbarHost(hostState = snackbarHostState)
            }
        }
    ) { innerPadding: PaddingValues ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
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
            AnimatedVisibility(
                visible = listo,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = DURACION_FADE_MILLIS, delayMillis = DURACION_FADE_MILLIS)
                ),
                exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS))
            ) {
                contenido()
            }
        }
    }
}

/** Vista previa de [MarcoPantalla] en Inicio, con la carga terminada y el resumen en 0. */
@Preview(showBackground = true)
@Composable
fun MarcoPantallaPreview() {
    PizzeriaAppTheme {
        MarcoPantalla(
            pantalla = Pantalla.INICIO,
            etapaCarga = EtapaCarga.LISTA,
            onNavegar = { _: Pantalla -> },
            onAtras = {},
            onCerrarSesion = {}
        ) {
            PantallaInicio(
                resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
                erroresCarga = emptyList(),
                onNavegar = { _: Pantalla -> },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
