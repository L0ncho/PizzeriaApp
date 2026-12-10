package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ConsultaViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.MainViewModel
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.RegistroViewModel

/*
 * Rutas de la interfaz: una por sección. Cada ruta conecta el ViewModel de su sección con su pantalla
 * y la envuelve en [MarcoPantalla]. La Activity de cada sección muestra solo su ruta.
 *
 * Varios `LiveData` de los ViewModels vienen de flujos y solo emiten con un observador activo;
 * `observeAsState` los mantiene observados mientras la ruta está en la composición. Los valores
 * iniciales (listas vacías y resumen en 0) cubren el instante antes de la primera emisión.
 */

/**
 * Sección Inicio: observa [mainViewModel] y muestra [PantallaInicio].
 * Es la única ruta que usa la etapa de carga del ViewModel; las demás pasan [EtapaCarga.LISTA],
 * porque la carga inicial se muestra solo en Inicio.
 *
 * @param onNavegar Se llama con la sección elegida en el menú o en los accesos directos.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 */
@Composable
fun RutaInicio(
    mainViewModel: MainViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit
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
        onAtras = onAtras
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
 * Sección Nuevo pedido: observa [registroViewModel] y muestra [PantallaNuevoPedido].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 */
@Composable
fun RutaNuevoPedido(
    registroViewModel: RegistroViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit
) {
    val productos: List<Producto> by registroViewModel.productos.observeAsState(emptyList())
    val disponibilidad: Map<Producto, Boolean> by registroViewModel.disponibilidad.observeAsState(emptyMap())
    val ultimoResultado: ResultadoSolicitud? by registroViewModel.ultimoResultado.observeAsState()

    MarcoPantalla(
        pantalla = Pantalla.NUEVO_PEDIDO,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras
    ) {
        PantallaNuevoPedido(
            productos = productos,
            disponibilidad = disponibilidad,
            ultimoResultado = ultimoResultado,
            onValidarCliente = registroViewModel::validarCliente,
            onRegistrar = registroViewModel::registrarPedido,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Sección Pedidos: observa los pedidos de [consultaViewModel] y muestra [PantallaPedidos].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 */
@Composable
fun RutaPedidos(
    consultaViewModel: ConsultaViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit
) {
    val pedidos: List<Pedido> by consultaViewModel.pedidos.observeAsState(emptyList())

    MarcoPantalla(
        pantalla = Pantalla.PEDIDOS,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras
    ) {
        PantallaPedidos(pedidos = pedidos, modifier = Modifier.fillMaxSize())
    }
}

/**
 * Sección Clientes: observa los clientes de [consultaViewModel] y muestra [PantallaClientes].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 */
@Composable
fun RutaClientes(
    consultaViewModel: ConsultaViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit
) {
    val clientes: List<Cliente> by consultaViewModel.clientes.observeAsState(emptyList())

    MarcoPantalla(
        pantalla = Pantalla.CLIENTES,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras
    ) {
        PantallaClientes(clientes = clientes, modifier = Modifier.fillMaxSize())
    }
}

/**
 * Sección Productos: observa los productos y su disponibilidad en [consultaViewModel]
 * y muestra [PantallaProductos].
 *
 * @param onNavegar Se llama con la sección elegida en el menú.
 * @param onAtras Se llama con la flecha o el botón Atrás del sistema.
 */
@Composable
fun RutaProductos(
    consultaViewModel: ConsultaViewModel,
    onNavegar: (Pantalla) -> Unit,
    onAtras: () -> Unit
) {
    val productos: List<Producto> by consultaViewModel.productos.observeAsState(emptyList())
    val disponibilidad: Map<Producto, Boolean> by consultaViewModel.disponibilidad.observeAsState(emptyMap())

    MarcoPantalla(
        pantalla = Pantalla.PRODUCTOS,
        etapaCarga = EtapaCarga.LISTA,
        onNavegar = onNavegar,
        onAtras = onAtras
    ) {
        PantallaProductos(
            productos = productos,
            disponibilidad = disponibilidad,
            modifier = Modifier.fillMaxSize()
        )
    }
}
