package cl.duoc.pmy2201.pizzeria.service

/**
 * Datos de un cliente tal como se ingresan en el formulario, todavía sin validar.
 *
 * @property nombre Nombre del cliente.
 * @property telefono Teléfono del cliente.
 * @property correo Correo del cliente; vacío o en blanco si no tiene.
 * @property direccion Dirección del cliente.
 * @property preferencias Preferencias de compra; vacías si no hay.
 */
data class DatosCliente(
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val preferencias: String
)
