package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cuenta
import kotlinx.coroutines.flow.StateFlow

/**
 * Guarda la sesión actual. Es la única fuente de verdad de quién está conectado: la expone como
 * [StateFlow] de solo lectura para que todos los que la consultan vean el mismo estado.
 */
interface SesionRepository {

    /** Cuenta con la sesión iniciada, o null si no hay sesión. */
    val sesion: StateFlow<Cuenta?>

    /** Inicia la sesión de [cuenta], reemplazando la que hubiera. */
    fun iniciar(cuenta: Cuenta)

    /** Cierra la sesión actual. */
    fun cerrar()
}
