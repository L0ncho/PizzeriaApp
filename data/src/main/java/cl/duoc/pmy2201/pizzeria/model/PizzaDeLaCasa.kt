package cl.duoc.pmy2201.pizzeria.model

/**
 * Pizza especialidad de la casa, de categoría [Categoria.PIZZA]. Es [Promocionable]: recibe la promoción especial.
 *
 * @param nombre Nombre de la pizza.
 * @param precio Precio unitario, con IVA incluido.
 * @param ingredientes Receta: nombre del ingrediente → cantidad para una unidad.
 */
@Promocionable
class PizzaDeLaCasa(
    nombre: String,
    precio: Double,
    ingredientes: Map<String, Int>
) : Producto(
    nombre = nombre,
    precio = precio,
    ingredientes = ingredientes,
    categoria = Categoria.PIZZA
)
