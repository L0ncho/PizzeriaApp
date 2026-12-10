package cl.duoc.pmy2201.pizzeria.util

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatoDistanciaTest {

    @Test
    fun distanciaConDecimalUsaComa() {
        val formateada: String = FormatoDistancia.formatear(3.5)

        assertEquals("3,5", formateada)
    }

    @Test
    fun distanciaEnteraMuestraUnDecimal() {
        val formateada: String = FormatoDistancia.formatear(2.0)

        assertEquals("2,0", formateada)
    }

    /** Se usa `.25` porque es exacto en binario, así el resultado no depende de la imprecisión de `Double`. */
    @Test
    fun segundoDecimalSeRedondeaHaciaArriba() {
        val formateada: String = FormatoDistancia.formatear(3.25)

        assertEquals("3,3", formateada)
    }
}
