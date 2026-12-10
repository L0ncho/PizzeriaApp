package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import kotlinx.coroutines.flow.map

/**
 * Estado de la pantalla de Pedidos: los pedidos del día, si hay un repartidor disponible y el resultado
 * del último cambio de estado.
 *
 * No aplica reglas de negocio: avanza y cancela a través de [PedidoService]. Solo publica [ultimoResultado];
 * los pedidos, el inventario y los repartidores se actualizan solos, aquí y en los otros ViewModels,
 * porque salen de los repositorios que el servicio modifica. Los `LiveData` que vienen de flujos
 * solo emiten mientras tienen un observador activo.
 */
class PedidosViewModel(
    pedidoRepository: PedidoRepository,
    repartidorRepository: RepartidorRepository,
    private val pedidoService: PedidoService
) : ViewModel() {

    private val _ultimoResultado: MutableLiveData<ResultadoCambioEstado?> = MutableLiveData(null)

    /** Pedidos registrados en el día, en orden de registro. */
    val pedidos: LiveData<List<Pedido>> = pedidoRepository.pedidos.asLiveData()

    /**
     * Indica si al menos un repartidor está disponible. Se publica de nuevo cada vez que cambian los repartidores,
     * así la pantalla sabe si un pedido en preparación puede salir a reparto.
     */
    val hayRepartidorDisponible: LiveData<Boolean> =
        repartidorRepository.repartidores.map { repartidores: List<Repartidor> ->
            repartidores.any { repartidor: Repartidor -> repartidor.disponible }
        }.asLiveData()

    /** Resultado del último intento de avanzar o cancelar un pedido, o null si no hay uno pendiente de mostrar. */
    val ultimoResultado: LiveData<ResultadoCambioEstado?> = _ultimoResultado

    /** Avanza el pedido [idPedido] con [PedidoService.avanzarEstado] y publica el resultado en [ultimoResultado]. */
    fun avanzar(idPedido: Int) {
        _ultimoResultado.value = pedidoService.avanzarEstado(idPedido)
    }

    /** Cancela el pedido [idPedido] con [PedidoService.cancelar] y publica el resultado en [ultimoResultado]. */
    fun cancelar(idPedido: Int) {
        _ultimoResultado.value = pedidoService.cancelar(idPedido)
    }

    /** Deja [ultimoResultado] en null después de que la pantalla mostró su mensaje, para no repetirlo. */
    fun mensajeMostrado() {
        _ultimoResultado.value = null
    }
}
