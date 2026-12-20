package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import kotlinx.coroutines.flow.StateFlow

/** Clientes registrados en el día, expuestos como [StateFlow] de solo lectura. */
interface ClienteRepository {

    /** Clientes del día, en orden de registro y sin duplicados (ver [Cliente.equals]). */
    val clientes: StateFlow<List<Cliente>>

    /** Agrega [cliente] al final, o retorna false sin agregarlo si ya hay uno igual. */
    fun agregar(cliente: Cliente): Boolean

    /** Reemplaza al cliente igual a [anterior] por [nuevo], en la misma posición. No revisa duplicados. */
    fun reemplazar(anterior: Cliente, nuevo: Cliente)

    /** Quita al cliente igual a [cliente]. */
    fun eliminar(cliente: Cliente)
}
