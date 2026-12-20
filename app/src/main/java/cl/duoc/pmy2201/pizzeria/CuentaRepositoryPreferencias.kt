package cl.duoc.pmy2201.pizzeria

import android.content.SharedPreferences
import cl.duoc.pmy2201.pizzeria.data.CuentaRepository
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import org.json.JSONException
import org.json.JSONObject

/**
 * [CuentaRepository] sobre `SharedPreferences`; vive en `:app` porque `:data` no puede usar Android. Guarda cada
 * cuenta como JSON bajo la clave [PREFIJO_CLAVE] + correo, con la sal y el hash de la contraseña, nunca la contraseña.
 * Los campos nulos no se escriben. Una cuenta con JSON dañado se trata como inexistente.
 */
class CuentaRepositoryPreferencias(private val preferencias: SharedPreferences) : CuentaRepository {

    override fun buscar(correo: String): Cuenta? =
        preferencias.getString(PREFIJO_CLAVE + correo, null)?.let { texto: String -> leerCuenta(texto) }

    override fun guardar(cuenta: Cuenta) {
        val json: JSONObject = JSONObject()
            .put(CAMPO_CORREO, cuenta.correo)
            .put(CAMPO_ROL, cuenta.rol.name)
            .put(CAMPO_SAL, cuenta.sal)
            .put(CAMPO_HASH, cuenta.hash)
            .put(CAMPO_INTENTOS_FALLIDOS, cuenta.intentosFallidos)
            .putOpt(CAMPO_BLOQUEADA_HASTA, cuenta.bloqueadaHasta)
            .putOpt(CAMPO_HASH_CODIGO, cuenta.hashCodigo)
            .putOpt(CAMPO_CODIGO_VENCE_EN, cuenta.codigoVenceEn)
            .put(CAMPO_INTENTOS_CODIGO, cuenta.intentosCodigo)
        preferencias.edit().putString(PREFIJO_CLAVE + cuenta.correo, json.toString()).apply()
    }

    override fun existeCuentaCon(rol: Rol): Boolean =
        preferencias.all.any { (clave: String, valor: Any?) ->
            clave.startsWith(PREFIJO_CLAVE) && valor is String && leerCuenta(valor)?.rol == rol
        }

    /** Convierte [texto] en una [Cuenta], o retorna null si el JSON está dañado, le falta un campo o el rol no existe. */
    private fun leerCuenta(texto: String): Cuenta? =
        try {
            val json: JSONObject = JSONObject(texto)
            Cuenta(
                correo = json.getString(CAMPO_CORREO),
                rol = Rol.valueOf(json.getString(CAMPO_ROL)),
                sal = json.getString(CAMPO_SAL),
                hash = json.getString(CAMPO_HASH),
                intentosFallidos = json.getInt(CAMPO_INTENTOS_FALLIDOS),
                bloqueadaHasta = if (json.has(CAMPO_BLOQUEADA_HASTA)) json.getLong(CAMPO_BLOQUEADA_HASTA) else null,
                hashCodigo = if (json.has(CAMPO_HASH_CODIGO)) json.getString(CAMPO_HASH_CODIGO) else null,
                codigoVenceEn = if (json.has(CAMPO_CODIGO_VENCE_EN)) json.getLong(CAMPO_CODIGO_VENCE_EN) else null,
                intentosCodigo = json.getInt(CAMPO_INTENTOS_CODIGO)
            )
        } catch (excepcion: JSONException) {
            null
        } catch (excepcion: IllegalArgumentException) {
            null
        }

    companion object {

        /** Prefijo de las claves de las cuentas en las preferencias; le sigue el correo. */
        const val PREFIJO_CLAVE: String = "cuenta:"

        private const val CAMPO_CORREO: String = "correo"
        private const val CAMPO_ROL: String = "rol"
        private const val CAMPO_SAL: String = "sal"
        private const val CAMPO_HASH: String = "hash"
        private const val CAMPO_INTENTOS_FALLIDOS: String = "intentosFallidos"
        private const val CAMPO_BLOQUEADA_HASTA: String = "bloqueadaHasta"
        private const val CAMPO_HASH_CODIGO: String = "hashCodigo"
        private const val CAMPO_CODIGO_VENCE_EN: String = "codigoVenceEn"
        private const val CAMPO_INTENTOS_CODIGO: String = "intentosCodigo"
    }
}
