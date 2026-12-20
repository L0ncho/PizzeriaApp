package cl.duoc.pmy2201.pizzeria.model

/**
 * Categoría de un [Producto].
 *
 * @property descripcion Nombre de la categoría para mostrar.
 */
enum class Categoria(val descripcion: String) {
    PIZZA("Pizza"),
    BEBIDA("Bebida"),
    INGREDIENTE("Ingrediente")
}
