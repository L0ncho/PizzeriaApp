package cl.duoc.pmy2201.pizzeria.model

/**
 * Línea de un pedido: un producto, su cantidad y su tamaño.
 *
 * @property producto Producto solicitado.
 * @property cantidad Cantidad solicitada.
 * @property tamano Tamaño de las pizzas de esta línea; por defecto, [TamanoPizza.MEDIANA].
 */
data class ItemPedido(
    val producto: Producto,
    val cantidad: Int,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA
) {

    /**
     * Retorna el precio del [producto] más el recargo del [tamano], por la [cantidad], sin descuentos
     * (los aplica [calcularTotales]).
     */
    fun subtotal(): Double = (producto.precio + tamano.recargo) * cantidad
}
