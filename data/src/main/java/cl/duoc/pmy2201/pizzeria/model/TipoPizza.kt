package cl.duoc.pmy2201.pizzeria.model

/** Tipo de pizza de la carta, según la clase del [Producto] (ver [tipoDePizza]). */
enum class TipoPizza {
    CLASICA,
    ESPECIAL,
    DE_LA_CASA
}

/** Retorna el tipo de [producto] según su clase, o null si no es una pizza de la carta. */
fun tipoDePizza(producto: Producto): TipoPizza? = when (producto) {
    is PizzaClasica -> TipoPizza.CLASICA
    is PizzaEspecial -> TipoPizza.ESPECIAL
    is PizzaDeLaCasa -> TipoPizza.DE_LA_CASA
    else -> null
}

/**
 * Retorna los [productos] de tipo [tipo], en su orden; con [tipo] null retorna todos.
 */
fun filtrarPorTipo(productos: List<Producto>, tipo: TipoPizza?): List<Producto> =
    if (tipo == null) {
        productos
    } else {
        productos.filter { producto: Producto -> tipoDePizza(producto) == tipo }
    }
