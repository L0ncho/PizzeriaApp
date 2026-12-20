package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import kotlinx.coroutines.flow.combine

/**
 * Estado de las secciones de solo consulta, Productos y Repartidores. Sin acciones: cada dato sale de los
 * repositorios, así que se actualiza solo aunque el cambio lo haga otro ViewModel o `EntregaService`.
 */
class ConsultaViewModel(
    productoRepository: ProductoRepository,
    pedidoRepository: PedidoRepository,
    repartidorRepository: RepartidorRepository,
    private val inventarioService: InventarioService,
    private val pedidoService: PedidoService
) : ViewModel() {

    /** Productos de la carta cargados correctamente. */
    val productos: LiveData<List<Producto>> = productoRepository.productos.asLiveData()

    /**
     * Si el inventario alcanza para preparar al menos una unidad de cada producto, según
     * [InventarioService.disponibilidadEnVivo]; se recalcula cada vez que cambian los productos o el inventario.
     */
    val disponibilidad: LiveData<Map<Producto, Boolean>> =
        inventarioService.disponibilidadEnVivo(productoRepository.productos).asLiveData()

    /**
     * Repartidores con el id del pedido que llevan, según [PedidoService.pedidoEnRepartoDe]. Se recalcula cuando
     * cambian los repartidores o los pedidos, porque al enviar a reparto o entregar cambian ambos.
     */
    val repartidores: LiveData<List<RepartidorEnVista>> =
        combine(repartidorRepository.repartidores, pedidoRepository.pedidos) {
                repartidoresActuales: List<Repartidor>, _: List<Pedido> ->
            repartidoresActuales.map { repartidor: Repartidor ->
                RepartidorEnVista(
                    repartidor = repartidor,
                    idPedidoEnReparto = pedidoService.pedidoEnRepartoDe(repartidor.id)?.idPedido
                )
            }
        }.asLiveData()
}
