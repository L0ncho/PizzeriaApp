package cl.duoc.pmy2201.pizzeria.service

/**
 * Datos del formulario de cliente, tal como se ingresan, sin validar.
 *
 * @property nombre Nombre del cliente.
 * @property telefono Teléfono, sin normalizar.
 * @property correo Correo; vacío o en blanco si no tiene.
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
