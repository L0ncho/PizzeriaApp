package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepository
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Producto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Calcula, verifica, descuenta y reabastece los ingredientes del inventario.
 * No guarda datos propios: lee el stock en [inventarioRepository] y lo cambia solo a través de él,
 * después de validar las cantidades.
 */
class InventarioService(
    private val inventarioRepository: InventarioRepository
) {

    /**
     * Multiplica cada cantidad de la receta [ingredientes] por [cantidadPizzas] usando [Math.multiplyExact].
     *
     * @throws ArithmeticException si algún producto supera el máximo de Int.
     */
    fun calcularIngredientesLote(ingredientes: Map<String, Int>, cantidadPizzas: Int): Map<String, Int> =
        ingredientes.mapValues { entrada: Map.Entry<String, Int> -> Math.multiplyExact(entrada.value, cantidadPizzas) }

    /**
     * Suma los ingredientes necesarios para todos los [items] del pedido usando [Math.addExact].
     *
     * @throws ArithmeticException si alguna cantidad calculada o acumulada supera el máximo de Int.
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
     * Verifica si el inventario alcanza para los [items]; no modifica el inventario.
     *
     * @throws ArithmeticException si las cantidades necesarias superan el máximo de Int (ver [calcularNecesarios]).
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

    /**
     * Indica si el inventario alcanza para preparar una unidad de [producto] (ver [verificar]);
     * no modifica el inventario.
     */
    fun puedePreparar(producto: Producto): Boolean =
        verificar(listOf(ItemPedido(producto = producto, cantidad = 1))) == ResultadoVerificacion.Disponible

    /**
     * Indica, para cada producto de [productos], si el inventario alcanza para preparar al menos una unidad
     * (ver [puedePreparar]); no modifica el inventario.
     */
    fun disponibilidad(productos: List<Producto>): Map<Producto, Boolean> =
        productos.associateWith { producto: Producto -> puedePreparar(producto) }

    /**
     * Combina [productos] con el inventario del repositorio y emite [disponibilidad] de nuevo
     * cada vez que cambia cualquiera de los dos.
     */
    fun disponibilidadEnVivo(productos: Flow<List<Producto>>): Flow<Map<Producto, Boolean>> =
        combine(productos, inventarioRepository.inventario) {
                productosActuales: List<Producto>, _: Map<String, Int> ->
            disponibilidad(productosActuales)
        }

    /**
     * Descuenta del inventario las cantidades [necesarios] en una sola operación de todo o nada:
     * primero valida todos los ingredientes y solo si todos son válidos calcula el stock final de cada uno
     * y lo guarda con una sola llamada al repositorio. Si alguna validación falla, no se modifica ningún ingrediente.
     *
     * @throws IllegalArgumentException si alguna cantidad es menor o igual a 0, si un ingrediente
     * no existe en el inventario o si su stock disponible es menor que la cantidad a descontar.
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
     * Calcula con [calcularNecesarios] las cantidades acumuladas de todos los [items] del pedido,
     * las descuenta del inventario con una sola llamada a [descontar] y retorna lo descontado.
     *
     * @throws IllegalArgumentException si el inventario no alcanza; en ese caso no se modifica ningún ingrediente.
     * @throws ArithmeticException si las cantidades acumuladas superan el máximo de Int; no se modifica ningún ingrediente.
     */
    fun prepararLote(items: List<ItemPedido>): Map<String, Int> {
        val necesarios: Map<String, Int> = calcularNecesarios(items)
        descontar(necesarios)
        return necesarios
    }

    /**
     * Inversa de [prepararLote]: calcula con [calcularNecesarios] las cantidades acumuladas de todos los [items],
     * las suma al inventario con [Math.addExact] y las guarda con una sola llamada al repositorio.
     * Retorna lo devuelto. Es de todo o nada: primero valida todos los ingredientes y calcula todo el stock final;
     * si algo falla, no se modifica ningún ingrediente.
     *
     * @throws IllegalArgumentException si algún ingrediente no existe en el inventario.
     * @throws ArithmeticException si alguna cantidad o algún stock final supera el máximo de Int.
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
     * Suma [cantidad] al stock de [ingrediente]: calcula el nuevo stock con [Math.addExact]
     * y lo guarda en el repositorio.
     *
     * @throws IllegalArgumentException si [cantidad] es menor o igual a 0 o si [ingrediente] no existe en el inventario.
     * @throws ArithmeticException si el nuevo stock supera el máximo de Int; en ese caso el stock no cambia.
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
