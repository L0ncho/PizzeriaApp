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
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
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
 * Rutas de la interfaz: una por sección. Cada ruta conecta el ViewModel de su sección con su pantalla
 * y la envuelve en [MarcoPantalla]. La Activity de cada sección muestra solo su ruta.
 * Las rutas de cuenta (login, crear cuenta y recuperación) no usan [MarcoPantalla]: sin sesión no hay menú
 * de secciones. La navegación que depende de su resultado la decide la Activity observando el ViewModel.
 * La ruta "Mis pedidos" del cliente tampoco usa [MarcoPantalla]: el cliente no tiene menú de secciones.
 *
 * Varios `LiveData` de los ViewModels vienen de flujos y solo emiten con un observador activo;
 * `observeAsState` los mantiene observados mientras la ruta está en la composición. Los valores
 * iniciales (listas vacías y resumen en 0) cubren el instante antes de la primera emisión.
 */

/**
 * Login: observa el estado de [loginViewModel] y muestra [PantallaLogin], con la configuración inicial o el ingreso.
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
 * Crear cuenta: observa el estado de [crearCuentaViewModel] y muestra [PantallaCrearCuenta].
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
 * Recuperación de contraseña: observa el estado de [recuperacionViewModel] y muestra [PantallaRecuperacion].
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
 * Mis pedidos del cliente: observa los pedidos en curso y anteriores de [misPedidosViewModel] y muestra
 * [PantallaMisPedidos].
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
 * Sección Inicio: observa [mainViewModel] y muestra [PantallaInicio].
 * Es la única ruta que usa la etapa de carga del ViewModel; las demás pasan [EtapaCarga.LISTA],
 * porque la carga inicial se muestra solo en Inicio.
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
 * Sección Nuevo pedido: observa [registroViewModel], muestra [PantallaNuevoPedido] con su estado del formulario
 * y conecta cada evento del formulario con la acción del ViewModel.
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

    MarcoPantalla(
        pantalla = Pantalla.NUEVO_PEDIDO,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras,
        onCerrarSesion = onCerrarSesion
    ) {
        PantallaNuevoPedido(
            estado = estadoFormulario,
            productos = productos,
            disponibilidad = disponibilidad,
            ultimoResultado = ultimoResultado,
            onCambiarDatoCliente = registroViewModel::cambiarDatoCliente,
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
 * Sección Pedidos: observa [pedidosViewModel], muestra [PantallaPedidos] con el pedido destacado, el filtro,
 * la búsqueda y la eliminación pendiente, y le pasa avanzar, cancelar, compartir, filtrar, buscar y eliminar.
 *
 * Si el último cambio de estado no se aplicó (no es [ResultadoCambioEstado.Actualizado]), o si hay un resultado
 * de eliminación pendiente, muestra su mensaje en un Snackbar y llama a [PedidosViewModel.mensajeMostrado] para
 * no repetirlo. El Snackbar se lanza en un scope recordado y no en el `LaunchedEffect`, porque al limpiar el
 * resultado el efecto se reinicia y cancelaría el Snackbar que se está mostrando.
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
    val pedidoDestacado: Int? by pedidosViewModel.pedidoDestacado.observeAsState(null)
    val filtro: FiltroPedidos by pedidosViewModel.filtro.observeAsState(FiltroPedidos.TODOS)
    val busqueda: String by pedidosViewModel.busqueda.observeAsState("")
    val pedidoAEliminar: Int? by pedidosViewModel.pedidoAEliminar.observeAsState(null)
    val avisoEliminacion: ResultadoEliminacionPedido? by pedidosViewModel.avisoEliminacion.observeAsState()
    val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
    val scope: CoroutineScope = rememberCoroutineScope()

    val resultado: ResultadoCambioEstado? = ultimoResultado
    val aviso: ResultadoEliminacionPedido? = avisoEliminacion
    val idMensajeCambio: Int? = when (resultado) {
        ResultadoCambioEstado.SinRepartidor -> R.string.mensaje_sin_repartidor
        ResultadoCambioEstado.NoPermitido -> R.string.mensaje_no_permitido
        ResultadoCambioEstado.NoEncontrado -> R.string.mensaje_pedido_no_encontrado
        is ResultadoCambioEstado.Actualizado, null -> null
    }
    val idMensajeEliminacion: Int? = when (aviso) {
        ResultadoEliminacionPedido.Eliminado -> R.string.aviso_pedido_eliminado
        ResultadoEliminacionPedido.EnCurso -> R.string.aviso_pedido_en_curso
        ResultadoEliminacionPedido.NoEncontrado -> R.string.mensaje_pedido_no_encontrado
        null -> null
    }
    val mensaje: String? = (idMensajeCambio ?: idMensajeEliminacion)?.let { id: Int -> stringResource(id) }

    LaunchedEffect(resultado, aviso) {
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
 * Sección Clientes: observa el estado de [clientesViewModel], muestra [PantallaClientes] y conecta cada evento
 * con la acción del ViewModel.
 *
 * Cada aviso pendiente se muestra en un Snackbar y se llama a [ClientesViewModel.avisoMostrado] para no repetirlo,
 * igual que en [RutaPedidos] (el Snackbar se lanza en un scope recordado por la misma razón).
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
 * Sección Repartidores: observa los repartidores de [consultaViewModel] y muestra [PantallaRepartidores].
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
 * Sección Productos: observa los productos y su disponibilidad en [consultaViewModel]
 * y muestra [PantallaProductos].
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
            modifier = Modifier.fillMaxSize()
        )
    }
}
