package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta

/** Paso visible del formulario de recuperación de contraseña. */
enum class PasoRecuperacion {
    /** Escribir el correo para pedir un código. */
    SOLICITAR,

    /** Escribir el código y la nueva contraseña. */
    RESTABLECER
}

/**
 * Estado del formulario de recuperación de contraseña, tal como lo muestra la vista.
 * Lo crea y reemplaza [RecuperacionViewModel].
 *
 * @property paso Paso visible.
 * @property correo Correo de la cuenta escrito en el formulario.
 * @property codigo Código de recuperación escrito en el formulario.
 * @property nueva Nueva contraseña escrita en el formulario.
 * @property confirmacion Confirmación de la nueva contraseña.
 * @property errores Errores visibles: en [PasoRecuperacion.RESTABLECER] los de campos tocados, y en ambos pasos
 * los del último envío que aún no se corrigen.
 * @property codigoEnviado Indica si se pidió un código; el aviso es el mismo exista o no la cuenta.
 * @property procesando Indica si hay una solicitud o un restablecimiento en curso.
 */
data class EstadoRecuperacion(
    val paso: PasoRecuperacion = PasoRecuperacion.SOLICITAR,
    val correo: String = "",
    val codigo: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val errores: Set<ErrorCuenta> = emptySet(),
    val codigoEnviado: Boolean = false,
    val procesando: Boolean = false
)

/**
 * Código de recuperación que debe entregarse al usuario con una notificación.
 *
 * @property correo Correo de la cuenta a la que pertenece el código.
 * @property codigo Código de recuperación de 6 dígitos.
 */
data class CodigoParaNotificar(
    val correo: String,
    val codigo: String
)
