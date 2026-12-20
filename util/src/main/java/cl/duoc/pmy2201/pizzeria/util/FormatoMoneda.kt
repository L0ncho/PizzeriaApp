package cl.duoc.pmy2201.pizzeria.util

import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Formato de montos en pesos chilenos para mostrar en pantalla. */
object FormatoMoneda {

    private val formato: DecimalFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.forLanguageTag("es-CL"))).apply {
        roundingMode = RoundingMode.HALF_UP
    }

    /**
     * Formatea [monto] como `$` y la parte entera con punto de miles; por ejemplo, `11990.0` → `"$11.990"`.
     * Los decimales se redondean al entero más cercano con [RoundingMode.HALF_UP].
     */
    fun formatear(monto: Double): String = "\$${formato.format(monto)}"
}
