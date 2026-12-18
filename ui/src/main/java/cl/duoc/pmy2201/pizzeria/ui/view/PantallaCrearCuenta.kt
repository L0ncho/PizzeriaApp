package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CampoCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoCrearCuenta

/**
 * Pantalla para crear una cuenta de cliente: los seis campos, cada uno con su error, el botón "Crear cuenta"
 * y el acceso para volver al login. Solo muestra [estado] y avisa los eventos; cada campo avisa [onPerderFoco]
 * al salir de él.
 */
@Composable
fun PantallaCrearCuenta(
    estado: EstadoCrearCuenta,
    onCambiarNombre: (String) -> Unit,
    onCambiarTelefono: (String) -> Unit,
    onCambiarCorreo: (String) -> Unit,
    onCambiarDireccion: (String) -> Unit,
    onCambiarContrasena: (String) -> Unit,
    onCambiarConfirmacion: (String) -> Unit,
    onCrear: () -> Unit,
    onVolverAlLogin: () -> Unit,
    onPerderFoco: (CampoCuenta) -> Unit,
    modifier: Modifier = Modifier
) {
    ContenedorCuenta(modifier = modifier) {
        TituloCuenta(texto = R.string.crear_cuenta)
        CampoTextoCuenta(
            valor = estado.nombre,
            alCambiar = onCambiarNombre,
            etiqueta = R.string.campo_nombre,
            error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.NOMBRE_INVALIDO)),
            alPerderFoco = { onPerderFoco(CampoCuenta.NOMBRE) }
        )
        CampoTextoCuenta(
            valor = estado.telefono,
            alCambiar = onCambiarTelefono,
            etiqueta = R.string.campo_telefono,
            error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.TELEFONO_INVALIDO)),
            tipoTeclado = KeyboardType.Phone,
            alPerderFoco = { onPerderFoco(CampoCuenta.TELEFONO) }
        )
        CampoTextoCuenta(
            valor = estado.correo,
            alCambiar = onCambiarCorreo,
            etiqueta = R.string.campo_correo_cuenta,
            error = errorDeCampo(
                errores = estado.errores,
                delCampo = setOf(ErrorCuenta.CORREO_INVALIDO, ErrorCuenta.CORREO_CORPORATIVO, ErrorCuenta.CORREO_EN_USO)
            ),
            tipoTeclado = KeyboardType.Email,
            alPerderFoco = { onPerderFoco(CampoCuenta.CORREO) }
        )
        CampoTextoCuenta(
            valor = estado.direccion,
            alCambiar = onCambiarDireccion,
            etiqueta = R.string.campo_direccion,
            error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.DIRECCION_INVALIDA)),
            alPerderFoco = { onPerderFoco(CampoCuenta.DIRECCION) }
        )
        CampoContrasena(
            valor = estado.contrasena,
            alCambiar = onCambiarContrasena,
            etiqueta = R.string.campo_contrasena,
            error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.CONTRASENA_DEBIL)),
            alPerderFoco = { onPerderFoco(CampoCuenta.CONTRASENA) }
        )
        CampoContrasena(
            valor = estado.confirmacion,
            alCambiar = onCambiarConfirmacion,
            etiqueta = R.string.campo_confirmar_contrasena,
            error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.CONTRASENAS_DISTINTAS)),
            alPerderFoco = { onPerderFoco(CampoCuenta.CONFIRMACION) }
        )
        BotonPrincipal(texto = R.string.crear_cuenta, procesando = estado.procesando, onClick = onCrear)
        TextButton(onClick = onVolverAlLogin) {
            Text(text = stringResource(R.string.boton_ya_tengo_cuenta))
        }
    }
}

/** Vista previa de [PantallaCrearCuenta] con el formulario vacío. */
@Preview(showBackground = true)
@Composable
fun PantallaCrearCuentaPreview() {
    PizzeriaAppTheme {
        PantallaCrearCuenta(
            estado = EstadoCrearCuenta(),
            onCambiarNombre = { _: String -> },
            onCambiarTelefono = { _: String -> },
            onCambiarCorreo = { _: String -> },
            onCambiarDireccion = { _: String -> },
            onCambiarContrasena = { _: String -> },
            onCambiarConfirmacion = { _: String -> },
            onCrear = {},
            onVolverAlLogin = {},
            onPerderFoco = { _: CampoCuenta -> }
        )
    }
}
