package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.ErrorCuenta
import cl.duoc.pmy2201.pizzeria.ui.R

/** Ancho máximo del logo en las pantallas de cuenta, para que deje espacio al formulario en pantallas chicas. */
private val ANCHO_MAXIMO_LOGO_CUENTA: Dp = 160.dp

/** Ancho máximo de la tarjeta de las pantallas de cuenta, para que en horizontal y en tablets no se estire de más. */
private val ANCHO_MAXIMO_TARJETA_CUENTA: Dp = 480.dp

/** Retorna el texto que explica [error] bajo su campo. */
@StringRes
internal fun textoErrorCuenta(error: ErrorCuenta): Int = when (error) {
    ErrorCuenta.NOMBRE_INVALIDO -> R.string.error_nombre
    ErrorCuenta.TELEFONO_INVALIDO -> R.string.error_telefono
    ErrorCuenta.CORREO_INVALIDO -> R.string.error_correo
    ErrorCuenta.CORREO_CORPORATIVO -> R.string.error_correo_corporativo
    ErrorCuenta.CORREO_EN_USO -> R.string.error_correo_en_uso
    ErrorCuenta.DIRECCION_INVALIDA -> R.string.error_direccion
    ErrorCuenta.CONTRASENA_DEBIL -> R.string.error_contrasena_debil
    ErrorCuenta.CONTRASENAS_DISTINTAS -> R.string.error_contrasenas_distintas
    ErrorCuenta.CODIGO_INVALIDO -> R.string.error_codigo_invalido
}

/** Retorna el texto del primer error de [errores] que pertenece a un campo ([delCampo]), o null si no tiene ninguno. */
@StringRes
internal fun errorDeCampo(errores: Set<ErrorCuenta>, delCampo: Set<ErrorCuenta>): Int? =
    errores.firstOrNull { error: ErrorCuenta -> error in delCampo }?.let { error: ErrorCuenta -> textoErrorCuenta(error) }

/**
 * Estructura común de las pantallas de cuenta: el logo arriba y debajo una tarjeta con el [contenido].
 * Sin barra superior ni menú, porque sin sesión no hay secciones. Todo se desplaza en vertical para caber en
 * pantallas chicas y en horizontal; `safeDrawingPadding` evita las barras del sistema y el teclado.
 */
@Composable
internal fun ContenedorCuenta(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    val logo: Painter = painterResource(R.drawable.logo_la_nonna)
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = logo,
                contentDescription = stringResource(R.string.descripcion_logo),
                modifier = Modifier
                    .widthIn(max = ANCHO_MAXIMO_LOGO_CUENTA)
                    .fillMaxWidth()
                    .aspectRatio(logo.intrinsicSize.width / logo.intrinsicSize.height)
            )
            Card(
                modifier = Modifier
                    .widthIn(max = ANCHO_MAXIMO_TARJETA_CUENTA)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = contenido
                )
            }
        }
    }
}

/** Título de la tarjeta de una pantalla de cuenta. */
@Composable
internal fun TituloCuenta(@StringRes texto: Int) {
    Text(text = stringResource(texto), style = MaterialTheme.typography.titleMedium)
}

/**
 * [CampoTexto] de una pantalla de cuenta: muestra [error] bajo el campo cuando no es null y llama a [alPerderFoco]
 * cada vez que el campo pierde el foco.
 */
@Composable
internal fun CampoTextoCuenta(
    valor: String,
    alCambiar: (String) -> Unit,
    @StringRes etiqueta: Int,
    @StringRes error: Int?,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    alPerderFoco: () -> Unit = {}
) {
    CampoTexto(
        valor = valor,
        alCambiar = alCambiar,
        etiqueta = etiqueta,
        error = error,
        conError = error != null,
        tipoTeclado = tipoTeclado,
        alPerderFoco = alPerderFoco
    )
}

/**
 * Campo de contraseña con su etiqueta y, si [error] no es null, ese texto bajo el campo.
 * El botón Mostrar/Ocultar cambia si se ve lo escrito; ese estado es solo visual y queda en la vista.
 *
 * Igual que [CampoTexto], llama a [alPerderFoco] cada vez que el campo pasa de tener el foco a no tenerlo; se recuerda
 * si tuvo el foco porque `onFocusChanged` también avisa "sin foco" al componerse, y eso no debe contar como perderlo.
 */
@Composable
internal fun CampoContrasena(
    valor: String,
    alCambiar: (String) -> Unit,
    @StringRes etiqueta: Int,
    @StringRes error: Int?,
    alPerderFoco: () -> Unit = {}
) {
    var visible: Boolean by rememberSaveable { mutableStateOf(false) }
    var tuvoFoco: Boolean by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(text = stringResource(etiqueta)) },
        isError = error != null,
        supportingText = if (error != null) {
            { Text(text = stringResource(error)) }
        } else {
            null
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) {
                Text(text = stringResource(if (visible) R.string.boton_ocultar else R.string.boton_mostrar))
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { estado: FocusState ->
                if (estado.isFocused) {
                    tuvoFoco = true
                } else if (tuvoFoco) {
                    tuvoFoco = false
                    alPerderFoco()
                }
            }
    )
}

/**
 * Botón principal de una pantalla de cuenta. Mientras [procesando] es true queda deshabilitado y muestra un
 * indicador de progreso pequeño junto a su [texto].
 */
@Composable
internal fun BotonPrincipal(@StringRes texto: Int, procesando: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !procesando, modifier = Modifier.fillMaxWidth()) {
        if (procesando) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = stringResource(texto))
    }
}

/**
 * Aviso general que aparece y desaparece con Fade In y Fade Out de [DURACION_FADE_MILLIS]; se oculta con [texto] null.
 * Recuerda el último texto mostrado para que siga visible mientras se desvanece. Va en color de error si [esError].
 */
@Composable
internal fun AvisoAnimado(texto: String?, esError: Boolean) {
    var ultimoTexto: String by remember { mutableStateOf(texto ?: "") }
    var ultimoEsError: Boolean by remember { mutableStateOf(esError) }
    LaunchedEffect(texto, esError) {
        if (texto != null) {
            ultimoTexto = texto
            ultimoEsError = esError
        }
    }
    AnimatedVisibility(
        visible = texto != null,
        enter = fadeIn(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS)),
        exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_MILLIS))
    ) {
        val error: Boolean = if (texto != null) esError else ultimoEsError
        Text(
            text = texto ?: ultimoTexto,
            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
