package cl.duoc.pmy2201.pizzeria.util

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Formatea montos en pesos chilenos, sin decimales y con punto de miles (ej.: $11.990).
 */
object FormatoMoneda {

    private val formato: DecimalFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.forLanguageTag("es-CL"))).apply {
        roundingMode = RoundingMode.HALF_UP
    }

    /**
     * Formatea [monto], en pesos, como `$` seguido de la parte entera con punto como separador de miles
     * y sin decimales; por ejemplo, `11990.0` → `"$11.990"`.
     * Los decimales se redondean al entero más cercano y un `.5` exacto sube ([RoundingMode.HALF_UP]);
     * por ejemplo, `11990.5` → `"$11.991"`.
     */
    fun formatear(monto: Double): String = "\$${formato.format(monto)}"
}
