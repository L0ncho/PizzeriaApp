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

/**
 * Raíz de la interfaz: conecta los ViewModels con [PantallaPrincipal] y con cada pantalla.
 *
 * [mainViewModel] decide qué pantalla se muestra y en qué etapa va la carga. Cada pantalla observa solo
 * el ViewModel que le corresponde: Inicio a [mainViewModel], Nuevo pedido a [registroViewModel] y
 * Pedidos, Clientes y Productos a [consultaViewModel].
 *
 * Varios `LiveData` de los ViewModels vienen de flujos y solo emiten con un observador activo;
 * `observeAsState` los mantiene observados mientras su pantalla está en la composición. Los valores
 * iniciales (listas vacías y resumen en 0) cubren el instante antes de la primera emisión.
 */
@Composable
fun AppPizzeria(
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    consultaViewModel: ConsultaViewModel
) {
    val pantallaActual: Pantalla by mainViewModel.pantallaActual.observeAsState(Pantalla.INICIO)
    val etapaCarga: EtapaCarga by mainViewModel.etapaCarga.observeAsState(EtapaCarga.CARGANDO_DATOS)

    PantallaPrincipal(
        pantallaActual = pantallaActual,
        onNavegar = mainViewModel::navegarA,
        etapaCarga = etapaCarga
    ) { pantalla: Pantalla ->
        val modificador: Modifier = Modifier.fillMaxSize()
        when (pantalla) {
            Pantalla.INICIO -> {
                val resumen: ResumenDia by mainViewModel.resumen.observeAsState(
                    ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null)
                )
                val erroresCarga: List<String> by mainViewModel.erroresCarga.observeAsState(emptyList())
                PantallaInicio(
                    resumen = resumen,
                    erroresCarga = erroresCarga,
                    onNavegar = mainViewModel::navegarA,
                    modifier = modificador
                )
            }
            Pantalla.NUEVO_PEDIDO -> {
                val productos: List<Producto> by registroViewModel.productos.observeAsState(emptyList())
                val disponibilidad: Map<Producto, Boolean> by registroViewModel.disponibilidad.observeAsState(emptyMap())
                val ultimoResultado: ResultadoSolicitud? by registroViewModel.ultimoResultado.observeAsState()
                PantallaNuevoPedido(
                    productos = productos,
                    disponibilidad = disponibilidad,
                    ultimoResultado = ultimoResultado,
                    onValidarCliente = registroViewModel::validarCliente,
                    onRegistrar = registroViewModel::registrarPedido,
                    modifier = modificador
                )
            }
            Pantalla.PEDIDOS -> {
                val pedidos: List<Pedido> by consultaViewModel.pedidos.observeAsState(emptyList())
                PantallaPedidos(pedidos = pedidos, modifier = modificador)
            }
            Pantalla.CLIENTES -> {
                val clientes: List<Cliente> by consultaViewModel.clientes.observeAsState(emptyList())
                PantallaClientes(clientes = clientes, modifier = modificador)
            }
            Pantalla.PRODUCTOS -> {
                val productos: List<Producto> by consultaViewModel.productos.observeAsState(emptyList())
                val disponibilidad: Map<Producto, Boolean> by consultaViewModel.disponibilidad.observeAsState(emptyMap())
                PantallaProductos(
                    productos = productos,
                    disponibilidad = disponibilidad,
                    modifier = modificador
                )
            }
        }
    }
}
