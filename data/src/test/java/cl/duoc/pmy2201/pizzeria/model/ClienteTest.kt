package cl.duoc.pmy2201.pizzeria.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ClienteTest {

    private fun crearCliente(
        nombre: String = "Ana Pérez",
        correo: String? = "ana@example.com",
        telefono: String = "+56931717552",
        direccion: String = "Av. Siempre Viva 123"
    ): Cliente = Cliente(nombre = nombre, telefono = telefono, correo = correo, direccion = direccion)

    @Test
    fun mismoNombreYCorreoConDistintaMayusculaSonIgualesYTienenMismoHash() {
        val original: Cliente = crearCliente(nombre = "Ana Pérez", correo = "ana@example.com")
        val variante: Cliente = crearCliente(nombre = "  ANA PÉREZ ", correo = "ANA@Example.com")

        assertEquals(original, variante)
        assertEquals(original.hashCode(), variante.hashCode())
    }

    @Test
    fun distintoCorreoNoSonIguales() {
        val original: Cliente = crearCliente(correo = "ana@example.com")
        val otroCorreo: Cliente = crearCliente(correo = "ana.perez@example.com")

        assertNotEquals(original, otroCorreo)
    }

    @Test
    fun distintaDireccionYTelefonoSonIguales() {
        val original: Cliente = crearCliente(telefono = "+56931717552", direccion = "Av. Siempre Viva 123")
        val otrosDatos: Cliente = crearCliente(telefono = "+56223456789", direccion = "Calle Falsa 456")

        assertEquals(original, otrosDatos)
    }

    @Test
    fun setConDosClientesIgualesQuedaConUnSoloElemento() {
        val clientes: Set<Cliente> = setOf(
            crearCliente(nombre = "Ana Pérez"),
            crearCliente(nombre = "ana pérez")
        )

        assertEquals(1, clientes.size)
    }

    @Test
    fun sinCorreoMismoNombreYMismoTelefonoEscritoDistintoSonIgualesYTienenMismoHash() {
        val original: Cliente = crearCliente(correo = null, telefono = "+56931717552")
        val variante: Cliente = crearCliente(correo = null, telefono = "+56 9 3171 7552")

        assertEquals(original, variante)
        assertEquals(original.hashCode(), variante.hashCode())
    }

    @Test
    fun sinCorreoMismoNombreYDistintoTelefonoNoSonIguales() {
        val original: Cliente = crearCliente(correo = null, telefono = "+56931717552")
        val otroTelefono: Cliente = crearCliente(correo = null, telefono = "+56223456789")

        assertNotEquals(original, otroTelefono)
    }

    @Test
    fun conCorreoYSinCorreoConMismoNombreYTelefonoNoSonIguales() {
        val conCorreo: Cliente = crearCliente(correo = "ana@example.com", telefono = "+56931717552")
        val sinCorreo: Cliente = crearCliente(correo = null, telefono = "+56931717552")

        assertNotEquals(conCorreo, sinCorreo)
    }

    @Test
    fun setConDosClientesSinCorreoYDistintoTelefonoQuedaConDosElementos() {
        val clientes: Set<Cliente> = setOf(
            crearCliente(correo = null, telefono = "+56931717552"),
            crearCliente(correo = null, telefono = "+56223456789")
        )

        assertEquals(2, clientes.size)
    }

    @Test
    fun desestructuracionEntregaNombreCorreoYTelefono() {
        val cliente: Cliente = crearCliente(nombre = "Ana Pérez", correo = "ana@example.com", telefono = "+56931717552")

        val (nombre: String, correo: String?, telefono: String) = cliente

        assertEquals("Ana Pérez", nombre)
        assertEquals("ana@example.com", correo)
        assertEquals("+56931717552", telefono)
    }

    @Test
    fun preferenciasPorDefectoVaciasYNoInfluyenEnLaIgualdad() {
        val sinPreferencias: Cliente = crearCliente()
        val conPreferencias: Cliente = Cliente(
            nombre = "Ana Pérez",
            telefono = "+56931717552",
            correo = "ana@example.com",
            direccion = "Av. Siempre Viva 123",
            preferencias = "Sin cebolla"
        )

        assertEquals("", sinPreferencias.preferencias)
        assertEquals(sinPreferencias, conPreferencias)
        assertEquals(sinPreferencias.hashCode(), conPreferencias.hashCode())
    }
}
