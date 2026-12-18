package cl.duoc.pmy2201.pizzeria.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class HashContrasenaTest {

    private val contrasena: String = "pizza123"

    @Test
    fun mismaContrasenaYSalDanElMismoHash() {
        val sal: String = HashContrasena.generarSal()

        val primero: String = HashContrasena.calcularHash(contrasena = contrasena, sal = sal)
        val segundo: String = HashContrasena.calcularHash(contrasena = contrasena, sal = sal)

        assertEquals(primero, segundo)
    }

    @Test
    fun otraSalDaOtroHash() {
        val conPrimeraSal: String = HashContrasena.calcularHash(contrasena = contrasena, sal = HashContrasena.generarSal())
        val conSegundaSal: String = HashContrasena.calcularHash(contrasena = contrasena, sal = HashContrasena.generarSal())

        assertNotEquals(conPrimeraSal, conSegundaSal)
    }

    @Test
    fun hashNoContieneLaContrasena() {
        val hash: String = HashContrasena.calcularHash(contrasena = contrasena, sal = HashContrasena.generarSal())

        assertFalse(hash.contains(contrasena))
    }

    @Test
    fun verificarAceptaLaContrasenaCorrectaYRechazaOtra() {
        val sal: String = HashContrasena.generarSal()
        val hashGuardado: String = HashContrasena.calcularHash(contrasena = contrasena, sal = sal)

        val correctaEsAceptada: Boolean =
            HashContrasena.verificar(contrasena = contrasena, sal = sal, hashGuardado = hashGuardado)
        val otraEsAceptada: Boolean =
            HashContrasena.verificar(contrasena = "pasta456", sal = sal, hashGuardado = hashGuardado)

        assertTrue(correctaEsAceptada)
        assertFalse(otraEsAceptada)
    }

    @Test
    fun dosSalesGeneradasSonDistintas() {
        val primera: String = HashContrasena.generarSal()
        val segunda: String = HashContrasena.generarSal()

        assertNotEquals(primera, segunda)
    }
}
