package cl.duoc.pmy2201.pizzeria.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Formatea [momento], en milisegundos desde epoch, como hora de 24 horas `HH:mm` en la zona horaria
 * del dispositivo; por ejemplo, `"09:05"`.
 */
fun formatearHora(momento: Long): String =
    Instant.ofEpochMilli(momento).atZone(ZoneId.systemDefault()).format(FORMATO_HORA)
