package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.service.CampoLogin

/** Formulario que muestra la pantalla de login. */
enum class ModoLogin {
    /** Crear la contraseña del administrador; aún no existe ninguna cuenta del personal. */
    CONFIGURACION_INICIAL,

    /** Ingresar con correo y contraseña. */
    INGRESO
}

/** Aviso general del formulario de login, que no pertenece a un campo. */
sealed class AvisoLogin {

    /** Correo o contraseña incorrectos. */
    object Incorrecto : AvisoLogin()

    /**
     * La cuenta está bloqueada por demasiados intentos fallidos.
     *
     * @property minutosRestantes Minutos que faltan para el desbloqueo, redondeados hacia arriba.
     */
    data class Bloqueada(val minutosRestantes: Int) : AvisoLogin()

    /** La cuenta del administrador quedó creada; falta ingresar con ella. */
    object AdministradorCreado : AvisoLogin()

    /** El administrador ya estaba configurado; no se creó nada. */
    object YaConfigurado : AvisoLogin()

    /** La contraseña se acaba de restablecer; falta ingresar con la nueva. */
    object ContrasenaRestablecida : AvisoLogin()
}

/**
 * Estado del formulario de login, tal como lo muestra la vista. Lo crea y reemplaza [LoginViewModel].
 *
 * @property modo Formulario visible.
 * @property correo Correo escrito en el formulario.
 * @property contrasena Contraseña escrita en el formulario.
 * @property confirmacion Confirmación de la contraseña, usada solo en [ModoLogin.CONFIGURACION_INICIAL].
 * @property camposVacios Campos que faltaban completar en el último ingreso y no se han editado.
 * @property errores Errores visibles de la configuración inicial: los de campos tocados y los del último envío
 * que aún no se corrigen; vacío en el ingreso.
 * @property aviso Aviso general que debe mostrarse, o null si no hay ninguno.
 * @property procesando Indica si hay un ingreso o una configuración en curso.
 */
data class EstadoLogin(
    val modo: ModoLogin = ModoLogin.INGRESO,
    val correo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val camposVacios: Set<CampoLogin> = emptySet(),
    val errores: Set<ErrorCuenta> = emptySet(),
    val aviso: AvisoLogin? = null,
    val procesando: Boolean = false
)
