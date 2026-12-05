package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import cl.duoc.pmy2201.pizzeria.data.ClienteRepository
import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import kotlinx.coroutines.flow.combine

/**
 * Estado de las pantallas de consulta: Productos, Pedidos y Clientes.
 *
 * Solo consulta: no tiene acciones ni cálculos propios. Cada dato se toma de los repositorios, que son
 * la única fuente de verdad, y se convierte a `LiveData`; por eso se actualiza solo aunque el cambio
 * lo haga otro ViewModel. Como vienen de flujos, los `LiveData` solo emiten mientras tienen un observador activo.
 */
class ConsultaViewModel(
    productoRepository: ProductoRepository,
    inventarioRepository: InventarioRepository,
    clienteRepository: ClienteRepository,
    pedidoRepository: PedidoRepository,
    private val inventarioService: InventarioService
) : ViewModel() {

    /** Productos de la carta cargados correctamente. */
    val productos: LiveData<List<Producto>> = productoRepository.productos.asLiveData()

    /**
     * Indica, para cada producto de la carta, si el inventario alcanza para preparar al menos una unidad.
     * Se publica de nuevo con [InventarioService.disponibilidad] cada vez que cambian los productos o el inventario.
     */
    val disponibilidad: LiveData<Map<Producto, Boolean>> =
        combine(productoRepository.productos, inventarioRepository.inventario) {
                productosActuales: List<Producto>, _: Map<String, Int> ->
            inventarioService.disponibilidad(productosActuales)
        }.asLiveData()

    /** Pedidos registrados en el día, en orden de registro. */
    val pedidos: LiveData<List<Pedido>> = pedidoRepository.pedidos.asLiveData()

    /** Clientes registrados en el día, en orden de registro. */
    val clientes: LiveData<List<Cliente>> = clienteRepository.clientes.asLiveData()
}
