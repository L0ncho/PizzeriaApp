package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import kotlinx.coroutines.flow.map

/**
 * Estado de la pantalla de Pedidos: los pedidos del día, si hay un repartidor disponible, el resultado
 * del último cambio de estado, el pedido destacado y el pedido cuya entrega falta iniciar.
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

    private val _pedidoDestacado: MutableLiveData<Int?> = MutableLiveData(null)

    /** Id del pedido que la pantalla debe mostrar destacado, o null si no hay ninguno. Ver [destacar]. */
    val pedidoDestacado: LiveData<Int?> = _pedidoDestacado

    private val _repartoPorIniciar: MutableLiveData<Int?> = MutableLiveData(null)

    /**
     * Id del pedido que acaba de salir a reparto y cuya entrega aún no se inició, o null si no hay ninguno.
     * Quien inicia la entrega llama a [repartoIniciado] para no iniciarla dos veces.
     */
    val repartoPorIniciar: LiveData<Int?> = _repartoPorIniciar

    /**
     * Avanza el pedido [idPedido] con [PedidoService.avanzarEstado] y publica el resultado en [ultimoResultado].
     * Si el pedido quedó [EstadoPedido.EN_CAMINO], publica también su id en [repartoPorIniciar].
     */
    fun avanzar(idPedido: Int) {
        val resultado: ResultadoCambioEstado = pedidoService.avanzarEstado(idPedido)
        _ultimoResultado.value = resultado
        if (resultado is ResultadoCambioEstado.Actualizado && resultado.pedido.estado == EstadoPedido.EN_CAMINO) {
            _repartoPorIniciar.value = resultado.pedido.idPedido
        }
    }

    /** Deja [repartoPorIniciar] en null después de iniciar la entrega del pedido publicado. */
    fun repartoIniciado() {
        _repartoPorIniciar.value = null
    }

    /** Cancela el pedido [idPedido] con [PedidoService.cancelar] y publica el resultado en [ultimoResultado]. */
    fun cancelar(idPedido: Int) {
        _ultimoResultado.value = pedidoService.cancelar(idPedido)
    }

    /**
     * Destaca el pedido [idPedido], por ejemplo el de un enlace externo. Si existe según [PedidoService.buscarPorId],
     * publica su id en [pedidoDestacado]. Si [idPedido] es null (enlace inválido) o el pedido no existe, deja
     * [pedidoDestacado] en null y publica [ResultadoCambioEstado.NoEncontrado] en [ultimoResultado], así la
     * pantalla muestra el mismo mensaje que al intentar cambiar un pedido inexistente.
     */
    fun destacar(idPedido: Int?) {
        val pedido: Pedido? = idPedido?.let { id: Int -> pedidoService.buscarPorId(id) }
        if (pedido == null) {
            _pedidoDestacado.value = null
            _ultimoResultado.value = ResultadoCambioEstado.NoEncontrado
        } else {
            _pedidoDestacado.value = pedido.idPedido
        }
    }

    /** Deja [ultimoResultado] en null después de que la pantalla mostró su mensaje, para no repetirlo. */
    fun mensajeMostrado() {
        _ultimoResultado.value = null
    }
}
