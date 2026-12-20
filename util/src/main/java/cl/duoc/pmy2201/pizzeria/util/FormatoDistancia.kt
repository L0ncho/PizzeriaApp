package cl.duoc.pmy2201.pizzeria.util

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Formato chileno de distancias en kilómetros para mostrar en pantalla. */
object FormatoDistancia {

    private val formato: DecimalFormat = DecimalFormat("#,##0.0", DecimalFormatSymbols(Locale.forLanguageTag("es-CL"))).apply {
        roundingMode = RoundingMode.HALF_UP
    }

    /**
     * Formatea [km] con coma decimal y siempre un decimal, para que todas las distancias se lean igual;
     * redondea con [RoundingMode.HALF_UP]. Por ejemplo, `3.25` → `"3,3"`.
     */
    fun formatear(km: Double): String = formato.format(km)
}
