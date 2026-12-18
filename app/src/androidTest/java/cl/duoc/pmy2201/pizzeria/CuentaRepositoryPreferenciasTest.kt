package cl.duoc.pmy2201.pizzeria

import android.content.Context
import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Cuenta
import cl.duoc.pmy2201.pizzeria.model.Rol
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Prueba de [CuentaRepositoryPreferencias] sobre un archivo de preferencias propio, distinto del de la app,
 * que se vacía antes de cada prueba.
 */
class CuentaRepositoryPreferenciasTest {

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val preferencias: SharedPreferences =
        contexto.getSharedPreferences(ARCHIVO_PRUEBA, Context.MODE_PRIVATE)

    private val repositorio: CuentaRepositoryPreferencias = CuentaRepositoryPreferencias(preferencias)

    @Before
    fun limpiarPreferencias() {
        preferencias.edit().clear().commit()
    }

    /** Retorna una cuenta de prueba con [correo] y [rol], sin campos opcionales. */
    private fun cuenta(correo: String, rol: Rol = Rol.CLIENTE): Cuenta =
        Cuenta(correo = correo, rol = rol, sal = "0a1b2c3d", hash = "4e5f6a7b")

    @Test
    fun guardarYBuscarConservaTodosLosCampos() {
        val completa: Cuenta = Cuenta(
            correo = "ana@correo.cl",
            rol = Rol.PERSONAL,
            sal = "0a1b2c3d",
            hash = "4e5f6a7b",
            intentosFallidos = 3,
            bloqueadaHasta = 1_800_000_000_123L,
            hashCodigo = "8c9d0e1f",
            codigoVenceEn = 1_800_000_600_456L,
            intentosCodigo = 2
        )

        repositorio.guardar(completa)

        assertEquals(completa, repositorio.buscar("ana@correo.cl"))
    }

    @Test
    fun camposNulosSeGuardanAusentesYSeLeenComoNull() {
        repositorio.guardar(cuenta("ana@correo.cl"))

        val json: JSONObject = JSONObject(
            preferencias.getString(CuentaRepositoryPreferencias.PREFIJO_CLAVE + "ana@correo.cl", null) as String
        )
        assertFalse(json.has("bloqueadaHasta"))
        assertFalse(json.has("hashCodigo"))
        assertFalse(json.has("codigoVenceEn"))

        val leida: Cuenta? = repositorio.buscar("ana@correo.cl")
        assertNotNull(leida)
        assertNull(leida?.bloqueadaHasta)
        assertNull(leida?.hashCodigo)
        assertNull(leida?.codigoVenceEn)
        assertEquals(cuenta("ana@correo.cl"), leida)
    }

    @Test
    fun guardarReemplazaLaCuentaConElMismoCorreo() {
        repositorio.guardar(cuenta("ana@correo.cl"))
        val actualizada: Cuenta = cuenta("ana@correo.cl").copy(intentosFallidos = 4, bloqueadaHasta = 99L)

        repositorio.guardar(actualizada)

        assertEquals(actualizada, repositorio.buscar("ana@correo.cl"))
        val claves: List<String> = preferencias.all.keys
            .filter { clave: String -> clave.startsWith(CuentaRepositoryPreferencias.PREFIJO_CLAVE) }
        assertEquals(1, claves.size)
    }

    @Test
    fun buscarCorreoInexistenteRetornaNull() {
        repositorio.guardar(cuenta("ana@correo.cl"))

        assertNull(repositorio.buscar("beto@correo.cl"))
    }

    @Test
    fun existeCuentaConIndicaSiHayCuentasDeEseRol() {
        assertFalse(repositorio.existeCuentaCon(Rol.CLIENTE))
        assertFalse(repositorio.existeCuentaCon(Rol.PERSONAL))

        repositorio.guardar(cuenta(correo = "ana@correo.cl", rol = Rol.CLIENTE))

        assertTrue(repositorio.existeCuentaCon(Rol.CLIENTE))
        assertFalse(repositorio.existeCuentaCon(Rol.PERSONAL))
    }

    @Test
    fun nuevaInstanciaSobreElMismoArchivoLeeLoGuardado() {
        val guardada: Cuenta = cuenta(correo = "ana@correo.cl", rol = Rol.PERSONAL).copy(intentosFallidos = 1)
        repositorio.guardar(guardada)

        val otraInstancia: CuentaRepositoryPreferencias = CuentaRepositoryPreferencias(
            contexto.getSharedPreferences(ARCHIVO_PRUEBA, Context.MODE_PRIVATE)
        )

        assertEquals(guardada, otraInstancia.buscar("ana@correo.cl"))
        assertTrue(otraInstancia.existeCuentaCon(Rol.PERSONAL))
    }

    @Test
    fun jsonDanadoNoLanzaExcepcionYSeIgnora() {
        preferencias.edit()
            .putString(CuentaRepositoryPreferencias.PREFIJO_CLAVE + "ana@correo.cl", "{no es json")
            .commit()

        assertNull(repositorio.buscar("ana@correo.cl"))
        assertFalse(repositorio.existeCuentaCon(Rol.CLIENTE))
        assertFalse(repositorio.existeCuentaCon(Rol.PERSONAL))

        repositorio.guardar(cuenta(correo = "beto@correo.cl", rol = Rol.CLIENTE))

        assertTrue(repositorio.existeCuentaCon(Rol.CLIENTE))
    }

    private companion object {

        /** Archivo de preferencias exclusivo de esta prueba, para no tocar las cuentas de la app. */
        const val ARCHIVO_PRUEBA: String = "cuentas_prueba"
    }
}
