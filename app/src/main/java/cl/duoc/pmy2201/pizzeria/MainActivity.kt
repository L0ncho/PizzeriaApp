package cl.duoc.pmy2201.pizzeria

import android.content.res.AssetManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import cl.duoc.pmy2201.pizzeria.data.LectorCsv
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
import java.io.IOException
import java.io.InputStream

/**
 * Única Activity de la app. Crea el [LectorCsv] que lee los CSV desde los assets y obtiene el
 * [PedidosViewModel], que sobrevive a la rotación. Luego observa sus `LiveData` y muestra [PantallaPrincipal]
 * con esos datos. No tiene lógica propia: solo conecta el ViewModel con la interfaz del módulo `:ui`.
 *
 * Usa `applicationContext.assets` y no los assets de la Activity porque el lector queda guardado en los
 * repositorios del ViewModel; así no retiene una Activity anterior después de una rotación.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val assetManager: AssetManager = applicationContext.assets
        val lectorCsv: LectorCsv = LectorCsv(abrirArchivo = { nombre: String ->
            try {
                assetManager.open(nombre)
            } catch (excepcion: IOException) {
                null as InputStream?
            }
        })
        val pedidosViewModel: PedidosViewModel by viewModels { PedidosViewModel.factory(lectorCsv) }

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
