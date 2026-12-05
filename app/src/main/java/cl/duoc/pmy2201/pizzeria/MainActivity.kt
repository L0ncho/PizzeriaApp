package cl.duoc.pmy2201.pizzeria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.service.ResultadoSolicitud
import cl.duoc.pmy2201.pizzeria.ui.EtapaCarga
import cl.duoc.pmy2201.pizzeria.ui.Pantalla
import cl.duoc.pmy2201.pizzeria.ui.PantallaPrincipal
import cl.duoc.pmy2201.pizzeria.ui.PedidosViewModel
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme

/**
 * Única Activity de la app. Obtiene el [ContenedorDependencias] desde [PizzeriaApplication] y crea el
 * [PedidosViewModel] con sus repositorios y servicios. Luego observa sus `LiveData` y muestra [PantallaPrincipal]
 * con esos datos. No tiene lógica propia: solo conecta el ViewModel con la interfaz del módulo `:ui`.
 *
 * El contenedor vive en la Application y no en la Activity porque la Activity se recrea al rotar: si lo creara
 * ella, cada rotación armaría repositorios nuevos. En la Application se crea una sola vez, sobrevive a la rotación
 * y así los ViewModels nunca quedan con repositorios distintos.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val contenedor: ContenedorDependencias = (application as PizzeriaApplication).contenedor
        val pedidosViewModel: PedidosViewModel by viewModels {
            viewModelFactory {
                initializer {
                    PedidosViewModel(
                        productoRepository = contenedor.productoRepository,
                        inventarioRepository = contenedor.inventarioRepository,
                        repartidorRepository = contenedor.repartidorRepository,
                        clienteService = contenedor.clienteService,
                        inventarioService = contenedor.inventarioService,
                        pedidoService = contenedor.pedidoService,
                        registroPedidoService = contenedor.registroPedidoService
                    )
                }
            }
        }

        enableEdgeToEdge()
        setContent {
            val etapaCarga: EtapaCarga by pedidosViewModel.etapaCarga.observeAsState(EtapaCarga.CARGANDO_DATOS)
            val resumen: ResumenDia by pedidosViewModel.resumen.observeAsState(
                ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null)
            )
            val productos: List<Producto> by pedidosViewModel.productos.observeAsState(emptyList())
            val pedidos: List<Pedido> by pedidosViewModel.pedidos.observeAsState(emptyList())
            val erroresCarga: List<String> by pedidosViewModel.erroresCarga.observeAsState(emptyList())
            val ultimoResultado: ResultadoSolicitud? by pedidosViewModel.ultimoResultado.observeAsState()
            val disponibilidad: Map<Producto, Boolean> by pedidosViewModel.disponibilidad.observeAsState(emptyMap())
            val pantallaActual: Pantalla by pedidosViewModel.pantallaActual.observeAsState(Pantalla.INICIO)
            val clientes: List<Cliente> by pedidosViewModel.clientes.observeAsState(emptyList())
            PizzeriaAppTheme {
                PantallaPrincipal(
                    pantallaActual = pantallaActual,
                    onNavegar = pedidosViewModel::navegarA,
                    etapaCarga = etapaCarga,
                    resumen = resumen,
                    productos = productos,
                    disponibilidad = disponibilidad,
                    pedidos = pedidos,
                    clientes = clientes,
                    erroresCarga = erroresCarga,
                    ultimoResultado = ultimoResultado,
                    onValidarCliente = pedidosViewModel::validarCliente,
                    onRegistrar = pedidosViewModel::registrarPedido
                )
            }
        }
    }
}
