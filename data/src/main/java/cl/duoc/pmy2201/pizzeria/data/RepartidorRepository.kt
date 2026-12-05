package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Repartidor

/**
 * Acceso a la lista de repartidores. Los datos se leen al llamar a [cargar]; antes de eso
 * [obtenerTodos] y [erroresDeCarga] retornan listas vacías.
 */
interface RepartidorRepository {

    /**
     * Lee los repartidores y los deja disponibles en [obtenerTodos].
     * Llamarla más de una vez no vuelve a leer los datos.
     */
    fun cargar()

    /** Devuelve todos los repartidores cargados correctamente; lista vacía hasta llamar a [cargar]. */
    fun obtenerTodos(): List<Repartidor>

    /** Devuelve los errores encontrados al cargar los repartidores; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>

    /**
     * Deja la disponibilidad del repartidor con el [id] indicado en [disponible].
     * No valida nada: si no hay un repartidor con ese [id], no hace nada.
     */
    fun cambiarDisponibilidad(id: Int, disponible: Boolean)
}
