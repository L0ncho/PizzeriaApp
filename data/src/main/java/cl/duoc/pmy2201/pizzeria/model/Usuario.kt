package cl.duoc.pmy2201.pizzeria.model

import cl.duoc.pmy2201.pizzeria.util.formatearTelefono

/**
 * Persona registrada en el sistema, base de [Cliente] y [Repartidor].
 *
 * @property nombre Nombre de la persona.
 * @property telefono Teléfono de contacto.
 */
open class Usuario(
    val nombre: String,
    val telefono: String
) {

    /** Retorna el [telefono] con el formato de [formatearTelefono], o tal cual si no está normalizado. */
    protected fun telefonoFormateado(): String = formatearTelefono(telefono)

    /** Retorna el teléfono con el formato para mostrar (ver [telefonoFormateado]). */
    fun telefonoParaMostrar(): String = telefonoFormateado()

    /**
     * Retorna una línea con la forma `"nombre - Teléfono: teléfono formateado"`. Las subclases agregan
     * sus propios datos.
     */
    open fun describir(): String = "$nombre - Teléfono: ${telefonoFormateado()}"
}
