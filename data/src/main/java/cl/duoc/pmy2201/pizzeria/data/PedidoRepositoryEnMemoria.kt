package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Pedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [PedidoRepository] que guarda los pedidos en memoria; se pierden al cerrar la app.
 *
 * Los pedidos se guardan en un arreglo de tamaño fijo [capacidad], que es un requisito de semanas anteriores.
 * Cada vez que se agrega, reemplaza o elimina uno, la lista sin posiciones vacías se publica en un
 * [MutableStateFlow] privado, expuesto con [asStateFlow] para que solo este repositorio pueda cambiarla.
 * Un pedido eliminado deja su posición vacía y no se reutiliza, así que sigue ocupando capacidad.
 *
 * @param capacidad Cantidad máxima de pedidos que caben en el arreglo.
 */
class PedidoRepositoryEnMemoria(private val capacidad: Int) : PedidoRepository {

    private val arregloPedidos: Array<Pedido?> = arrayOfNulls(capacidad)
    private var cantidadPedidos: Int = 0

    private val _pedidos: MutableStateFlow<List<Pedido>> = MutableStateFlow(emptyList())

    override val pedidos: StateFlow<List<Pedido>> = _pedidos.asStateFlow()

    /** Cantidad de posiciones del arreglo ya usadas, incluidas las que quedaron vacías al eliminar. */
    override val totalRegistrados: Int
        get() = cantidadPedidos

    /**
     * Agrega [pedido] en la siguiente posición libre del arreglo y publica la lista actualizada.
     * Quien registra pedidos debe comprobar la capacidad antes; agregar con el arreglo lleno es un error
     * de programación, por eso lanza [IllegalArgumentException] en vez de descartar el pedido en silencio.
     */
    override fun agregar(pedido: Pedido) {
        require(cantidadPedidos < capacidad) { "No caben más pedidos: la capacidad es $capacidad" }
        arregloPedidos[cantidadPedidos] = pedido
        cantidadPedidos++
        _pedidos.value = arregloPedidos.filterNotNull()
    }

    /**
     * Reemplaza en el arreglo el pedido con el mismo idPedido que [pedido], en la misma posición,
     * y publica la lista actualizada. Reemplazar un pedido que no existe es un error de programación,
     * por eso lanza [IllegalArgumentException], igual que [agregar] con el arreglo lleno.
     */
    override fun reemplazar(pedido: Pedido) {
        val indice: Int = indiceDe(pedido.idPedido)
        require(indice >= 0) { "No existe un pedido con id ${pedido.idPedido}" }
        arregloPedidos[indice] = pedido
        _pedidos.value = arregloPedidos.filterNotNull()
    }

    /**
     * Deja vacía la posición del pedido con id [idPedido], sin reducir [totalRegistrados], y publica la lista
     * actualizada. Eliminar un pedido que no existe lanza [IllegalArgumentException], igual que [reemplazar].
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
