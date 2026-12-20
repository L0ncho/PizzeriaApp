package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Producto
import kotlinx.coroutines.flow.StateFlow

/** Catálogo de productos, expuesto como [StateFlow] de solo lectura. Está vacío hasta llamar a [cargar]. */
interface ProductoRepository {

    /** Productos cargados correctamente. */
    val productos: StateFlow<List<Producto>>

    /** Lee el catálogo y lo publica; las llamadas siguientes no releen los datos. */
    fun cargar()

    /** Retorna los errores de la carga; vacío hasta llamar a [cargar]. */
    fun erroresDeCarga(): List<String>
}
