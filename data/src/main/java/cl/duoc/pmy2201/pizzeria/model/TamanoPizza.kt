package cl.duoc.pmy2201.pizzeria.model

/**
 * Tamaño de una pizza del pedido.
 *
 * @property recargo Monto, con IVA incluido, que se suma al precio de cada unidad de este tamaño.
 */
enum class TamanoPizza(val recargo: Double) {
    MEDIANA(0.0),
    FAMILIAR(4000.0)
}
