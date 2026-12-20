package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cuenta
import kotlinx.coroutines.flow.StateFlow

/** Sesión actual: quién está conectado, expuesto como [StateFlow] de solo lectura. */
interface SesionRepository {

    /** Cuenta con la sesión iniciada, o null si no hay sesión. */
    val sesion: StateFlow<Cuenta?>

    /** Inicia la sesión de [cuenta], reemplazando la que hubiera. */
    fun iniciar(cuenta: Cuenta)

    /** Cierra la sesión actual. */
    fun cerrar()
}
