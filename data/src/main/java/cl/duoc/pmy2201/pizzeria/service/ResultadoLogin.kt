package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.model.Cuenta

/** Resultado de [AutenticacionService.iniciarSesion]. */
sealed class ResultadoLogin {

    /**
     * Falta completar uno o más campos.
     *
     * @property campos Campos vacíos.
     */
    data class DatosIncompletos(val campos: Set<CampoLogin>) : ResultadoLogin()

    /** El correo no existe o la contraseña es incorrecta; no se distingue para no revelar qué correos existen. */
    object Incorrecto : ResultadoLogin()

    /**
     * La cuenta está bloqueada por intentos fallidos, o quedó bloqueada con este intento.
     *
     * @property minutosRestantes Minutos que faltan para el desbloqueo, redondeados hacia arriba.
     */
    data class Bloqueada(val minutosRestantes: Int) : ResultadoLogin()

    /**
     * La sesión quedó iniciada.
     *
     * @property cuenta Cuenta con la sesión iniciada.
     */
    data class Exitoso(val cuenta: Cuenta) : ResultadoLogin()
}
