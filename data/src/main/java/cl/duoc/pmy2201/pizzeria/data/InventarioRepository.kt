package cl.duoc.pmy2201.pizzeria.data

import kotlinx.coroutines.flow.StateFlow

/**
 * Acceso al inventario de ingredientes. Es el único que modifica el stock: lo expone como [StateFlow]
 * de solo lectura y lo cambia solo con [descontar] y [sumar].
 *
 * No valida las cantidades: las reglas (cantidades mayores que 0, ingrediente existente, stock suficiente
 * y desborde) las aplica el servicio de inventario antes de llamar a este repositorio.
 */
interface InventarioRepository {

    /** Inventario actual: nombre del ingrediente → cantidad disponible. */
    val inventario: StateFlow<Map<String, Int>>

    /** Resta cada cantidad de [cantidades] del stock de su ingrediente, en una sola actualización. */
    fun descontar(cantidades: Map<String, Int>)

    /** Suma [cantidad] al stock de [ingrediente]. */
    fun sumar(ingrediente: String, cantidad: Int)

    /** Devuelve la unidad del [ingrediente], o `null` si no está en el inventario. */
    fun unidadDe(ingrediente: String): String?

    /** Devuelve los errores encontrados al cargar el inventario. */
    fun erroresDeCarga(): List<String>
}
