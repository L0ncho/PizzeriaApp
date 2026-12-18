package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SesionRepositoryEnMemoriaTest {

    private val cuenta: Cuenta = Cuenta(correo = "ana@example.com", rol = Rol.CLIENTE, sal = "sal", hash = "hash")

    @Test
    fun empiezaSinSesion() {
        val repositorio: SesionRepositoryEnMemoria = SesionRepositoryEnMemoria()

        assertNull(repositorio.sesion.value)
    }

    @Test
    fun iniciarPublicaLaCuenta() {
        val repositorio: SesionRepositoryEnMemoria = SesionRepositoryEnMemoria()

        repositorio.iniciar(cuenta)

        assertEquals(cuenta, repositorio.sesion.value)
    }

    @Test
    fun cerrarDejaLaSesionEnNull() {
        val repositorio: SesionRepositoryEnMemoria = SesionRepositoryEnMemoria()
        repositorio.iniciar(cuenta)

        repositorio.cerrar()

        assertNull(repositorio.sesion.value)
    }
}
