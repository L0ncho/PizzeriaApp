package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza

/**
 * Datos de un pedido tal como se ingresan en el formulario, todavía sin validar.
 *
 * @property nombre Nombre del cliente.
 * @property telefono Teléfono del cliente.
 * @property correo Correo del cliente; vacío o en blanco si no tiene.
 * @property direccion Dirección de entrega.
 * @property cantidades Cantidad elegida de cada pizza; las que tienen cantidad 0 se ignoran.
 * @property notas Notas del pedido; vacías o en blanco si no hay.
 * @property tamano Tamaño de todas las pizzas del pedido; por defecto, [TamanoPizza.MEDIANA].
 */
data class SolicitudPedido(
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val cantidades: Map<Producto, Int>,
    val notas: String,
    val tamano: TamanoPizza = TamanoPizza.MEDIANA
)
