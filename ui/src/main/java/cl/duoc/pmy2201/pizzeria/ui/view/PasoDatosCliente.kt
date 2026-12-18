package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.service.CampoPedido
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EstadoFormulario

/**
 * Paso 1 del formulario: los datos del cliente de [estado], con el error de cada campo que esté en
 * [EstadoFormulario.camposConError], el botón "Continuar" y el [mensaje] del último resultado, si hay.
 */
@Composable
internal fun PasoDatosCliente(
    estado: EstadoFormulario,
    mensaje: MensajeOperador?,
    onCambiarDatoCliente: (CampoPedido, String) -> Unit,
    onPerderFoco: (CampoPedido) -> Unit,
    onContinuar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = stringResource(R.string.titulo_datos_cliente), style = MaterialTheme.typography.titleMedium)
            CampoTexto(
                valor = estado.nombre,
                alCambiar = { valor: String -> onCambiarDatoCliente(CampoPedido.NOMBRE, valor) },
                etiqueta = R.string.campo_nombre,
                error = R.string.error_nombre,
                conError = CampoPedido.NOMBRE in estado.camposConError,
                alPerderFoco = { onPerderFoco(CampoPedido.NOMBRE) }
            )
            CampoTexto(
                valor = estado.telefono,
                alCambiar = { valor: String -> onCambiarDatoCliente(CampoPedido.TELEFONO, valor) },
                etiqueta = R.string.campo_telefono,
                error = R.string.error_telefono,
                conError = CampoPedido.TELEFONO in estado.camposConError,
                tipoTeclado = KeyboardType.Phone,
                alPerderFoco = { onPerderFoco(CampoPedido.TELEFONO) }
            )
            CampoTexto(
                valor = estado.correo,
                alCambiar = { valor: String -> onCambiarDatoCliente(CampoPedido.CORREO, valor) },
                etiqueta = R.string.campo_correo,
                error = R.string.error_correo,
                conError = CampoPedido.CORREO in estado.camposConError,
                tipoTeclado = KeyboardType.Email,
                alPerderFoco = { onPerderFoco(CampoPedido.CORREO) }
            )
            CampoTexto(
                valor = estado.direccion,
                alCambiar = { valor: String -> onCambiarDatoCliente(CampoPedido.DIRECCION, valor) },
                etiqueta = R.string.campo_direccion,
                error = R.string.error_direccion,
                conError = CampoPedido.DIRECCION in estado.camposConError,
                alPerderFoco = { onPerderFoco(CampoPedido.DIRECCION) }
            )
            Button(onClick = onContinuar, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(R.string.boton_continuar))
            }
            if (mensaje != null) TextoMensaje(mensaje = mensaje)
        }
    }
}
