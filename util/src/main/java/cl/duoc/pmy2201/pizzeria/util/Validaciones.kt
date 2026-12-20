package cl.duoc.pmy2201.pizzeria.util

/** Cantidad permitida de cada pizza y del total de pizzas de un pedido. */
val RANGO_CANTIDAD_PIZZAS: IntRange = 1..100

private const val PREFIJO_CHILE: String = "+56"
private val FORMATO_TELEFONO: Regex = Regex("""^(?:\+?56)?(\d{9})$""")
private val FORMATO_CORREO: Regex = Regex("""^[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$""")
private val FORMATO_TELEFONO_NORMALIZADO: Regex = Regex("""^\+56(\d)(\d{4})(\d{4})$""")
private val FORMATO_TELEFONO_INTERNACIONAL: Regex = Regex("""^\+(?!56)(\d{2})(\d{10})$""")
private val FORMATO_INTERNACIONAL_NORMALIZADO: Regex = Regex("""^\+(?!56)(\d{2})(\d{3})(\d{3})(\d{4})$""")
private val FORMATO_NOMBRE: Regex = Regex("""^[A-Za-zÁÉÍÓÚáéíóúÜüÑñ ]+$""")
private const val MINIMO_LETRAS_NOMBRE: Int = 2
private const val MINIMO_CARACTERES_DIRECCION: Int = 5
private const val MINIMO_CARACTERES_CONTRASENA: Int = 8
private val VOCALES_SIN_TILDE: Map<Char, Char> =
    mapOf('á' to 'a', 'é' to 'e', 'í' to 'i', 'ó' to 'o', 'ú' to 'u', 'ü' to 'u')

/** Dominio de los correos corporativos de la pizzería, que no se aceptan al registrar un cliente. */
const val DOMINIO_CORPORATIVO: String = "lanonna.cl"

/**
 * Normaliza un teléfono, ignorando los espacios, para validarlo y comparar clientes:
 * - chileno de 9 dígitos, con o sin prefijo +56 o 56 → `+56XXXXXXXXX`;
 * - internacional, con + y código de país de 2 dígitos distinto de 56 y 10 dígitos → `+XXXXXXXXXXXX`.
 * Retorna null si [texto] no tiene ninguno de esos formatos.
 */
fun normalizarTelefono(texto: String): String? {
    val sinEspacios: String = texto.replace(" ", "")
    val coincidenciaChile: MatchResult? = FORMATO_TELEFONO.matchEntire(sinEspacios)
    if (coincidenciaChile != null) return "$PREFIJO_CHILE${coincidenciaChile.groupValues[1]}"

    val coincidenciaInternacional: MatchResult? = FORMATO_TELEFONO_INTERNACIONAL.matchEntire(sinEspacios)
    return coincidenciaInternacional?.let { resultado: MatchResult ->
        val (codigoPais: String, numero: String) = resultado.destructured
        "+$codigoPais$numero"
    }
}

/**
 * Retorna [texto] en minúsculas, sin espacios y con las vocales sin tilde ni diéresis, para buscar sin distinguir
 * mayúsculas, espacios ni tildes ("Maria" encuentra "María"). La ñ se conserva porque es otra letra.
 */
fun normalizarBusqueda(texto: String): String =
    texto.lowercase()
        .replace(" ", "")
        .map { caracter: Char -> VOCALES_SIN_TILDE[caracter] ?: caracter }
        .joinToString(separator = "")

/**
 * Da formato para mostrar a un teléfono normalizado (ver [normalizarTelefono]): el chileno como
 * `+56 (X) XXXX-XXXX` y el internacional como `+XX (XXX) XXX-XXXX`. Si [telefono] no tiene ninguno
 * de esos formatos, lo retorna sin cambios.
 */
fun formatearTelefono(telefono: String): String {
    val coincidenciaChile: MatchResult? = FORMATO_TELEFONO_NORMALIZADO.matchEntire(telefono)
    if (coincidenciaChile != null) {
        val (bloque1: String, bloque2: String, bloque3: String) = coincidenciaChile.destructured
        return "$PREFIJO_CHILE ($bloque1) $bloque2-$bloque3"
    }

    val coincidenciaInternacional: MatchResult? = FORMATO_INTERNACIONAL_NORMALIZADO.matchEntire(telefono)
    return if (coincidenciaInternacional != null) {
        val (codigoPais: String, bloque1: String, bloque2: String, bloque3: String) = coincidenciaInternacional.destructured
        "+$codigoPais ($bloque1) $bloque2-$bloque3"
    } else {
        telefono
    }
}

/** Indica si [texto] tiene el formato `usuario@dominio.ext`, sin considerar mayúsculas ni espacios en los extremos. */
fun esCorreoValido(texto: String): Boolean = FORMATO_CORREO.matches(texto.trim().lowercase())

/** Indica si [cantidad] está dentro de [RANGO_CANTIDAD_PIZZAS]. */
fun esCantidadValida(cantidad: Int): Boolean = cantidad in RANGO_CANTIDAD_PIZZAS

/**
 * Indica si [texto], sin espacios en los extremos, tiene solo letras (incluidas las tildes, la ü y la ñ)
 * y espacios, con al menos 2 letras. Por ejemplo, `"José Ñúñez"` es válido y `"Ana2"` no.
 */
fun esNombreValido(texto: String): Boolean {
    val recortado: String = texto.trim()
    val cantidadLetras: Int = recortado.count { caracter: Char -> caracter != ' ' }
    return FORMATO_NOMBRE.matches(recortado) && cantidadLetras >= MINIMO_LETRAS_NOMBRE
}

/**
 * Indica si [texto], sin espacios en los extremos, tiene al menos 5 caracteres y al menos una letra,
 * para descartar direcciones demasiado cortas o formadas solo por números.
 */
fun esDireccionValida(texto: String): Boolean {
    val recortado: String = texto.trim()
    return recortado.length >= MINIMO_CARACTERES_DIRECCION && recortado.any { caracter: Char -> caracter.isLetter() }
}

/** Indica si [texto] tiene al menos 8 caracteres, con al menos una letra y al menos un número. */
fun esContrasenaValida(texto: String): Boolean =
    texto.length >= MINIMO_CARACTERES_CONTRASENA &&
        texto.any { caracter: Char -> caracter.isLetter() } &&
        texto.any { caracter: Char -> caracter.isDigit() }

/** Indica si [correo] termina en `@` y [DOMINIO_CORPORATIVO], sin considerar mayúsculas ni espacios en los extremos. */
fun esCorreoCorporativo(correo: String): Boolean = correo.trim().lowercase().endsWith("@$DOMINIO_CORPORATIVO")
