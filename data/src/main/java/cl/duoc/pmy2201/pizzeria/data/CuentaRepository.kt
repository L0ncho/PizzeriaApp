package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Rol

/**
 * Guarda las cuentas de acceso, identificadas por su correo. Solo guarda: no valida ni normaliza.
 * Su implementación está en `:app` porque usa `SharedPreferences`.
 */
interface CuentaRepository {

    /** Retorna la cuenta con exactamente [correo], o null si no existe. */
    fun buscar(correo: String): Cuenta?

    /** Guarda [cuenta]; si ya hay una con el mismo correo, la reemplaza. */
    fun guardar(cuenta: Cuenta)

    /** Indica si hay al menos una cuenta con [rol]. */
    fun existeCuentaCon(rol: Rol): Boolean
}
