package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Producto
import cl.duoc.pmy2201.pizzeria.model.TamanoPizza

/**
 * Datos del formulario de Nuevo pedido, tal como se ingresan, sin validar.
 *
 * @property nombre Nombre del cliente.
 * @property telefono Teléfono del cliente, sin normalizar.
 * @property correo Correo del cliente; vacío o en blanco si no tiene.
 * @property direccion Dirección de entrega.
 * @property cantidades Cantidad elegida de cada pizza; las de cantidad 0 o menor se ignoran.
 * @property notas Notas del pedido; vacías o en blanco si no hay.
 * @property tamano Tamaño de todas las pizzas del pedido.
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
