package cl.duoc.pmy2201.pizzeria.ui.view

import cl.duoc.pmy2201.pizzeria.ui.R
import cl.duoc.pmy2201.pizzeria.ui.viewmodel.EtapaCarga
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IndicadorCargaTest {

    @Test
    fun mensajeDeCargandoDatosEsCargandoDatos() {
        val mensaje: Int? = mensajeDe(EtapaCarga.CARGANDO_DATOS)

        assertEquals(R.string.cargando_datos, mensaje)
    }

    @Test
    fun mensajeDeGenerandoResumenEsGenerandoResumen() {
        val mensaje: Int? = mensajeDe(EtapaCarga.GENERANDO_RESUMEN)

        assertEquals(R.string.generando_resumen, mensaje)
    }

    @Test
    fun mensajeDeListaEsNull() {
        val mensaje: Int? = mensajeDe(EtapaCarga.LISTA)

        assertNull(mensaje)
    }
}
