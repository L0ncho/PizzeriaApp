package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Reglas del inventario: calcula, verifica, descuenta, devuelve y reabastece ingredientes. Lee y cambia el stock
 * solo a través de [inventarioRepository], después de validar. Las operaciones que cambian varios ingredientes
 * son de todo o nada: si una validación falla, no cambia ninguno.
 */
class InventarioService(
    private val inventarioRepository: InventarioRepository
) {

    /**
     * Retorna la receta [ingredientes] con cada cantidad multiplicada por [cantidadPizzas].
     *
     * @throws ArithmeticException si alguna cantidad supera el máximo de `Int`.
     */
    fun calcularIngredientesLote(ingredientes: Map<String, Int>, cantidadPizzas: Int): Map<String, Int> =
        ingredientes.mapValues { entrada: Map.Entry<String, Int> -> Math.multiplyExact(entrada.value, cantidadPizzas) }

    /**
     * Retorna los ingredientes necesarios para todos los [items], sumados por ingrediente. El tamaño de la pizza
     * no cambia la receta.
     *
     * @throws ArithmeticException si alguna cantidad supera el máximo de `Int`.
     */
    fun calcularNecesarios(items: List<ItemPedido>): Map<String, Int> {
        val necesarios: MutableMap<String, Int> = mutableMapOf()

        items.forEach { item: ItemPedido ->
            calcularIngredientesLote(item.producto.ingredientes, item.cantidad).forEach { (ingrediente: String, cantidad: Int) ->
                necesarios[ingrediente] = Math.addExact(necesarios[ingrediente] ?: 0, cantidad)
            }
        }

        return necesarios.toMap()
    }

    /**
     * Verifica si el inventario alcanza para los [items], sin modificarlo.
     *
     * @throws ArithmeticException si las cantidades necesarias superan el máximo de `Int`.
     */
    fun verificar(items: List<ItemPedido>): ResultadoVerificacion {
        val inventario: Map<String, Int> = inventarioRepository.inventario.value
        val faltantes: MutableMap<String, Int> = mutableMapOf()

        calcularNecesarios(items).forEach { (ingrediente: String, cantidadNecesaria: Int) ->
            val disponible: Int? = inventario[ingrediente]
            when {
                disponible == null -> faltantes[ingrediente] = cantidadNecesaria
                disponible < cantidadNecesaria -> faltantes[ingrediente] = cantidadNecesaria - disponible
            }
        }

        return if (faltantes.isEmpty()) {
            ResultadoVerificacion.Disponible
        } else {
            ResultadoVerificacion.Insuficiente(faltantes = faltantes.toMap())
        }
    }

    /** Indica si el inventario alcanza para preparar al menos una unidad de [producto], es decir, si está disponible. */
    fun puedePreparar(producto: Producto): Boolean =
        verificar(listOf(ItemPedido(producto = producto, cantidad = 1))) == ResultadoVerificacion.Disponible

    /** Retorna, para cada producto de [productos], si está disponible (ver [puedePreparar]). */
    fun disponibilidad(productos: List<Producto>): Map<Producto, Boolean> =
        productos.associateWith { producto: Producto -> puedePreparar(producto) }

    /** Emite [disponibilidad] de nuevo cada vez que cambian [productos] o el inventario. */
    fun disponibilidadEnVivo(productos: Flow<List<Producto>>): Flow<Map<Producto, Boolean>> =
        combine(productos, inventarioRepository.inventario) {
                productosActuales: List<Producto>, _: Map<String, Int> ->
            disponibilidad(productosActuales)
        }

    /**
     * Descuenta las cantidades [necesarios] del inventario, de todo o nada.
     *
     * @throws IllegalArgumentException si alguna cantidad es menor o igual a 0, si un ingrediente
     * no existe en el inventario o si su stock es menor que la cantidad a descontar.
     */
    fun descontar(necesarios: Map<String, Int>) {
        val inventario: Map<String, Int> = inventarioRepository.inventario.value

        necesarios.forEach { (ingrediente: String, cantidad: Int) ->
            require(cantidad > 0) {
                "La cantidad a descontar de '$ingrediente' debe ser mayor que 0 (se recibió $cantidad)."
            }
            val disponible: Int? = inventario[ingrediente]
            require(disponible != null) { "El ingrediente '$ingrediente' no existe en el inventario." }
            require(disponible >= cantidad) {
                "Stock insuficiente de '$ingrediente': disponible $disponible, se necesitan $cantidad."
            }
        }

        val stockFinal: Map<String, Int> = necesarios.mapValues { entrada: Map.Entry<String, Int> ->
            inventario.getValue(entrada.key) - entrada.value
        }
        inventarioRepository.actualizar(stockFinal)
    }

    /**
     * Descuenta los ingredientes de todos los [items] de una vez y retorna lo descontado.
     *
     * @throws IllegalArgumentException si el inventario no alcanza; no cambia nada.
     * @throws ArithmeticException si las cantidades superan el máximo de `Int`; no cambia nada.
     */
    fun prepararLote(items: List<ItemPedido>): Map<String, Int> {
        val necesarios: Map<String, Int> = calcularNecesarios(items)
        descontar(necesarios)
        return necesarios
    }

    /**
     * Inversa de [prepararLote]: devuelve al inventario los ingredientes de todos los [items], de todo o nada,
     * y retorna lo devuelto. Se usa al cancelar un pedido Recepcionado.
     *
     * @throws IllegalArgumentException si algún ingrediente no existe en el inventario.
     * @throws ArithmeticException si alguna cantidad o algún stock final supera el máximo de `Int`.
     */
    fun devolver(items: List<ItemPedido>): Map<String, Int> {
        val devueltos: Map<String, Int> = calcularNecesarios(items)
        val inventario: Map<String, Int> = inventarioRepository.inventario.value

        devueltos.keys.forEach { ingrediente: String ->
            require(inventario.containsKey(ingrediente)) { "El ingrediente '$ingrediente' no existe en el inventario." }
        }

        val stockFinal: Map<String, Int> = devueltos.mapValues { entrada: Map.Entry<String, Int> ->
            Math.addExact(inventario.getValue(entrada.key), entrada.value)
        }
        inventarioRepository.actualizar(stockFinal)
        return devueltos
    }

    /**
     * Suma [cantidad] al stock de [ingrediente].
     *
     * @throws IllegalArgumentException si [cantidad] es menor o igual a 0 o si [ingrediente] no existe en el inventario.
     * @throws ArithmeticException si el nuevo stock supera el máximo de `Int`; el stock no cambia.
     */
    fun reabastecer(ingrediente: String, cantidad: Int) {
        val disponible: Int? = inventarioRepository.inventario.value[ingrediente]

        when {
            cantidad <= 0 ->
                throw IllegalArgumentException("La cantidad a reabastecer debe ser mayor que 0 (se recibió $cantidad).")
            disponible == null ->
                throw IllegalArgumentException("El ingrediente '$ingrediente' no existe en el inventario.")
            else -> {
                val nuevoStock: Int = Math.addExact(disponible, cantidad)
                inventarioRepository.actualizar(mapOf(ingrediente to nuevoStock))
            }
        }
    }
}
