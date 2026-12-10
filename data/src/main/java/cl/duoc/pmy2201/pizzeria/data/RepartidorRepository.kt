package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Repartidor
import kotlinx.coroutines.flow.StateFlow

/**
 * Acceso a la lista de repartidores. Es la única fuente de verdad de los repartidores: los expone como
 * [StateFlow] de solo lectura para que todos los que los consultan vean el mismo estado.
 * Los datos se leen al llamar a [cargar]; antes de eso [repartidores] y [erroresDeCarga] están vacíos.
 */
interface RepartidorRepository {

    /**
     * Lee los repartidores y los publica en [repartidores].
     * Llamarla más de una vez no vuelve a leer los datos.
     */
    fun cargar()

    /** Repartidores cargados correctamente; lista vacía hasta llamar a [cargar]. */
    val repartidores: StateFlow<List<Repartidor>>

    /** Devuelve los errores encontrados al cargar los repartidores; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>

    /**
     * Reemplaza el repartidor con el [id] indicado por una copia con la disponibilidad [disponible]
     * y publica la lista. No valida nada: si no hay un repartidor con ese [id], no cambia nada.
     */
    fun cambiarDisponibilidad(id: Int, disponible: Boolean)
}
