package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.service.FiltroPedidos
import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.service.ResultadoEliminacionPedido
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla de Pedidos: los pedidos que cumplen el filtro y la búsqueda, si hay un repartidor
 * disponible, el resultado del último cambio de estado, el pedido destacado, el pedido cuya entrega falta iniciar
 * y la eliminación pendiente de confirmar con su aviso.
 *
 * No aplica reglas de negocio: lista, avanza, cancela y elimina a través de [PedidoService]. La lista se recalcula
 * cada vez que cambian los pedidos del repositorio y al cambiar el filtro o la búsqueda. El inventario y los
 * repartidores se actualizan solos, aquí y en los otros ViewModels, porque salen de los repositorios que el
 * servicio modifica. Los `LiveData` que vienen de flujos solo emiten mientras tienen un observador activo.
 */
class PedidosViewModel(
    pedidoRepository: PedidoRepository,
    repartidorRepository: RepartidorRepository,
    private val pedidoService: PedidoService
) : ViewModel() {

    private val _pedidos: MutableLiveData<List<Pedido>> = MutableLiveData(emptyList())

    /** Pedidos del día que cumplen [filtro] y [busqueda], en orden de registro. */
    val pedidos: LiveData<List<Pedido>> = _pedidos

    private val _filtro: MutableLiveData<FiltroPedidos> = MutableLiveData(FiltroPedidos.TODOS)

    /** Filtro por estado de la lista de pedidos. */
    val filtro: LiveData<FiltroPedidos> = _filtro

    private val _busqueda: MutableLiveData<String> = MutableLiveData("")

    /** Texto buscado en el nombre o el teléfono del cliente. */
    val busqueda: LiveData<String> = _busqueda

    private val _ultimoResultado: MutableLiveData<ResultadoCambioEstado?> = MutableLiveData(null)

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

    private val _pedidoAEliminar: MutableLiveData<Int?> = MutableLiveData(null)

    /** Id del pedido cuya eliminación espera confirmación, o null si no hay ninguno. */
    val pedidoAEliminar: LiveData<Int?> = _pedidoAEliminar

    private val _avisoEliminacion: MutableLiveData<ResultadoEliminacionPedido?> = MutableLiveData(null)

    /** Resultado de la última eliminación confirmada, o null si no hay uno pendiente de mostrar. */
    val avisoEliminacion: LiveData<ResultadoEliminacionPedido?> = _avisoEliminacion

    init {
        viewModelScope.launch {
            pedidoRepository.pedidos.collect { _: List<Pedido> -> recalcular() }
        }
    }

    /** Cambia el filtro por estado y recalcula la lista. */
    fun cambiarFiltro(filtro: FiltroPedidos) {
        _filtro.value = filtro
        recalcular()
    }

    /** Cambia el texto buscado y recalcula la lista. */
    fun cambiarBusqueda(valor: String) {
        _busqueda.value = valor
        recalcular()
    }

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

    /** Pide confirmar la eliminación del pedido [idPedido]. */
    fun pedirEliminar(idPedido: Int) {
        _pedidoAEliminar.value = idPedido
    }

    /** Descarta la eliminación pendiente. */
    fun cancelarEliminar() {
        _pedidoAEliminar.value = null
    }

    /**
     * Elimina el pedido pendiente de confirmación con [PedidoService.eliminar], publica el resultado en
     * [avisoEliminacion] y recalcula la lista. Sin pedido pendiente no hace nada.
     */
    fun confirmarEliminar() {
        val idPedido: Int = _pedidoAEliminar.value ?: return
        _pedidoAEliminar.value = null
        _avisoEliminacion.value = pedidoService.eliminar(idPedido)
        recalcular()
    }

    /**
     * Destaca el pedido [idPedido], por ejemplo el de un enlace externo o una notificación. Si [idPedido] no es
     * null, primero deja el filtro en [FiltroPedidos.TODOS] y la búsqueda vacía, para que el pedido se vea en la
     * lista. Si existe según [PedidoService.buscarPorId], publica su id en [pedidoDestacado]. Si [idPedido] es
     * null (enlace inválido) o el pedido no existe, deja [pedidoDestacado] en null y publica
     * [ResultadoCambioEstado.NoEncontrado] en [ultimoResultado], así la pantalla muestra el mismo mensaje que
     * al intentar cambiar un pedido inexistente.
     */
    fun destacar(idPedido: Int?) {
        if (idPedido != null) {
            _filtro.value = FiltroPedidos.TODOS
            _busqueda.value = ""
            recalcular()
        }
        val pedido: Pedido? = idPedido?.let { id: Int -> pedidoService.buscarPorId(id) }
        if (pedido == null) {
            _pedidoDestacado.value = null
            _ultimoResultado.value = ResultadoCambioEstado.NoEncontrado
        } else {
            _pedidoDestacado.value = pedido.idPedido
        }
    }

    /**
     * Deja [ultimoResultado] y [avisoEliminacion] en null después de que la pantalla mostró su mensaje,
     * para no repetirlo.
     */
    fun mensajeMostrado() {
        _ultimoResultado.value = null
        _avisoEliminacion.value = null
    }

    /** Publica en [pedidos] la lista de [PedidoService.listar] con el filtro y la búsqueda actuales. */
    private fun recalcular() {
        _pedidos.value = pedidoService.listar(
            filtro = _filtro.value ?: FiltroPedidos.TODOS,
            busqueda = _busqueda.value.orEmpty()
        )
    }
}
