package cl.duoc.pmy2201.pizzeria.data

import cl.duoc.pmy2201.pizzeria.model.Cliente
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
