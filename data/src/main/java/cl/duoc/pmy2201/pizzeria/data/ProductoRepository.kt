package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Producto
import kotlinx.coroutines.flow.StateFlow

/**
 * Acceso al catálogo de productos. Los datos se leen al llamar a [cargar]; antes de eso
 * [productos] y [erroresDeCarga] están vacíos.
 */
interface ProductoRepository {

    /** Productos cargados correctamente; vacío hasta llamar a [cargar]. */
    val productos: StateFlow<List<Producto>>

    /**
     * Lee el catálogo y publica los productos en [productos].
     * Llamarla más de una vez no vuelve a leer los datos.
     */
    fun cargar()

    /** Devuelve los errores encontrados al cargar el catálogo; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>
}
