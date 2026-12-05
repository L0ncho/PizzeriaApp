package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/**
 * Pantalla de inicio: el resumen del día, los accesos directos a las demás secciones y, al final,
 * los avisos de carga. No tiene barra superior propia; la pone [PantallaPrincipal].
 * Al tocar un acceso directo se llama a [onNavegar] con su pantalla.
 */
@Composable
fun PantallaInicio(
    resumen: ResumenDia,
    erroresCarga: List<String>,
    onNavegar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ResumenDiaCard(resumen = resumen) }
        item { AccesosDirectos(onNavegar = onNavegar) }
        item { AvisosCarga(errores = erroresCarga) }
    }
}

/**
 * Grilla de 2 columnas con una tarjeta por cada opción de [accesosDirectos], con su ícono y su título.
 * Se arma con filas en vez de una grilla perezosa porque va dentro de la [LazyColumn] de [PantallaInicio],
 * que no admite otra lista desplazable adentro. Las tarjetas de una fila quedan del mismo alto.
 * El ícono es decorativo (sin descripción) porque el título ya está escrito al lado.
 */
@Composable
private fun AccesosDirectos(onNavegar: (Pantalla) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        accesosDirectos().chunked(2).forEach { fila: List<OpcionMenu> ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fila.forEach { opcion: OpcionMenu ->
                    Card(
                        onClick = { onNavegar(opcion.pantalla) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(imageVector = opcion.icono, contentDescription = null)
                            Text(text = stringResource(opcion.titulo), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Vista previa de [PantallaInicio] con el resumen en 0, los accesos directos y sin avisos. */
@Preview(showBackground = true)
@Composable
fun PantallaInicioPreview() {
    PizzeriaAppTheme {
        PantallaInicio(
            resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
            erroresCarga = emptyList(),
            onNavegar = { _: Pantalla -> }
        )
    }
}
