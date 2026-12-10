package cl.duoc.pmy2201.pizzeria.util

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formatea distancias en kilómetros con el formato chileno: coma decimal y un decimal (ej.: 3,5).
 */
object FormatoDistancia {

    private val formato: DecimalFormat = DecimalFormat("#,##0.0", DecimalFormatSymbols(Locale.forLanguageTag("es-CL"))).apply {
        roundingMode = RoundingMode.HALF_UP
    }

    /**
     * Formatea [km] con coma decimal y exactamente un decimal; por ejemplo, `3.5` → `"3,5"` y `2.0` → `"2,0"`.
     * Se muestra siempre un decimal para que todas las distancias se lean igual. El segundo decimal se redondea
     * y un `5` exacto sube ([RoundingMode.HALF_UP]); por ejemplo, `3.25` → `"3,3"`.
     */
    fun formatear(km: Double): String = formato.format(km)
}
