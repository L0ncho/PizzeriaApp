package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga

/** Retorna el recurso del mensaje de [etapa], o null en [EtapaCarga.LISTA]. */
@StringRes
fun mensajeDe(etapa: EtapaCarga): Int? = when (etapa) {
    EtapaCarga.CARGANDO_DATOS -> R.string.cargando_datos
    EtapaCarga.GENERANDO_RESUMEN -> R.string.generando_resumen
    EtapaCarga.LISTA -> null
}

/**
 * Indicador de progreso centrado con el mensaje de la [etapa] debajo. En [EtapaCarga.LISTA] sigue mostrando
 * el último mensaje, para que el texto se desvanezca junto con la rueda durante el fundido de salida.
 */
@Composable
fun IndicadorCarga(etapa: EtapaCarga, modifier: Modifier = Modifier) {
    val mensajeActual: Int? = mensajeDe(etapa)
    var ultimoMensaje: Int? by remember { mutableStateOf<Int?>(null) }
    SideEffect {
        if (mensajeActual != null) ultimoMensaje = mensajeActual
    }
    val mensajeMostrado: Int? = mensajeActual ?: ultimoMensaje

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(16.dp))
        if (mensajeMostrado != null) {
            Text(text = stringResource(mensajeMostrado), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Vista previa de [IndicadorCarga] en la etapa de carga de datos. */
@Preview(showBackground = true)
@Composable
fun IndicadorCargaPreview() {
    PizzeriaAppTheme {
        IndicadorCarga(etapa = EtapaCarga.CARGANDO_DATOS)
    }
}
