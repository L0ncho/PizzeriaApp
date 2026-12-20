package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.model.TipoPizza
import cl.duoc.pmy2201.pizzeria.service.FiltroPedidos
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.service.ResultadoEliminacionPedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.AvisoClientes
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ClientesViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CrearCuentaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoClientes
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoCrearCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoLogin
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoRecuperacion
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.LoginViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MisPedidosViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PedidosViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RecuperacionViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RegistroViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RepartidorEnVista
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * Rutas de la interfaz: una por pantalla. Cada ruta observa su ViewModel, pasa el estado a su pantalla y conecta
 * los eventos con las acciones del ViewModel; la Activity muestra solo su ruta. Las secciones del operador van
 * dentro de [MarcoPantalla]; las de cuenta y "Mis pedidos" no, porque ni el login ni el cliente tienen menú de
 * secciones. La navegación que depende de un resultado (ingreso, cuenta creada) la decide la Activity.
 */

/**
 * Login: muestra [PantallaLogin] con el estado de [loginViewModel].
 *
 * @param onIrARegistro Se llama con "Regístrate".
 * @param onIrARecuperar Se llama con "¿Olvidaste tu contraseña?".
 */
@Composable
fun RutaLogin(
    loginViewModel: LoginViewModel,
    onIrARegistro: () -> Unit,
    onIrARecuperar: () -> Unit
) {
    val estado: EstadoLogin by loginViewModel.estado.observeAsState(EstadoLogin())

    PantallaLogin(
        estado = estado,
        onCambiarCorreo = loginViewModel::cambiarCorreo,
        onCambiarContrasena = loginViewModel::cambiarContrasena,
        onCambiarConfirmacion = loginViewModel::cambiarConfirmacion,
        onIngresar = loginViewModel::ingresar,
        onConfigurar = loginViewModel::configurar,
        onIrARegistro = onIrARegistro,
        onIrARecuperar = onIrARecuperar,
        onPerderFoco = loginViewModel::marcarTocado,
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Crear cuenta: muestra [PantallaCrearCuenta] con el estado de [crearCuentaViewModel].
 *
 * @param onVolverAlLogin Se llama con "Ya tengo cuenta".
 */
@Composable
fun RutaCrearCuenta(
    crearCuentaViewModel: CrearCuentaViewModel,
    onVolverAlLogin: () -> Unit
) {
    val estado: EstadoCrearCuenta by crearCuentaViewModel.estado.observeAsState(EstadoCrearCuenta())

    PantallaCrearCuenta(
        estado = estado,
        onCambiarNombre = crearCuentaViewModel::cambiarNombre,
        onCambiarTelefono = crearCuentaViewModel::cambiarTelefono,
        onCambiarCorreo = crearCuentaViewModel::cambiarCorreo,
        onCambiarDireccion = crearCuentaViewModel::cambiarDireccion,
        onCambiarContrasena = crearCuentaViewModel::cambiarContrasena,
        onCambiarConfirmacion = crearCuentaViewModel::cambiarConfirmacion,
        onCrear = crearCuentaViewModel::crear,
        onVolverAlLogin = onVolverAlLogin,
        onPerderFoco = crearCuentaViewModel::marcarTocado,
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Recuperación de contraseña: muestra [PantallaRecuperacion] con el estado de [recuperacionViewModel].
 *
 * @param onVolverAlLogin Se llama con "Volver a iniciar sesión".
 */
@Composable
fun RutaRecuperacion(
    recuperacionViewModel: RecuperacionViewModel,
    onVolverAlLogin: () -> Unit
) {
    val estado: EstadoRecuperacion by recuperacionViewModel.estado.observeAsState(EstadoRecuperacion())

    PantallaRecuperacion(
        estado = estado,
        onCambiarCorreo = recuperacionViewModel::cambiarCorreo,
        onCambiarCodigo = recuperacionViewModel::cambiarCodigo,
        onCambiarNueva = recuperacionViewModel::cambiarNueva,
        onCambiarConfirmacion = recuperacionViewModel::cambiarConfirmacion,
        onSolicitarCodigo = recuperacionViewModel::solicitarCodigo,
        onRestablecer = recuperacionViewModel::restablecer,
        onVolverASolicitar = recuperacionViewModel::volverASolicitar,
        onVolverAlLogin = onVolverAlLogin,
        onPerderFoco = recuperacionViewModel::marcarTocado,
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Mis pedidos del cliente: muestra [PantallaMisPedidos] con los pedidos en curso y anteriores de [misPedidosViewModel].
 *
 * @param onCerrarSesion Se llama con "Cerrar sesión".
 */
@Composable
fun RutaMisPedidos(
    misPedidosViewModel: MisPedidosViewModel,
    onCerrarSesion: () -> Unit
) {
    val enCurso: List<Pedido> by misPedidosViewModel.enCurso.observeAsState(emptyList())
    val anteriores: List<Pedido> by misPedidosViewModel.anteriores.observeAsState(emptyList())

    PantallaMisPedidos(
        enCurso = enCurso,
        anteriores = anteriores,
        onCerrarSesion = onCerrarSesion,
        modifier = Modifier.fillMaxSize()
    )
}

/**
 * Sección Inicio: muestra [PantallaInicio] con el resumen y los errores de carga de [mainViewModel].
 * Es la única ruta que pasa la etapa de carga real; las demás pasan [EtapaCarga.LISTA], porque los datos
 * ya los carga la Application.
 *
 * @param onNavegar Se llama con la sección elegida en el menú o en los accesos directos.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 * @param onCerrarSesion Se llama con "Cerrar sesión" del menú.
 */
@Composable
fun RutaInicio(
    mainViewModel: MainViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val etapaCarga: EtapaCarga by mainViewModel.etapaCarga.observeAsState(EtapaCarga.CARGANDO_DATOS)
    val resumen: ResumenDia by mainViewModel.resumen.observeAsState(
        ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null)
    )
    val erroresCarga: List<String> by mainViewModel.erroresCarga.observeAsState(emptyList())

    MarcoPantalla(
        pantalla = Pantalla.INICIO,
        etapaCarga = etapaCarga,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion
    ) {
        PantallaInicio(
            resumen = resumen,
            erroresCarga = erroresCarga,
            onNavegar = onNavegar,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Sección Nuevo pedido: muestra [PantallaNuevoPedido] con el formulario, los clientes sugeridos, la carta y el
 * último resultado de [registroViewModel].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 * @param onCerrarSesion Se llama con "Cerrar sesión" del menú.
 */
@Composable
fun RutaNuevoPedido(
    registroViewModel: RegistroViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val productos: List<Producto> by registroViewModel.productos.observeAsState(emptyList())
    val disponibilidad: Map<Producto, Boolean> by registroViewModel.disponibilidad.observeAsState(emptyMap())
    val ultimoResultado: ResultadoSolicitud? by registroViewModel.ultimoResultado.observeAsState()
    val estadoFormulario: EstadoFormulario by registroViewModel.estadoFormulario.observeAsState(EstadoFormulario())
    val sugerencias: List<Cliente> by registroViewModel.sugerencias.observeAsState(emptyList())

    MarcoPantalla(
        pantalla = Pantalla.NUEVO_PEDIDO,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion
    ) {
        PantallaNuevoPedido(
            estado = estadoFormulario,
            sugerencias = sugerencias,
            productos = productos,
            disponibilidad = disponibilidad,
            ultimoResultado = ultimoResultado,
            onCambiarDatoCliente = registroViewModel::cambiarDatoCliente,
            onElegirCliente = registroViewModel::elegirCliente,
            onPerderFoco = registroViewModel::marcarTocado,
            onContinuar = registroViewModel::continuar,
            onVolver = registroViewModel::volverADatosCliente,
            onCambiarCantidad = registroViewModel::cambiarCantidad,
            onCambiarTamano = registroViewModel::cambiarTamano,
            onCambiarNotas = registroViewModel::cambiarNotas,
            onRegistrar = registroViewModel::registrar,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Sección Pedidos: muestra [PantallaPedidos] con la lista, el filtro, la búsqueda, el pedido destacado y la
 * eliminación pendiente de [pedidosViewModel].
 *
 * Un cambio que no se aplicó (no es [ResultadoCambioEstado.Actualizado]), un fallo al actualizar
 * ([PedidosViewModel.falloActualizacion]) o un resultado de eliminación se muestra en un Snackbar, y se llama a
 * [PedidosViewModel.mensajeMostrado] para no repetirlo. El Snackbar se lanza en un
 * scope recordado y no en el `LaunchedEffect`, porque limpiar el resultado reinicia el efecto y lo cancelaría.
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 * @param onCerrarSesion Se llama con "Cerrar sesión" del menú.
 * @param onCompartir Se llama con el texto del pedido que se quiere compartir (ver [textoCompartirPedido]).
 */
@Composable
fun RutaPedidos(
    pedidosViewModel: PedidosViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit,
    onCompartir: (String) -> Unit
) {
    val pedidos: List<Pedido> by pedidosViewModel.pedidos.observeAsState(emptyList())
    val hayRepartidorDisponible: Boolean by pedidosViewModel.hayRepartidorDisponible.observeAsState(false)
    val ultimoResultado: ResultadoCambioEstado? by pedidosViewModel.ultimoResultado.observeAsState()
    val falloActualizacion: Boolean by pedidosViewModel.falloActualizacion.observeAsState(false)
    val pedidoDestacado: Int? by pedidosViewModel.pedidoDestacado.observeAsState(null)
    val filtro: FiltroPedidos by pedidosViewModel.filtro.observeAsState(FiltroPedidos.TODOS)
    val busqueda: String by pedidosViewModel.busqueda.observeAsState("")
    val pedidoAEliminar: Int? by pedidosViewModel.pedidoAEliminar.observeAsState(null)
    val avisoEliminacion: ResultadoEliminacionPedido? by pedidosViewModel.avisoEliminacion.observeAsState()
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val scope: CoroutineScope = rememberCoroutineScope()

    val resultado: ResultadoCambioEstado? = ultimoResultado
    val aviso: ResultadoEliminacionPedido? = avisoEliminacion
    val idMensajeCambio: Int? = if (falloActualizacion) {
        R.string.mensaje_error_actualizar_pedido
    } else {
        when (resultado) {
            ResultadoCambioEstado.SinRepartidor -> R.string.mensaje_sin_repartidor
            ResultadoCambioEstado.NoPermitido -> R.string.mensaje_no_permitido
            ResultadoCambioEstado.NoEncontrado -> R.string.mensaje_pedido_no_encontrado
            is ResultadoCambioEstado.Actualizado, null -> null
        }
    }
    val idMensajeEliminacion: Int? = when (aviso) {
        ResultadoEliminacionPedido.Eliminado -> R.string.aviso_pedido_eliminado
        ResultadoEliminacionPedido.EnCurso -> R.string.aviso_pedido_en_curso
        ResultadoEliminacionPedido.NoEncontrado -> R.string.mensaje_pedido_no_encontrado
        null -> null
    }
    val mensaje: String? = (idMensajeCambio ?: idMensajeEliminacion)?.let { id: Int -> stringResource(id) }

    LaunchedEffect(resultado, aviso, falloActualizacion) {
        if (mensaje != null) {
            pedidosViewModel.mensajeMostrado()
            scope.launch { snackbarHostState.showSnackbar(mensaje) }
        }
    }

    MarcoPantalla(
        pantalla = Pantalla.PEDIDOS,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion,
        snackbarHostState = snackbarHostState
    ) {
        PantallaPedidos(
            pedidos = pedidos,
            hayRepartidorDisponible = hayRepartidorDisponible,
            idDestacado = pedidoDestacado,
            filtro = filtro,
            busqueda = busqueda,
            pedidoAEliminar = pedidoAEliminar,
            onAvanzar = pedidosViewModel::avanzar,
            onCancelar = pedidosViewModel::cancelar,
            onCompartir = onCompartir,
            onCambiarFiltro = pedidosViewModel::cambiarFiltro,
            onCambiarBusqueda = pedidosViewModel::cambiarBusqueda,
            onPedirEliminar = pedidosViewModel::pedirEliminar,
            onConfirmarEliminar = pedidosViewModel::confirmarEliminar,
            onCancelarEliminar = pedidosViewModel::cancelarEliminar,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Sección Clientes: muestra [PantallaClientes] con el estado de [clientesViewModel]. Cada aviso se muestra en un
 * Snackbar y se llama a [ClientesViewModel.avisoMostrado], igual que en [RutaPedidos].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema, salvo con el formulario abierto.
 * @param onCerrarSesion Se llama con "Cerrar sesión" del menú.
 */
@Composable
fun RutaClientes(
    clientesViewModel: ClientesViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val estado: EstadoClientes by clientesViewModel.estado.observeAsState(EstadoClientes())
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val scope: CoroutineScope = rememberCoroutineScope()

    val aviso: AvisoClientes? = estado.aviso
    val mensaje: String? = aviso?.let { avisoPendiente: AvisoClientes -> stringResource(textoDeAviso(avisoPendiente)) }

    LaunchedEffect(aviso) {
        if (mensaje != null) {
            clientesViewModel.avisoMostrado()
            scope.launch { snackbarHostState.showSnackbar(mensaje) }
        }
    }

    MarcoPantalla(
        pantalla = Pantalla.CLIENTES,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion,
        snackbarHostState = snackbarHostState
    ) {
        PantallaClientes(
            estado = estado,
            onCambiarBusqueda = clientesViewModel::cambiarBusqueda,
            onCambiarFiltro = clientesViewModel::cambiarFiltro,
            onCambiarOrden = clientesViewModel::cambiarOrden,
            onNuevoCliente = clientesViewModel::nuevoCliente,
            onEditar = clientesViewModel::editar,
            onPedirEliminar = clientesViewModel::pedirEliminar,
            onCambiarCampo = clientesViewModel::cambiarCampo,
            onCambiarPreferencias = clientesViewModel::cambiarPreferencias,
            onPerderFoco = clientesViewModel::marcarTocado,
            onGuardar = clientesViewModel::guardar,
            onCancelarFormulario = clientesViewModel::cancelarFormulario,
            onConfirmarEliminar = clientesViewModel::confirmarEliminar,
            onCancelarEliminar = clientesViewModel::cancelarEliminar,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Sección Repartidores: muestra [PantallaRepartidores] con los repartidores de [consultaViewModel].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 * @param onCerrarSesion Se llama con "Cerrar sesión" del menú.
 */
@Composable
fun RutaRepartidores(
    consultaViewModel: ConsultaViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val repartidores: List<RepartidorEnVista> by consultaViewModel.repartidores.observeAsState(emptyList())

    MarcoPantalla(
        pantalla = Pantalla.REPARTIDORES,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion
    ) {
        PantallaRepartidores(repartidores = repartidores, modifier = Modifier.fillMaxSize())
    }
}

/**
 * Sección Productos: muestra [PantallaProductos] con los productos filtrados, su disponibilidad y el filtro por
 * tipo de [consultaViewModel].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 * @param onCerrarSesion Se llama con "Cerrar sesión" del menú.
 */
@Composable
fun RutaProductos(
    consultaViewModel: ConsultaViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    val productos: List<Producto> by consultaViewModel.productos.observeAsState(emptyList())
    val disponibilidad: Map<Producto, Boolean> by consultaViewModel.disponibilidad.observeAsState(emptyMap())
    val filtro: TipoPizza? by consultaViewModel.filtroProductos.observeAsState(null)

    MarcoPantalla(
        pantalla = Pantalla.PRODUCTOS,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion
    ) {
        PantallaProductos(
            productos = productos,
            disponibilidad = disponibilidad,
            filtro = filtro,
            onCambiarFiltro = consultaViewModel::cambiarFiltroProductos,
            modifier = Modifier.fillMaxSize()
        )
    }
}
