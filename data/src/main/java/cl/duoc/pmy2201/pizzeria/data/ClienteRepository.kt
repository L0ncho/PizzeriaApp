package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import kotlinx.coroutines.flow.StateFlow

/**
 * Guarda los clientes registrados en el día. Es la única fuente de verdad de los clientes:
 * los expone como [StateFlow] de solo lectura para que todos los que los consultan vean el mismo estado.
 */
interface ClienteRepository {

    /** Clientes del día, en orden de registro y sin duplicados. */
    val clientes: StateFlow<List<Cliente>>

    /**
     * Agrega [cliente] al final de [clientes]. Retorna false si ya hay un cliente igual (==),
     * en cuyo caso no se agrega (ver [Cliente.equals]).
     */
    fun agregar(cliente: Cliente): Boolean

    /**
     * Reemplaza al cliente igual (==) a [anterior] por [nuevo], en la misma posición, y publica la lista.
     * No revisa duplicados: eso lo hace el servicio.
     */
    fun reemplazar(anterior: Cliente, nuevo: Cliente)

    /** Quita de [clientes] al cliente igual (==) a [cliente] y publica la lista. */
    fun eliminar(cliente: Cliente)
}
