package cl.duoc.pmy2201.pizzeria.model

import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono

/**
 * Cliente que hace pedidos. Se identifica por su nombre y su correo o, si no tiene correo, por su nombre
 * y su teléfono (ver [equals]).
 *
 * @param nombre Nombre del cliente.
 * @param telefono Teléfono de contacto.
 * @property correo Correo electrónico, o null si no tiene.
 * @property direccion Dirección del cliente; pedir a otra dirección no la cambia, porque cada pedido guarda la suya.
 * @property preferencias Preferencias de compra; vacías si no se informaron.
 */
class Cliente(
    nombre: String,
    telefono: String,
    val correo: String?,
    val direccion: String,
    val preferencias: String = ""
) : Usuario(nombre, telefono) {

    /**
     * Retorna la descripción de [Usuario.describir] seguida del [correo] (o "Sin correo") y la [direccion].
     */
    override fun describir(): String =
        "${super.describir()} - Correo: ${correo ?: "Sin correo"} - Dirección: $direccion"

    /**
     * Dos clientes son iguales si tienen el mismo nombre (sin distinguir mayúsculas ni espacios en los extremos) y:
     * - si tienen [correo], el mismo correo sin distinguir mayúsculas; el teléfono no se compara;
     * - si no tienen correo, el mismo teléfono normalizado (o sin espacios, si no se puede normalizar).
     * Un cliente con correo y otro sin correo nunca son iguales. La dirección y las preferencias no se comparan.
     */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is Cliente && claveIdentidad() == other.claveIdentidad()
    }

    /** Usa la misma clave de identidad que [equals]. */
    override fun hashCode(): Int = claveIdentidad().hashCode()

    /** Retorna el nombre, para escribir `val (nombre, correo, telefono) = cliente`. */
    operator fun component1(): String = nombre

    /** Retorna el [correo] (ver [component1]). */
    operator fun component2(): String? = correo

    /** Retorna el teléfono (ver [component1]). */
    operator fun component3(): String = telefono

    private fun nombreNormalizado(): String = nombre.trim().lowercase()

    private fun correoNormalizado(): String? = correo?.lowercase()

    private fun telefonoNormalizado(): String = normalizarTelefono(telefono) ?: telefono.replace(" ", "")

    /**
     * Retorna el nombre normalizado junto a `"correo:…"` o, si no hay correo, `"telefono:…"`.
     * Los prefijos evitan que un correo y un teléfono con el mismo texto se consideren iguales.
     */
    private fun claveIdentidad(): Pair<String, String> {
        val correoActual: String? = correoNormalizado()
        val contacto: String = if (correoActual != null) "correo:$correoActual" else "telefono:${telefonoNormalizado()}"
        return Pair(nombreNormalizado(), contacto)
    }
}
