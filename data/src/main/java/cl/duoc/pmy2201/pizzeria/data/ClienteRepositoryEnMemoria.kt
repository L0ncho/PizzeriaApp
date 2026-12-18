package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [ClienteRepository] que guarda los clientes en una lista en memoria; se pierden al cerrar la app.
 * La lista se mantiene en un [MutableStateFlow] privado y se expone con [asStateFlow], para que
 * solo este repositorio pueda cambiarla.
 */
class ClienteRepositoryEnMemoria : ClienteRepository {

    private val _clientes: MutableStateFlow<List<Cliente>> = MutableStateFlow(emptyList())

    override val clientes: StateFlow<List<Cliente>> = _clientes.asStateFlow()

    override fun agregar(cliente: Cliente): Boolean {
        val yaExiste: Boolean = cliente in _clientes.value
        if (!yaExiste) {
            _clientes.value = _clientes.value + cliente
        }
        return !yaExiste
    }

    /**
     * Reemplazar un cliente que no existe es un error de programación, por eso lanza
     * [IllegalArgumentException], igual que [PedidoRepositoryEnMemoria.reemplazar].
     */
    override fun reemplazar(anterior: Cliente, nuevo: Cliente) {
        val indice: Int = _clientes.value.indexOf(anterior)
        require(indice >= 0) { "No existe el cliente ${anterior.nombre}" }
        _clientes.value = _clientes.value.toMutableList().also { lista: MutableList<Cliente> -> lista[indice] = nuevo }
    }

    /** Eliminar un cliente que no existe es un error de programación, por eso lanza [IllegalArgumentException]. */
    override fun eliminar(cliente: Cliente) {
        require(cliente in _clientes.value) { "No existe el cliente ${cliente.nombre}" }
        _clientes.value = _clientes.value.filter { registrado: Cliente -> registrado != cliente }
    }
}
