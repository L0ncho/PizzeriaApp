package cl.duoc.pmy2201.pizzeria.data

import kotlinx.coroutines.flow.StateFlow

/**
 * Acceso al inventario de ingredientes. Es el único que modifica el stock: lo expone como [StateFlow]
 * de solo lectura y lo cambia solo con [actualizar].
 *
 * Solo guarda cantidades: no valida ni calcula. Las reglas (cantidades mayores que 0, ingrediente existente,
 * stock suficiente y desborde) y el cálculo del nuevo stock los hace el servicio de inventario antes de llamar
 * a este repositorio.
 *
 * Los datos se leen al llamar a [cargar]; antes de eso [inventario] y [erroresDeCarga] están vacíos.
 */
interface InventarioRepository {

    /** Inventario actual: nombre del ingrediente → cantidad disponible; vacío hasta llamar a [cargar]. */
    val inventario: StateFlow<Map<String, Int>>

    /**
     * Lee el inventario y lo publica en [inventario].
     * Llamarla más de una vez no vuelve a leer los datos ni descarta los cambios hechos con [actualizar].
     */
    fun cargar()

    /**
     * Deja cada ingrediente de [nuevasCantidades] con la cantidad indicada, en una sola actualización
     * de [inventario]. Los demás ingredientes no cambian.
     */
    fun actualizar(nuevasCantidades: Map<String, Int>)

    /** Devuelve la unidad del [ingrediente], o `null` si no está en el inventario. */
    fun unidadDe(ingrediente: String): String?

    /** Devuelve los errores encontrados al cargar el inventario; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>
}
