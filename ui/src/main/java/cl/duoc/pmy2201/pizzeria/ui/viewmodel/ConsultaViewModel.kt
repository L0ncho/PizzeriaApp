package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.model.TipoPizza
import cl.duoc.pmy2201.pizzeria.model.filtrarPorTipo
import cl.duoc.pmy2201.pizzeria.service.InventarioService
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Estado de las secciones de consulta, Productos y Repartidores. La única acción es filtrar los productos por
 * tipo; cada dato sale de los repositorios, así que se actualiza solo aunque el cambio lo haga otro ViewModel o
 * `EntregaService`.
 */
class ConsultaViewModel(
    private val productoRepository: ProductoRepository,
    pedidoRepository: PedidoRepository,
    repartidorRepository: RepartidorRepository,
    private val inventarioService: InventarioService,
    private val pedidoService: PedidoService
) : ViewModel() {

    private val _productos: MutableLiveData<List<Producto>> = MutableLiveData(emptyList())

    /** Productos de la carta cargados correctamente que cumplen [filtroProductos], en el orden de la carta. */
    val productos: LiveData<List<Producto>> = _productos

    private val _filtroProductos: MutableLiveData<TipoPizza?> = MutableLiveData(null)

    /** Tipo de pizza por el que se filtran los productos, o null para mostrar todos. */
    val filtroProductos: LiveData<TipoPizza?> = _filtroProductos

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

    init {
        viewModelScope.launch {
            productoRepository.productos.collect { _: List<Producto> -> recalcular() }
        }
    }

    /** Cambia el tipo por el que se filtran los productos (null = todos) y recalcula la lista. */
    fun cambiarFiltroProductos(tipo: TipoPizza?) {
        _filtroProductos.value = tipo
        recalcular()
    }

    /** Publica en [productos] los productos del repositorio filtrados con [filtrarPorTipo]. */
    private fun recalcular() {
        _productos.value = filtrarPorTipo(productoRepository.productos.value, _filtroProductos.value)
    }
}
