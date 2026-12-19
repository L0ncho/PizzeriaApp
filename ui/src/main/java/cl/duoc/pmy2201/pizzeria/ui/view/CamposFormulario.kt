package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import cl.duoc.pmy2201.pizzeria.ui.R

/**
 * Mensaje del último resultado, con "Cliente frecuente" en otra línea si aplica
 * y en color de error si el pedido no se registró.
 */
@Composable
internal fun TextoMensaje(mensaje: MensajeOperador) {
    val colorMensaje: Color = if (mensaje.esError) MaterialTheme.colorScheme.error else Color.Unspecified
    Text(
        text = stringResource(mensaje.texto, *mensaje.argumentos.toTypedArray()),
        color = colorMensaje,
        style = MaterialTheme.typography.bodyLarge
    )
    if (mensaje.clienteFrecuente) {
        Text(
            text = stringResource(R.string.mensaje_cliente_frecuente),
            color = colorMensaje,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/**
 * Campo de texto del formulario con su etiqueta y, si [conError] es true, el texto [error] bajo el campo.
 * Con [habilitado] en false se muestra sin permitir cambios.
 *
 * Llama a [alPerderFoco] cada vez que el campo pasa de tener el foco a no tenerlo. Se recuerda si tuvo el foco
 * porque `onFocusChanged` también avisa "sin foco" al componerse, y eso no debe contar como perderlo.
 */
@Composable
internal fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    @StringRes etiqueta: Int,
    @StringRes error: Int?,
    conError: Boolean,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    unaLinea: Boolean = true,
    habilitado: Boolean = true,
    alPerderFoco: () -> Unit = {}
) {
    var tuvoFoco: Boolean by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        enabled = habilitado,
        label = { Text(text = stringResource(etiqueta)) },
        isError = conError,
        supportingText = if (conError && error != null) {
            { Text(text = stringResource(error)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
        singleLine = unaLinea,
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
