package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CampoCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoRecuperacion
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.PasoRecuperacion

/**
 * Pantalla para recuperar la contraseña, en dos pasos: [PasoRecuperacion.SOLICITAR] pide el código con el correo
 * y [PasoRecuperacion.RESTABLECER] cambia la contraseña con el código. El cambio de paso se anima con un fundido.
 * En ambos pasos se puede volver al login. Solo muestra [estado] y avisa los eventos; en el paso de restablecer
 * cada campo avisa [onPerderFoco] al salir de él.
 */
@Composable
fun PantallaRecuperacion(
    estado: EstadoRecuperacion,
    onCambiarCorreo: (String) -> Unit,
    onCambiarCodigo: (String) -> Unit,
    onCambiarNueva: (String) -> Unit,
    onCambiarConfirmacion: (String) -> Unit,
    onSolicitarCodigo: () -> Unit,
    onRestablecer: () -> Unit,
    onVolverASolicitar: () -> Unit,
    onVolverAlLogin: () -> Unit,
    onPerderFoco: (CampoCuenta) -> Unit,
    modifier: Modifier = Modifier
) {
    ContenedorCuenta(modifier = modifier) {
        TituloCuenta(texto = R.string.titulo_recuperar_contrasena)
        Crossfade(
            targetState = estado.paso,
            animationSpec = tween(durationMillis = DURACION_FADE_MILLIS),
            label = "pasoRecuperacion"
        ) { paso: PasoRecuperacion ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (paso) {
                    PasoRecuperacion.SOLICITAR -> PasoSolicitar(
                        estado = estado,
                        onCambiarCorreo = onCambiarCorreo,
                        onSolicitarCodigo = onSolicitarCodigo
                    )
                    PasoRecuperacion.RESTABLECER -> PasoRestablecer(
                        estado = estado,
                        onCambiarCodigo = onCambiarCodigo,
                        onCambiarNueva = onCambiarNueva,
                        onCambiarConfirmacion = onCambiarConfirmacion,
                        onRestablecer = onRestablecer,
                        onVolverASolicitar = onVolverASolicitar,
                        onPerderFoco = onPerderFoco
                    )
                }
            }
        }
        TextButton(onClick = onVolverAlLogin) {
            Text(text = stringResource(R.string.boton_volver_iniciar_sesion))
        }
    }
}

/** Paso para pedir el código: explicación, correo y "Enviar código". */
@Composable
private fun PasoSolicitar(
    estado: EstadoRecuperacion,
    onCambiarCorreo: (String) -> Unit,
    onSolicitarCodigo: () -> Unit
) {
    Text(text = stringResource(R.string.texto_solicitar_codigo), style = MaterialTheme.typography.bodyMedium)
    CampoTextoCuenta(
        valor = estado.correo,
        alCambiar = onCambiarCorreo,
        etiqueta = R.string.campo_correo_cuenta,
        error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.CORREO_INVALIDO)),
        tipoTeclado = KeyboardType.Email
    )
    BotonPrincipal(texto = R.string.boton_enviar_codigo, procesando = estado.procesando, onClick = onSolicitarCodigo)
}

/**
 * Paso para cambiar la contraseña: aviso de código enviado, código, nueva contraseña y su confirmación.
 * Cada campo avisa [onPerderFoco] al salir de él.
 */
@Composable
private fun PasoRestablecer(
    estado: EstadoRecuperacion,
    onCambiarCodigo: (String) -> Unit,
    onCambiarNueva: (String) -> Unit,
    onCambiarConfirmacion: (String) -> Unit,
    onRestablecer: () -> Unit,
    onVolverASolicitar: () -> Unit,
    onPerderFoco: (CampoCuenta) -> Unit
) {
    AvisoAnimado(
        texto = if (estado.codigoEnviado) stringResource(R.string.aviso_codigo_enviado) else null,
        esError = false
    )
    CampoTextoCuenta(
        valor = estado.codigo,
        alCambiar = onCambiarCodigo,
        etiqueta = R.string.campo_codigo,
        error = errorDeCampo(errores = estado.errores, delCampo = setOf(ErrorCuenta.CODIGO_INVALIDO)),
        tipoTeclado = KeyboardType.Number,
        alPerderFoco = { onPerderFoco(CampoCuenta.CODIGO) }
    )
    CampoContrasena(
        valor = estado.nueva,
        alCambiar = onCambiarNueva,
        etiqueta = R.string.campo_nueva_contrasena,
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
    BotonPrincipal(texto = R.string.boton_cambiar_contrasena, procesando = estado.procesando, onClick = onRestablecer)
    TextButton(onClick = onVolverASolicitar) {
        Text(text = stringResource(R.string.boton_pedir_otro_codigo))
    }
}

/** Vista previa de [PantallaRecuperacion] en el paso de pedir el código. */
@Preview(showBackground = true)
@Composable
fun PantallaRecuperacionPreview() {
    PizzeriaAppTheme {
        PantallaRecuperacion(
            estado = EstadoRecuperacion(),
            onCambiarCorreo = { _: String -> },
            onCambiarCodigo = { _: String -> },
            onCambiarNueva = { _: String -> },
            onCambiarConfirmacion = { _: String -> },
            onSolicitarCodigo = {},
            onRestablecer = {},
            onVolverASolicitar = {},
            onVolverAlLogin = {},
            onPerderFoco = { _: CampoCuenta -> }
        )
    }
}
