package cl.duoc.pmy2201.pizzeria.data

import kotlinx.coroutines.flow.StateFlow

/**
 * Stock de ingredientes, expuesto como [StateFlow] de solo lectura y modificado solo con [actualizar].
 * Solo guarda: las validaciones y el cálculo del nuevo stock los hace `InventarioService` antes de llamarlo.
 * Está vacío hasta llamar a [cargar].
 */
interface InventarioRepository {

    /** Nombre del ingrediente → cantidad disponible. */
    val inventario: StateFlow<Map<String, Int>>

    /** Lee el inventario y lo publica; las llamadas siguientes no releen ni descartan lo cambiado con [actualizar]. */
    fun cargar()

    /** Deja cada ingrediente de [nuevasCantidades] con su cantidad, en una sola publicación; los demás no cambian. */
    fun actualizar(nuevasCantidades: Map<String, Int>)

    /** Retorna la unidad de [ingrediente], o null si no está en el inventario. */
    fun unidadDe(ingrediente: String): String?

    /** Retorna los errores de la carga; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>
}
