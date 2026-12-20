package cl.duoc.pmy2201.pizzeria.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hash con sal (PBKDF2) de contraseñas y códigos de recuperación, para no guardarlos en texto plano.
 * Usa PBKDF2WithHmacSHA1 y hexadecimal porque PBKDF2WithHmacSHA256 y `java.util.Base64` existen recién
 * desde API 26, y el minSdk es 23.
 */
object HashContrasena {

    private const val ALGORITMO: String = "PBKDF2WithHmacSHA1"
    private const val ITERACIONES: Int = 120_000
    private const val LARGO_HASH_BITS: Int = 256
    private const val BYTES_SAL: Int = 16

    /** Genera una sal aleatoria de 16 bytes con [SecureRandom], en hexadecimal. */
    fun generarSal(): String {
        val bytes: ByteArray = ByteArray(BYTES_SAL)
        SecureRandom().nextBytes(bytes)
        return bytes.aHexadecimal()
    }

    /** Retorna el hash de [contrasena] con [sal] (120.000 iteraciones, 256 bits), en hexadecimal. */
    fun calcularHash(contrasena: String, sal: String): String {
        val especificacion: PBEKeySpec = PBEKeySpec(
            contrasena.toCharArray(),
            sal.toByteArray(Charsets.UTF_8),
            ITERACIONES,
            LARGO_HASH_BITS
        )
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(especificacion).encoded.aHexadecimal()
        } finally {
            especificacion.clearPassword()
        }
    }

    /** Indica si [contrasena] con [sal] produce [hashGuardado]; compara en tiempo constante. */
    fun verificar(contrasena: String, sal: String, hashGuardado: String): Boolean = MessageDigest.isEqual(
        calcularHash(contrasena = contrasena, sal = sal).toByteArray(Charsets.UTF_8),
        hashGuardado.toByteArray(Charsets.UTF_8)
    )

    private fun ByteArray.aHexadecimal(): String = joinToString("") { byte: Byte -> "%02x".format(byte) }
}
