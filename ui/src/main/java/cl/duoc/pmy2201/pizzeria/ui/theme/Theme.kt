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
 * Tema "limpio" de la app: fondo Harina (#F5F6F4), tarjetas y contenedores blancos, bordes grises
 * (#D5D9D4 y #E3E6E2), primario verde Albahaca, secundario Salvia y error RojoNonna.
 *
 * No usa color dinámico (Android 12+) ni esquema oscuro: la app es de uso interno y siempre debe verse
 * con los colores de la pizzería, de modo que estados como disponible/no disponible o la pizza seleccionada
 * se distingan igual en todos los equipos, sin depender del fondo de pantalla ni del modo del sistema.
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
