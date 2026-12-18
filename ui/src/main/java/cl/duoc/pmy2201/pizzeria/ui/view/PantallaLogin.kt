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
import cl.duoc.pmy2201.pizzeria.service.AutenticacionService
import cl.duoc.pmy2201.pizzeria.service.CampoLogin
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.AvisoLogin
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.CampoCuenta
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoLogin
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.ModoLogin

/**
 * Pantalla de login: en [ModoLogin.CONFIGURACION_INICIAL] crea la contraseña del administrador y en
 * [ModoLogin.INGRESO] ingresa con correo y contraseña. El cambio de modo se anima con un fundido.
 * Solo muestra [estado] y avisa los eventos; el aviso general va bajo el botón principal.
 * En la configuración inicial cada campo avisa [onPerderFoco] al salir de él; en el ingreso no.
 */
@Composable
fun PantallaLogin(
    estado: EstadoLogin,
    onCambiarCorreo: (String) -> Unit,
    onCambiarContrasena: (String) -> Unit,
    onCambiarConfirmacion: (String) -> Unit,
    onIngresar: () -> Unit,
    onConfigurar: () -> Unit,
    onIrARegistro: () -> Unit,
    onIrARecuperar: () -> Unit,
    onPerderFoco: (CampoCuenta) -> Unit,
    modifier: Modifier = Modifier
) {
    ContenedorCuenta(modifier = modifier) {
        Crossfade(
            targetState = estado.modo,
            animationSpec = tween(durationMillis = DURACION_FADE_MILLIS),
            label = "modoLogin"
        ) { modo: ModoLogin ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (modo) {
                    ModoLogin.CONFIGURACION_INICIAL -> ConfiguracionInicial(
                        estado = estado,
                        onCambiarContrasena = onCambiarContrasena,
                        onCambiarConfirmacion = onCambiarConfirmacion,
                        onConfigurar = onConfigurar,
                        onPerderFoco = onPerderFoco
                    )
                    ModoLogin.INGRESO -> Ingreso(
                        estado = estado,
                        onCambiarCorreo = onCambiarCorreo,
                        onCambiarContrasena = onCambiarContrasena,
                        onIngresar = onIngresar,
                        onIrARegistro = onIrARegistro,
                        onIrARecuperar = onIrARecuperar
                    )
                }
            }
        }
    }
}

/**
 * Formulario para crear la contraseña del administrador, con su correo en la explicación.
 * Cada campo avisa [onPerderFoco] al salir de él.
 */
@Composable
private fun ConfiguracionInicial(
    estado: EstadoLogin,
    onCambiarContrasena: (String) -> Unit,
    onCambiarConfirmacion: (String) -> Unit,
    onConfigurar: () -> Unit,
    onPerderFoco: (CampoCuenta) -> Unit
) {
    TituloCuenta(texto = R.string.titulo_configuracion_inicial)
    Text(
        text = stringResource(R.string.texto_configuracion_inicial, AutenticacionService.CORREO_ADMINISTRADOR),
        style = MaterialTheme.typography.bodyMedium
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
    BotonPrincipal(texto = R.string.boton_guardar_contrasena, procesando = estado.procesando, onClick = onConfigurar)
    AvisoDeLogin(aviso = estado.aviso)
}

/** Formulario de ingreso con correo y contraseña, y los accesos a recuperar la contraseña y a registrarse. */
@Composable
private fun Ingreso(
    estado: EstadoLogin,
    onCambiarCorreo: (String) -> Unit,
    onCambiarContrasena: (String) -> Unit,
    onIngresar: () -> Unit,
    onIrARegistro: () -> Unit,
    onIrARecuperar: () -> Unit
) {
    TituloCuenta(texto = R.string.titulo_iniciar_sesion)
    CampoTextoCuenta(
        valor = estado.correo,
        alCambiar = onCambiarCorreo,
        etiqueta = R.string.campo_correo_cuenta,
        error = if (CampoLogin.CORREO in estado.camposVacios) R.string.error_correo_vacio else null,
        tipoTeclado = KeyboardType.Email
    )
    CampoContrasena(
        valor = estado.contrasena,
        alCambiar = onCambiarContrasena,
        etiqueta = R.string.campo_contrasena,
        error = if (CampoLogin.CONTRASENA in estado.camposVacios) R.string.error_contrasena_vacia else null
    )
    BotonPrincipal(texto = R.string.boton_ingresar, procesando = estado.procesando, onClick = onIngresar)
    AvisoDeLogin(aviso = estado.aviso)
    TextButton(onClick = onIrARecuperar) {
        Text(text = stringResource(R.string.boton_olvidaste_contrasena))
    }
    TextButton(onClick = onIrARegistro) {
        Text(text = stringResource(R.string.boton_registrate))
    }
}

/** Muestra [aviso] con su texto; los de ingreso fallido van en color de error. */
@Composable
private fun AvisoDeLogin(aviso: AvisoLogin?) {
    val texto: String? = when (aviso) {
        AvisoLogin.Incorrecto -> stringResource(R.string.aviso_incorrecto)
        is AvisoLogin.Bloqueada -> stringResource(R.string.aviso_bloqueada, aviso.minutosRestantes)
        AvisoLogin.AdministradorCreado -> stringResource(R.string.aviso_administrador_creado)
        AvisoLogin.YaConfigurado -> stringResource(R.string.aviso_ya_configurado)
        AvisoLogin.ContrasenaRestablecida -> stringResource(R.string.aviso_contrasena_restablecida)
        null -> null
    }
    AvisoAnimado(texto = texto, esError = aviso is AvisoLogin.Incorrecto || aviso is AvisoLogin.Bloqueada)
}

/** Vista previa de [PantallaLogin] en modo ingreso, sin datos escritos. */
@Preview(showBackground = true)
@Composable
fun PantallaLoginPreview() {
    PizzeriaAppTheme {
        PantallaLogin(
            estado = EstadoLogin(),
            onCambiarCorreo = { _: String -> },
            onCambiarContrasena = { _: String -> },
            onCambiarConfirmacion = { _: String -> },
            onIngresar = {},
            onConfigurar = {},
            onIrARegistro = {},
            onIrARecuperar = {},
            onPerderFoco = { _: CampoCuenta -> }
        )
    }
}
