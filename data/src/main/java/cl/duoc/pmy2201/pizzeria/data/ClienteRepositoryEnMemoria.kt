package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** [ClienteRepository] en memoria: los clientes se pierden al cerrar la app. */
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
     * Publica primero la lista sin [anterior]: si [nuevo] es igual a [anterior] (por ejemplo, solo cambió su
     * dirección), la lista final sería igual a la actual y el [StateFlow] no emitiría los datos nuevos.
     *
     * @throws IllegalArgumentException si [anterior] no existe.
     */
    override fun reemplazar(anterior: Cliente, nuevo: Cliente) {
        val indice: Int = _clientes.value.indexOf(anterior)
        require(indice >= 0) { "No existe el cliente ${anterior.nombre}" }
        val sinAnterior: List<Cliente> = _clientes.value.filterIndexed { posicion: Int, _: Cliente -> posicion != indice }
        _clientes.value = sinAnterior
        _clientes.value = sinAnterior.toMutableList().also { lista: MutableList<Cliente> -> lista.add(indice, nuevo) }
    }

    /** @throws IllegalArgumentException si [cliente] no existe. */
    override fun eliminar(cliente: Cliente) {
        require(cliente in _clientes.value) { "No existe el cliente ${cliente.nombre}" }
        _clientes.value = _clientes.value.filter { registrado: Cliente -> registrado != cliente }
    }
}
