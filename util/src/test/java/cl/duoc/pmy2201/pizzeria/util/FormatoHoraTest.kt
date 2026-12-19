package cl.duoc.pmy2201.pizzeria.util

import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class FormatoHoraTest {

    /** Momento, en milisegundos, de la fecha y hora indicadas en la zona del dispositivo. */
    private fun momentoDe(hora: Int, minuto: Int): Long =
        LocalDateTime.of(2026, 12, 19, hora, minuto).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun formatearHoraUsaDosDigitosParaHoraYMinutos() {
        val texto: String = formatearHora(momentoDe(hora = 9, minuto = 5))

        assertEquals("09:05", texto)
    }

    @Test
    fun formatearHoraMuestraLaHoraDeLaZonaDelDispositivo() {
        assertEquals("23:59", formatearHora(momentoDe(hora = 23, minuto = 59)))
        assertEquals("00:00", formatearHora(momentoDe(hora = 0, minuto = 0)))
    }
}
