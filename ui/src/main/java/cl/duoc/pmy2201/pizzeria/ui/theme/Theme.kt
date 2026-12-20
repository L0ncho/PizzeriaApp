package cl.duoc.pmy2201.pizzeria.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EsquemaLimpio: ColorScheme = lightColorScheme(
    primary = Albahaca,
    onPrimary = Color.White,
    primaryContainer = AlbahacaClaro,
    onPrimaryContainer = AlbahacaOscuro,
    secondary = Salvia,
    onSecondary = Color.White,
    secondaryContainer = SalviaClaro,
    onSecondaryContainer = AlbahacaOscuro,
    background = Harina,
    onBackground = Tinta,
    surface = Harina,
    onSurface = Tinta,
    surfaceVariant = Color.White,
    onSurfaceVariant = TextoSecundario,
    error = RojoNonna,
    onError = Color.White,
    outline = Borde,
    outlineVariant = BordeSuave,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    surfaceDim = HarinaGris,
    surfaceBright = Harina
)

/** Esquinas menos redondeadas en tarjetas (medium), chips (small) y diálogos (extraLarge); los botones no cambian. */
private val FormasLimpias: Shapes = Shapes(
    small = RoundedCornerShape(size = 6.dp),
    medium = RoundedCornerShape(size = 8.dp),
    extraLarge = RoundedCornerShape(size = 16.dp)
)

/**
 * Tema de la app: fondo [Harina], tarjetas y contenedores blancos, primario [Albahaca], secundario [Salvia]
 * y error [RojoNonna]. Sin color dinámico ni esquema oscuro, para que la app se vea con los colores de la
 * pizzería y estados como disponible o seleccionada se distingan igual en todos los equipos.
 */
@Composable
fun PizzeriaAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaLimpio,
        shapes = FormasLimpias,
        typography = Typography,
        content = content
    )
}
