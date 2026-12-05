package cl.duoc.pmy2201.pizzeria.ui

import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.data.ProductoRepository
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepository
import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** [ProductoRepository] falso para pruebas, con los [productos] que recibe y sin errores de carga. */
class ProductoRepositoryFalso(
    private val productos: List<Producto>
) : ProductoRepository {

    override fun obtenerTodos(): List<Producto> = productos

    override fun erroresDeCarga(): List<String> = emptyList()
}

/**
 * [InventarioRepository] falso para pruebas, sin archivo CSV.
 * Aplica cada cambio sobre [existencias], el mapa que recibe, y publica una copia en [inventario].
 * Todo ingrediente existente usa la unidad "g".
 */
class InventarioRepositoryFalso(
    private val existencias: MutableMap<String, Int>
) : InventarioRepository {

    private val _inventario: MutableStateFlow<Map<String, Int>> = MutableStateFlow(existencias.toMap())

    override val inventario: StateFlow<Map<String, Int>> = _inventario.asStateFlow()

    override fun descontar(cantidades: Map<String, Int>) {
        cantidades.forEach { (ingrediente: String, cantidad: Int) ->
            existencias[ingrediente] = existencias.getValue(ingrediente) - cantidad
        }
        _inventario.value = existencias.toMap()
    }

    override fun sumar(ingrediente: String, cantidad: Int) {
        existencias[ingrediente] = existencias.getValue(ingrediente) + cantidad
        _inventario.value = existencias.toMap()
    }

    override fun unidadDe(ingrediente: String): String? = if (existencias.containsKey(ingrediente)) "g" else null

    override fun erroresDeCarga(): List<String> = emptyList()
}

/** [RepartidorRepository] falso para pruebas, con los [repartidores] que recibe y sin errores de carga. */
class RepartidorRepositoryFalso(
    private val repartidores: List<Repartidor>
) : RepartidorRepository {

    override fun obtenerTodos(): List<Repartidor> = repartidores

    override fun erroresDeCarga(): List<String> = emptyList()
}
