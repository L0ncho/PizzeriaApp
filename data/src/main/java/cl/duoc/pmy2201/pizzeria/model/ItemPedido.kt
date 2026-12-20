package cl.duoc.pmy2201.pizzeria.model

/**
 * Línea de un pedido: un producto, su cantidad y su tamaño.
 *
 * @property producto Producto solicitado.
 * @property cantidad Unidades solicitadas.
 * @property tamano Tamaño de las pizzas de esta línea.
 */
data class ItemPedido(
    val producto: Producto,
    val cantidad: Int,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA
) {

    /** Retorna (precio + recargo del [tamano]) × [cantidad], sin descuentos: los aplica [calcularTotales]. */
    fun subtotal(): Double = (producto.precio + tamano.recargo) * cantidad
}
