package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Repartidor
import kotlinx.coroutines.flow.StateFlow

/**
 * Repartidores con su disponibilidad vigente, expuestos como [StateFlow] de solo lectura.
 * Está vacío hasta llamar a [cargar].
 */
interface RepartidorRepository {

    /** Lee los repartidores y los publica; las llamadas siguientes no releen los datos. */
    fun cargar()

    /** Repartidores cargados correctamente. */
    val repartidores: StateFlow<List<Repartidor>>

    /** Retorna los errores de la carga; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>

    /**
     * Reemplaza al repartidor con [id] por una copia con [disponible] y publica la lista.
     * Si no hay un repartidor con ese [id], no cambia nada.
     */
    fun cambiarDisponibilidad(id: Int, disponible: Boolean)
}
