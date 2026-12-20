package cl.duoc.pmy2201.pizzeria.ui.viewmodel

import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta

/**
 * Estado del formulario de creación de cuenta de cliente, tal como lo muestra la vista.
 * Lo crea y reemplaza [CrearCuentaViewModel].
 *
 * @property nombre Nombre escrito en el formulario.
 * @property telefono Teléfono escrito en el formulario.
 * @property correo Correo escrito en el formulario.
 * @property direccion Dirección escrita en el formulario.
 * @property contrasena Contraseña escrita en el formulario.
 * @property confirmacion Confirmación de la contraseña.
 * @property errores Errores visibles: los de campos tocados y los del último envío que aún no se corrigen.
 * @property procesando Indica si hay una creación en curso.
 */
data class EstadoCrearCuenta(
    val nombre: String = "",
    val telefono: String = "",
    val correo: String = "",
    val direccion: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val errores: Set<ErrorCuenta> = emptySet(),
    val procesando: Boolean = false
)
