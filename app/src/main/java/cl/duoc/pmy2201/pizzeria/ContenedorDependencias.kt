package cl.duoc.pmy2201.pizzeria

import android.content.res.AssetManager
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.LectorCsv
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepositoryCsv
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryCsv
import cl.duoc.pmy2201.pizzeria.service.AsignacionRepartidorService
import cl.duoc.pmy2201.pizzeria.service.ClienteService
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.RegistroPedidoService
import java.io.IOException
import java.io.InputStream

/**
 * Crea una sola instancia de cada repositorio y servicio de la app y las conecta entre sí.
 * Los ViewModels reciben de aquí sus dependencias, así todos trabajan sobre los mismos repositorios,
 * que son la única fuente de verdad de los datos.
 *
 * @param assetManager Assets de donde el [LectorCsv] abre los archivos CSV. Debe ser el de la aplicación,
 * no el de una Activity, porque el lector queda guardado en los repositorios y viven tanto como la app.
 */
class ContenedorDependencias(assetManager: AssetManager) {

    private val lectorCsv: LectorCsv = LectorCsv(abrirArchivo = { nombre: String ->
        try {
            assetManager.open(nombre)
        } catch (excepcion: IOException) {
            null as InputStream?
        }
    })

    /** Carta de productos leída desde `pizzas.csv` y `recetas.csv`. */
    val productoRepository: ProductoRepository = ProductoRepositoryCsv(lectorCsv)

    /** Inventario de ingredientes leído desde `inventario.csv`. */
    val inventarioRepository: InventarioRepository = InventarioRepositoryCsv(lectorCsv)

    /** Repartidores leídos desde `repartidores.csv`. */
    val repartidorRepository: RepartidorRepository = RepartidorRepositoryCsv(lectorCsv)

    /** Clientes registrados en el día, solo en memoria. */
    val clienteRepository: ClienteRepository = ClienteRepositoryEnMemoria()

    /** Pedidos registrados en el día, solo en memoria y con capacidad [PedidoService.CAPACIDAD_PEDIDOS_DIA]. */
    val pedidoRepository: PedidoRepository =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    /** Reglas sobre los clientes del día. */
    val clienteService: ClienteService = ClienteService(clienteRepository)

    /** Verificación, descuento y reabastecimiento del inventario. */
    val inventarioService: InventarioService = InventarioService(inventarioRepository)

    private val asignacionRepartidorService: AsignacionRepartidorService =
        AsignacionRepartidorService(repartidorRepository)

    /** Registro de los pedidos del día. */
    val pedidoService: PedidoService = PedidoService(
        inventarioService = inventarioService,
        asignacionRepartidorService = asignacionRepartidorService,
        pedidoRepository = pedidoRepository
    )

    /** Validación y registro de una solicitud de pedido completa (cliente y pedido). */
    val registroPedidoService: RegistroPedidoService = RegistroPedidoService(
        clienteService = clienteService,
        pedidoService = pedidoService
    )
}
