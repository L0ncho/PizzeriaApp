package cl.duoc.pmy2201.pizzeria.ui.view

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.pmy2201.pizzeria.model.ResumenDia
import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.theme.PizzeriaAppTheme
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla

/** Ancho desde el que Inicio usa dos columnas: el corte de Material entre ancho "compacto" y "mediano". */
private val ANCHO_MEDIANO: Dp = 600.dp

/** Fracción del ancho disponible que ocupa el logo, antes de aplicar [ANCHO_MAXIMO_LOGO]. */
private const val FRACCION_ANCHO_LOGO: Float = 0.7f

/** Ancho máximo del logo, para que no crezca de más en pantallas anchas. */
private val ANCHO_MAXIMO_LOGO: Dp = 280.dp

/** Ancho máximo del lema, para que en pantallas anchas no forme líneas difíciles de leer. */
private val ANCHO_MAXIMO_LEMA: Dp = 480.dp

/** Separación entre grupos de Inicio (encabezado, resumen, accesos directos y avisos). */
private val SEPARACION_GRUPOS: Dp = 24.dp

/** Separación entre los elementos de un mismo grupo. */
private val SEPARACION_INTERNA: Dp = 8.dp

/**
 * Contenido de Inicio en cuatro grupos: encabezado (logo y lema), [ResumenDiaCard], accesos directos a las demás
 * secciones (avisan [onNavegar]) y [AvisosCarga] con [erroresCarga].
 *
 * Con ancho de al menos [ANCHO_MEDIANO], o más ancho que alto, usa dos columnas desplazables: el encabezado
 * centrado a la izquierda y los demás grupos a la derecha. La segunda condición cubre los teléfonos chicos en
 * horizontal, con ancho útil bajo [ANCHO_MEDIANO] y muy poco alto. Si no, una sola columna desplazable.
 */
@Composable
fun PantallaInicio(
    resumen: ResumenDia,
    erroresCarga: List<String>,
    onNavegar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= ANCHO_MEDIANO || maxWidth > maxHeight) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // La caja centra el encabezado; si no cabe en el alto, la columna interior se desplaza.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        EncabezadoInicio()
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(SEPARACION_GRUPOS)
                ) {
                    ResumenDiaCard(resumen = resumen)
                    AccesosDirectos(onNavegar = onNavegar)
                    AvisosCarga(errores = erroresCarga)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(SEPARACION_GRUPOS)
            ) {
                EncabezadoInicio()
                ResumenDiaCard(resumen = resumen)
                AccesosDirectos(onNavegar = onNavegar)
                AvisosCarga(errores = erroresCarga)
            }
        }
    }
}

/**
 * Encabezado centrado: el logo, con [FRACCION_ANCHO_LOGO] del ancho hasta [ANCHO_MAXIMO_LOGO] y sin deformarse,
 * y el lema en cursiva con ancho máximo [ANCHO_MAXIMO_LEMA].
 */
@Composable
private fun EncabezadoInicio(modifier: Modifier = Modifier) {
    val logo: Painter = painterResource(R.drawable.logo_la_nonna)
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SEPARACION_INTERNA)
    ) {
        // La caja limita el ancho a la fracción; dentro, el logo llena ese ancho sin pasar del tope.
        Box(modifier = Modifier.fillMaxWidth(FRACCION_ANCHO_LOGO), contentAlignment = Alignment.Center) {
            Image(
                painter = logo,
                contentDescription = stringResource(R.string.descripcion_logo),
                modifier = Modifier
                    .widthIn(max = ANCHO_MAXIMO_LOGO)
                    .fillMaxWidth()
                    .aspectRatio(logo.intrinsicSize.width / logo.intrinsicSize.height)
            )
        }
        Text(
            text = stringResource(R.string.texto_lema),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = ANCHO_MAXIMO_LEMA)
        )
    }
}

/**
 * La descripción de la app y, debajo, un botón por cada opción de [accesosDirectos] en filas de 2 del mismo alto.
 * El ícono es decorativo (sin descripción) porque el título ya está escrito al lado.
 */
@Composable
private fun AccesosDirectos(onNavegar: (Pantalla) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(SEPARACION_INTERNA)) {
        Text(
            text = stringResource(R.string.texto_descripcion_app),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        accesosDirectos().chunked(2).forEach { fila: List<OpcionMenu> ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fila.forEach { opcion: OpcionMenu ->
                    Button(
                        onClick = { onNavegar(opcion.pantalla) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Icon(imageVector = opcion.icono, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(opcion.titulo))
                    }
                }
                if (fila.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Vista previa de [PantallaInicio] en vertical, con el resumen en 0 y sin avisos. */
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

/** Vista previa de [PantallaInicio] en horizontal, con las dos columnas lado a lado. */
@Preview(showBackground = true, widthDp = 800, heightDp = 360)
@Composable
fun PantallaInicioHorizontalPreview() {
    PizzeriaAppTheme {
        PantallaInicio(
            resumen = ResumenDia(totalClientes = 0, totalPedidos = 0, nombreUltimoCliente = null),
            erroresCarga = emptyList(),
            onNavegar = { _: Pantalla -> }
        )
    }
}
