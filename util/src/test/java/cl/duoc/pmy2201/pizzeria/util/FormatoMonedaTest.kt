package cl.duoc.pmy2201.pizzeria.util

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatoMonedaTest {

    @Test
    fun montoConMilesSeFormateaConPuntoDeMiles() {
        val formateado: String = FormatoMoneda.formatear(11990.0)

        assertEquals("\$11.990", formateado)
    }

    @Test
    fun ceroSeFormateaSinDecimales() {
        val formateado: String = FormatoMoneda.formatear(0.0)

        assertEquals("\$0", formateado)
    }

    @Test
    fun montoEnMillonesLlevaDosPuntosDeMiles() {
        val formateado: String = FormatoMoneda.formatear(1234567.0)

        assertEquals("\$1.234.567", formateado)
    }

    /**
     * Comprueba el caso `.5` exacto con `RoundingMode.HALF_UP`: sube al entero siguiente.
     * Con `HALF_EVEN` daría "$11.990", porque 11990 es par. Se usa `.5` porque es exacto en binario,
     * así que el resultado no depende de la imprecisión de `Double`.
     */
    @Test
    fun medioPesoSeRedondeaHaciaArribaConHalfUp() {
        val formateado: String = FormatoMoneda.formatear(11990.5)

        assertEquals("\$11.991", formateado)
    }
}
