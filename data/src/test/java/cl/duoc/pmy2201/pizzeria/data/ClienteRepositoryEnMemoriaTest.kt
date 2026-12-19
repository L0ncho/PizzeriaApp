package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ClienteRepositoryEnMemoriaTest {

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123"
    )

    private val pedro: Cliente = Cliente(
        nombre = "Pedro Soto",
        telefono = "+56987654321",
        correo = "pedro@example.com",
        direccion = "Calle Falsa 456"
    )

    @Test
    fun empiezaSinClientes() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()

        val clientes: List<Cliente> = repositorio.clientes.value

        assertTrue(clientes.isEmpty())
    }

    @Test
    fun agregarUnClienteLoMuestraEnClientes() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()

        val agregado: Boolean = repositorio.agregar(ana)

        assertTrue(agregado)
        assertEquals(listOf(ana), repositorio.clientes.value)
    }

    @Test
    fun agregarUnClienteIgualRetornaFalseYNoLoDuplica() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        val anaConOtraDireccion: Cliente = Cliente(
            nombre = "ana pérez",
            telefono = "+56900000000",
            correo = "ANA@example.com",
            direccion = "Otra dirección 789"
        )
        repositorio.agregar(ana)

        val agregado: Boolean = repositorio.agregar(anaConOtraDireccion)

        assertFalse(agregado)
        assertEquals(listOf(ana), repositorio.clientes.value)
    }

    @Test
    fun mantieneElOrdenDeRegistro() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        repositorio.agregar(pedro)
        repositorio.agregar(ana)
        repositorio.agregar(pedro)

        val clientes: List<Cliente> = repositorio.clientes.value

        assertEquals(listOf(pedro, ana), clientes)
    }

    @Test
    fun reemplazarCambiaElClienteEnLaMismaPosicion() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        repositorio.agregar(ana)
        repositorio.agregar(pedro)
        val anaEditada: Cliente = Cliente(
            nombre = "Ana María Pérez",
            telefono = "+56911112222",
            correo = "ana@example.com",
            direccion = "Nueva dirección 321"
        )

        repositorio.reemplazar(anterior = ana, nuevo = anaEditada)

        val clientes: List<Cliente> = repositorio.clientes.value
        assertEquals(listOf(anaEditada, pedro), clientes)
        assertSame(anaEditada, clientes[0])
    }

    @Test
    fun reemplazarPorUnClienteIgualConOtraDireccionGuardaLaNuevaDireccion() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        repositorio.agregar(ana)
        repositorio.agregar(pedro)
        val anaConOtraDireccion: Cliente = Cliente(
            nombre = "Ana Pérez",
            telefono = "+56931717552",
            correo = "ana@example.com",
            direccion = "Nueva dirección 321"
        )

        repositorio.reemplazar(anterior = ana, nuevo = anaConOtraDireccion)

        val clientes: List<Cliente> = repositorio.clientes.value
        assertEquals(listOf(ana, pedro), clientes)
        assertSame(anaConOtraDireccion, clientes[0])
        assertEquals("Nueva dirección 321", clientes[0].direccion)
    }

    @Test
    fun reemplazarUnClienteQueNoExisteLanzaExcepcion() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        repositorio.agregar(pedro)

        assertFailsWith<IllegalArgumentException> { repositorio.reemplazar(anterior = ana, nuevo = ana) }
    }

    @Test
    fun eliminarQuitaElClienteYConservaElOrdenDeLosDemas() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        val luis: Cliente = Cliente(nombre = "Luis Rojas", telefono = "+56922223333", correo = null, direccion = "Los Olmos 12")
        repositorio.agregar(pedro)
        repositorio.agregar(ana)
        repositorio.agregar(luis)

        repositorio.eliminar(ana)

        assertEquals(listOf(pedro, luis), repositorio.clientes.value)
    }

    @Test
    fun eliminarUnClienteQueNoExisteLanzaExcepcion() {
        val repositorio: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()
        repositorio.agregar(pedro)

        assertFailsWith<IllegalArgumentException> { repositorio.eliminar(ana) }
    }
}
