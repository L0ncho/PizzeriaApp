package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Pedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [PedidoRepository] en memoria: los pedidos se pierden al cerrar la app. Los guarda en un arreglo de
 * tamaño fijo y publica la lista sin posiciones vacías. Un pedido eliminado deja su posición vacía, que no
 * se reutiliza, así que sigue ocupando capacidad.
 *
 * @param capacidad Cantidad máxima de pedidos del arreglo.
 */
class PedidoRepositoryEnMemoria(private val capacidad: Int) : PedidoRepository {

    private val arregloPedidos: Array<Pedido?> = arrayOfNulls(capacidad)
    private var cantidadPedidos: Int = 0

    private val _pedidos: MutableStateFlow<List<Pedido>> = MutableStateFlow(emptyList())

    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    /** Posiciones del arreglo ya usadas, incluidas las que quedaron vacías al eliminar. */
    override val totalRegistrados: Int
        get() = cantidadPedidos

    /**
     * Quien registra debe comprobar la capacidad antes: con el arreglo lleno lanza una excepción en vez de
     * descartar el pedido en silencio.
     *
     * @throws IllegalArgumentException si el arreglo está lleno.
     */
    override fun agregar(pedido: Pedido) {
        require(cantidadPedidos < capacidad) { "No caben más pedidos: la capacidad es $capacidad" }
        arregloPedidos[cantidadPedidos] = pedido
        cantidadPedidos++
        _pedidos.value = arregloPedidos.filterNotNull()
    }

    /** @throws IllegalArgumentException si no existe un pedido con el `idPedido` de [pedido]. */
    override fun reemplazar(pedido: Pedido) {
        val indice: Int = indiceDe(pedido.idPedido)
        require(indice >= 0) { "No existe un pedido con id ${pedido.idPedido}" }
        arregloPedidos[indice] = pedido
        _pedidos.value = arregloPedidos.filterNotNull()
    }

    /**
     * Deja vacía la posición del pedido.
     *
     * @throws IllegalArgumentException si no existe un pedido con [idPedido].
     */
    override fun eliminar(idPedido: Int) {
        val indice: Int = indiceDe(idPedido)
        require(indice >= 0) { "No existe un pedido con id $idPedido" }
        arregloPedidos[indice] = null
        _pedidos.value = arregloPedidos.filterNotNull()
    }

    /** Retorna la posición en el arreglo del pedido con id [idPedido], o -1 si no está. */
    private fun indiceDe(idPedido: Int): Int = (0 until cantidadPedidos).indexOfFirst { posicion: Int ->
        arregloPedidos[posicion]?.idPedido == idPedido
    }
}
