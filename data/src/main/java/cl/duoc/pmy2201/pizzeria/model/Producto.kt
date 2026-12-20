package cl.duoc.pmy2201.pizzeria.model

import cl.duoc.pmy2201.pizzeria.util.FormatoMoneda

/**
 * Producto del menú con su receta.
 *
 * @property nombre Nombre del producto.
 * @property precio Precio unitario, con IVA incluido.
 * @property ingredientes Receta: nombre del ingrediente → cantidad para una unidad.
 * @property categoria Categoría a la que pertenece el producto.
 */
open class Producto(
    val nombre: String,
    val precio: Double,
    val ingredientes: Map<String, Int>,
    val categoria: Categoria
) {

    /**
     * Retorna una línea con nombre, precio, categoría e ingredientes con su cantidad, con la forma
     * `"nombre - $precio | Categoría: … | Ingredientes: … (cantidad), …"` y el sufijo `" | Promocionable"`
     * si [esPromocionable].
     */
    fun detallarProducto(): String {
        val detalleIngredientes: String = ingredientes.entries.joinToString(", ") { ingrediente: Map.Entry<String, Int> ->
            "${ingrediente.key} (${ingrediente.value})"
        }
        val detallePromocion: String = if (esPromocionable(this)) " | Promocionable" else ""
        return "$nombre - ${FormatoMoneda.formatear(precio)} | Categoría: ${categoria.descripcion} | Ingredientes: $detalleIngredientes$detallePromocion"
    }

    /**
     * Dos productos son iguales si tienen el mismo nombre (sin distinguir mayúsculas ni espacios
     * en los extremos) y la misma [categoria]; el precio y los ingredientes no se comparan.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is Producto &&
            nombreNormalizado() == other.nombreNormalizado() &&
            categoria == other.categoria
    }

    /** Usa los mismos datos normalizados que [equals]. */
    override fun hashCode(): Int {
        val hashNombre: Int = nombreNormalizado().hashCode()
        return 31 * hashNombre + categoria.hashCode()
    }

    private fun nombreNormalizado(): String = nombre.trim().lowercase()
}
