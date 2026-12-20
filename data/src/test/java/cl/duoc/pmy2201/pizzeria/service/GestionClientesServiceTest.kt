package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.ClienteRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GestionClientesServiceTest {

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val clienteRepository: ClienteRepositoryEnMemoria = ClienteRepositoryEnMemoria()

    private val pedidoRepository: PedidoRepositoryEnMemoria = PedidoRepositoryEnMemoria(capacidad = 20)

    private val servicio: GestionClientesService = GestionClientesService(
        clienteRepository = clienteRepository,
        pedidoRepository = pedidoRepository
    )

    /** Datos válidos, con espacios de sobra, para comprobar que se guardan normalizados. */
    private val datosAna: DatosCliente = DatosCliente(
        nombre = "  Ana Pérez ",
        telefono = "9 3171 7552",
        correo = " ana@example.com ",
        direccion = " Av. Siempre Viva 123 ",
        preferencias = " Sin cebolla "
    )

    private val datosPedro: DatosCliente = DatosCliente(
        nombre = "Pedro Soto",
        telefono = "+56987654321",
        correo = "pedro@example.com",
        direccion = "Calle Falsa 456",
        preferencias = ""
    )

    private var siguienteIdPedido: Int = 1

    /** Crea un cliente con el servicio, comprobando que se guarde, y lo retorna. */
    private fun crearCliente(datos: DatosCliente): Cliente =
        assertIs<ResultadoCliente.Guardado>(servicio.crear(datos)).cliente

    /** Agrega al repositorio un pedido de [cliente] en el [estado] indicado y lo retorna. */
    private fun agregarPedido(cliente: Cliente, estado: EstadoPedido = EstadoPedido.RECEPCIONADO): Pedido {
        val pedido: Pedido = Pedido(
            idPedido = siguienteIdPedido++,
            cliente = cliente,
            items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
            notas = null,
            estado = estado
        )
        pedidoRepository.agregar(pedido)
        return pedido
    }

    @Test
    fun crearConDatosValidosGuardaElClienteNormalizado() {
        val resultado: ResultadoCliente = servicio.crear(datosAna)

        val cliente: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        assertEquals("Ana Pérez", cliente.nombre)
        assertEquals("+56931717552", cliente.telefono)
        assertEquals("ana@example.com", cliente.correo)
        assertEquals("Av. Siempre Viva 123", cliente.direccion)
        assertEquals("Sin cebolla", cliente.preferencias)
        assertEquals(listOf(cliente), clienteRepository.clientes.value)
    }

    @Test
    fun crearConNombreInvalidoRetornaInvalido() {
        val resultado: ResultadoCliente = servicio.crear(datosAna.copy(nombre = "Ana2"))

        assertEquals(ResultadoCliente.Invalido(campos = setOf(CampoCliente.NOMBRE)), resultado)
        assertTrue(clienteRepository.clientes.value.isEmpty())
    }

    @Test
    fun crearConTelefonoInvalidoRetornaInvalido() {
        val resultado: ResultadoCliente = servicio.crear(datosAna.copy(telefono = "12345"))

        assertEquals(ResultadoCliente.Invalido(campos = setOf(CampoCliente.TELEFONO)), resultado)
        assertTrue(clienteRepository.clientes.value.isEmpty())
    }

    @Test
    fun crearConCorreoInvalidoRetornaInvalido() {
        val resultado: ResultadoCliente = servicio.crear(datosAna.copy(correo = "ana@"))

        assertEquals(ResultadoCliente.Invalido(campos = setOf(CampoCliente.CORREO)), resultado)
        assertTrue(clienteRepository.clientes.value.isEmpty())
    }

    @Test
    fun crearConDireccionInvalidaRetornaInvalido() {
        val resultado: ResultadoCliente = servicio.crear(datosAna.copy(direccion = "123"))

        assertEquals(ResultadoCliente.Invalido(campos = setOf(CampoCliente.DIRECCION)), resultado)
        assertTrue(clienteRepository.clientes.value.isEmpty())
    }

    @Test
    fun crearConVariosCamposInvalidosLosRetornaTodos() {
        val datos: DatosCliente = DatosCliente(nombre = "", telefono = "", correo = "x", direccion = "", preferencias = "")

        val resultado: ResultadoCliente = servicio.crear(datos)

        assertEquals(ResultadoCliente.Invalido(campos = CampoCliente.entries.toSet()), resultado)
    }

    @Test
    fun crearSinCorreoNiPreferenciasGuardaElCliente() {
        val resultado: ResultadoCliente = servicio.crear(datosAna.copy(correo = "  ", preferencias = ""))

        val cliente: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        assertNull(cliente.correo)
        assertEquals("", cliente.preferencias)
    }

    @Test
    fun crearUnClienteIgualAUnoExistenteRetornaDuplicado() {
        val ana: Cliente = crearCliente(datosAna)

        val resultado: ResultadoCliente = servicio.crear(datosAna.copy(nombre = "ANA PÉREZ", telefono = "+56900000000"))

        assertEquals(ResultadoCliente.Duplicado, resultado)
        assertEquals(listOf(ana), clienteRepository.clientes.value)
    }

    @Test
    fun editarConDatosValidosReemplazaAlCliente() {
        val ana: Cliente = crearCliente(datosAna)
        val pedro: Cliente = crearCliente(datosPedro)

        val resultado: ResultadoCliente = servicio.editar(
            anterior = ana,
            datos = datosAna.copy(telefono = "+56911112222", direccion = "Nueva dirección 321", preferencias = "Extra queso")
        )

        val editada: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        assertEquals("+56911112222", editada.telefono)
        assertEquals("Nueva dirección 321", editada.direccion)
        assertEquals("Extra queso", editada.preferencias)
        assertEquals(listOf(editada, pedro), clienteRepository.clientes.value)
        assertSame(editada, clienteRepository.clientes.value[0])
    }

    @Test
    fun editarConservaElCorreoDelClienteAnterior() {
        val ana: Cliente = crearCliente(datosAna)

        val resultado: ResultadoCliente = servicio.editar(anterior = ana, datos = datosAna.copy(correo = "otro@example.com"))

        val editada: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        assertEquals("ana@example.com", editada.correo)
    }

    @Test
    fun editarUnClienteSinCorreoConCorreoVacioLoDejaSinCorreo() {
        val luis: Cliente = crearCliente(datosPedro.copy(nombre = "Luis Rojas", correo = ""))

        val resultado: ResultadoCliente =
            servicio.editar(anterior = luis, datos = datosPedro.copy(nombre = "Luis Rojas", correo = "  "))

        val editado: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        assertNull(editado.correo)
    }

    @Test
    fun editarUnClienteSinCorreoLeAgregaElCorreoYSusPedidosQuedanConEseCorreo() {
        val luis: Cliente = crearCliente(datosPedro.copy(nombre = "Luis Rojas", correo = ""))
        agregarPedido(cliente = luis, estado = EstadoPedido.RECEPCIONADO)
        agregarPedido(cliente = luis, estado = EstadoPedido.ENTREGADO)

        val resultado: ResultadoCliente = servicio.editar(
            anterior = luis,
            datos = datosPedro.copy(nombre = "Luis Rojas", correo = " luis@example.com ")
        )

        val editado: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        assertEquals("luis@example.com", editado.correo)
        assertEquals(listOf(editado), clienteRepository.clientes.value)
        val pedidosEditado: List<Pedido> = servicio.pedidosDe(editado)
        assertEquals(listOf(1, 2), pedidosEditado.map { pedido: Pedido -> pedido.idPedido })
        assertTrue(pedidosEditado.all { pedido: Pedido -> pedido.cliente.correo == "luis@example.com" })
        assertTrue(servicio.pedidosDe(luis).isEmpty())
    }

    @Test
    fun editarUnClienteSinCorreoConCorreoInvalidoRetornaInvalidoYNoCambiaNada() {
        val luis: Cliente = crearCliente(datosPedro.copy(nombre = "Luis Rojas", correo = ""))
        val pedido: Pedido = agregarPedido(cliente = luis)

        val resultado: ResultadoCliente =
            servicio.editar(anterior = luis, datos = datosPedro.copy(nombre = "Luis Rojas", correo = "luis@"))

        assertEquals(ResultadoCliente.Invalido(campos = setOf(CampoCliente.CORREO)), resultado)
        assertSame(luis, clienteRepository.clientes.value.single())
        assertSame(pedido, pedidoRepository.pedidos.value.single())
    }

    @Test
    fun editarUnClienteSinCorreoQuedandoIgualAOtroConCorreoRetornaDuplicado() {
        val conCorreo: Cliente = crearCliente(
            datosPedro.copy(nombre = "Luis Rojas", telefono = "+56922223333", correo = "luis@example.com")
        )
        val sinCorreo: Cliente = crearCliente(
            datosPedro.copy(nombre = "Luis Rojas", telefono = "+56944445555", correo = "")
        )

        val resultado: ResultadoCliente = servicio.editar(
            anterior = sinCorreo,
            datos = datosPedro.copy(nombre = "Luis Rojas", telefono = "+56944445555", correo = "LUIS@example.com")
        )

        assertEquals(ResultadoCliente.Duplicado, resultado)
        assertEquals(listOf(conCorreo, sinCorreo), clienteRepository.clientes.value)
        assertSame(sinCorreo, clienteRepository.clientes.value[1])
        assertNull(clienteRepository.clientes.value[1].correo)
    }

    @Test
    fun editarQuedandoIgualAOtroClienteRetornaDuplicado() {
        val luis: Cliente = crearCliente(datosPedro.copy(nombre = "Luis Rojas", telefono = "+56922223333", correo = ""))
        val marta: Cliente = crearCliente(datosPedro.copy(nombre = "Marta Díaz", telefono = "+56944445555", correo = ""))

        val resultado: ResultadoCliente = servicio.editar(
            anterior = marta,
            datos = datosPedro.copy(nombre = "Luis Rojas", telefono = "9 2222 3333", correo = "")
        )

        assertEquals(ResultadoCliente.Duplicado, resultado)
        assertEquals(listOf(luis, marta), clienteRepository.clientes.value)
        assertSame(marta, clienteRepository.clientes.value[1])
    }

    @Test
    fun editarPasaLosPedidosDelClienteAlClienteEditado() {
        val ana: Cliente = crearCliente(datosAna)
        val pedro: Cliente = crearCliente(datosPedro)
        agregarPedido(cliente = ana, estado = EstadoPedido.RECEPCIONADO)
        val pedidoPedro: Pedido = agregarPedido(cliente = pedro)
        agregarPedido(cliente = ana, estado = EstadoPedido.ENTREGADO)

        val resultado: ResultadoCliente = servicio.editar(anterior = ana, datos = datosAna.copy(nombre = "Ana María Pérez"))

        val editada: Cliente = assertIs<ResultadoCliente.Guardado>(resultado).cliente
        val pedidosEditada: List<Pedido> = servicio.pedidosDe(editada)
        assertEquals(listOf(1, 3), pedidosEditada.map { pedido: Pedido -> pedido.idPedido })
        assertTrue(pedidosEditada.all { pedido: Pedido -> pedido.cliente === editada })
        assertEquals(
            listOf(EstadoPedido.RECEPCIONADO, EstadoPedido.ENTREGADO),
            pedidosEditada.map { pedido: Pedido -> pedido.estado }
        )
        assertTrue(servicio.pedidosDe(ana).isEmpty())
        assertSame(pedidoPedro, pedidoRepository.pedidos.value[1])
    }

    @Test
    fun editarConDatosInvalidosNoCambiaNada() {
        val ana: Cliente = crearCliente(datosAna)

        val resultado: ResultadoCliente = servicio.editar(anterior = ana, datos = datosAna.copy(nombre = ""))

        assertEquals(ResultadoCliente.Invalido(campos = setOf(CampoCliente.NOMBRE)), resultado)
        assertSame(ana, clienteRepository.clientes.value.single())
    }

    @Test
    fun eliminarConPedidoEnCursoNoEliminaAlCliente() {
        val estadosEnCurso: List<EstadoPedido> =
            listOf(EstadoPedido.RECEPCIONADO, EstadoPedido.EN_PREPARACION, EstadoPedido.EN_CAMINO)

        estadosEnCurso.forEachIndexed { indice: Int, estado: EstadoPedido ->
            val cliente: Cliente = crearCliente(datosPedro.copy(telefono = "+5692222333$indice", correo = ""))
            agregarPedido(cliente = cliente, estado = EstadoPedido.ENTREGADO)
            agregarPedido(cliente = cliente, estado = estado)

            val resultado: ResultadoEliminacion = servicio.eliminar(cliente)

            assertEquals(ResultadoEliminacion.ConPedidosEnCurso, resultado, "Estado $estado")
            assertTrue(cliente in clienteRepository.clientes.value, "Estado $estado")
        }
    }

    @Test
    fun eliminarConPedidosTerminadosEliminaYConservaLosPedidos() {
        val ana: Cliente = crearCliente(datosAna)
        val pedro: Cliente = crearCliente(datosPedro)
        val pedidos: List<Pedido> = listOf(
            agregarPedido(cliente = ana, estado = EstadoPedido.ENTREGADO),
            agregarPedido(cliente = ana, estado = EstadoPedido.CANCELADO_EN_RECEPCION),
            agregarPedido(cliente = ana, estado = EstadoPedido.CANCELADO_EN_PREPARACION)
        )

        val resultado: ResultadoEliminacion = servicio.eliminar(ana)

        assertEquals(ResultadoEliminacion.Eliminado, resultado)
        assertEquals(listOf(pedro), clienteRepository.clientes.value)
        assertEquals(pedidos, pedidoRepository.pedidos.value)
    }

    @Test
    fun eliminarSinPedidosEliminaAlCliente() {
        val ana: Cliente = crearCliente(datosAna)

        val resultado: ResultadoEliminacion = servicio.eliminar(ana)

        assertEquals(ResultadoEliminacion.Eliminado, resultado)
        assertTrue(clienteRepository.clientes.value.isEmpty())
    }

    @Test
    fun esFrecuenteConDosPedidos() {
        val ana: Cliente = crearCliente(datosAna)
        agregarPedido(cliente = ana)
        agregarPedido(cliente = ana, estado = EstadoPedido.CANCELADO_EN_RECEPCION)

        assertTrue(servicio.esFrecuente(ana))
    }

    @Test
    fun noEsFrecuenteConUnPedido() {
        val ana: Cliente = crearCliente(datosAna)
        val pedro: Cliente = crearCliente(datosPedro)
        agregarPedido(cliente = ana)
        agregarPedido(cliente = pedro)

        assertFalse(servicio.esFrecuente(ana))
    }

    /** Registra a Pedro, Ana y Beatriz, en ese orden, y los retorna en el mismo orden. */
    private fun registrarTresClientes(): List<Cliente> = listOf(
        crearCliente(datosPedro),
        crearCliente(datosAna),
        crearCliente(datosPedro.copy(nombre = "Beatriz Soto", telefono = "+56922223333", correo = "beatriz@example.com"))
    )

    @Test
    fun listarBuscaPorNombreSinDistinguirMayusculasNiEspacios() {
        val ana: Cliente = registrarTresClientes()[1]

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "  ana pér EZ", filtro = FiltroClientes.TODOS, orden = OrdenClientes.RECIENTES)

        assertEquals(listOf(ana), encontrados)
    }

    @Test
    fun listarBuscaPorTelefono() {
        val pedro: Cliente = registrarTresClientes()[0]

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "8765 4321", filtro = FiltroClientes.TODOS, orden = OrdenClientes.NOMBRE)

        assertEquals(listOf(pedro), encontrados)
    }

    @Test
    fun listarBuscaPorCorreo() {
        val beatriz: Cliente = registrarTresClientes()[2]

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "BEATRIZ@example", filtro = FiltroClientes.TODOS, orden = OrdenClientes.NOMBRE)

        assertEquals(listOf(beatriz), encontrados)
    }

    @Test
    fun listarIgnoraLasTildes() {
        registrarTresClientes()
        val maria: Cliente = crearCliente(datosPedro.copy(nombre = "María Núñez", telefono = "+56944445555", correo = ""))

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "Maria Nuñez", filtro = FiltroClientes.TODOS, orden = OrdenClientes.NOMBRE)

        assertEquals(listOf(maria), encontrados)
    }

    @Test
    fun listarConBusquedaVaciaRetornaTodos() {
        val clientes: List<Cliente> = registrarTresClientes()

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "  ", filtro = FiltroClientes.TODOS, orden = OrdenClientes.RECIENTES)

        assertEquals(clientes.reversed(), encontrados)
    }

    @Test
    fun listarFiltraFrecuentes() {
        val clientes: List<Cliente> = registrarTresClientes()
        val pedro: Cliente = clientes[0]
        val ana: Cliente = clientes[1]
        agregarPedido(cliente = ana)
        agregarPedido(cliente = ana)
        agregarPedido(cliente = pedro)

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "", filtro = FiltroClientes.FRECUENTES, orden = OrdenClientes.NOMBRE)

        assertEquals(listOf(ana), encontrados)
    }

    @Test
    fun listarOrdenaPorNombre() {
        val (pedro: Cliente, ana: Cliente, beatriz: Cliente) = registrarTresClientes()

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "", filtro = FiltroClientes.TODOS, orden = OrdenClientes.NOMBRE)

        assertEquals(listOf(ana, beatriz, pedro), encontrados)
    }

    @Test
    fun listarOrdenaPorRecientes() {
        val (pedro: Cliente, ana: Cliente, beatriz: Cliente) = registrarTresClientes()

        val encontrados: List<Cliente> =
            servicio.listar(busqueda = "", filtro = FiltroClientes.TODOS, orden = OrdenClientes.RECIENTES)

        assertEquals(listOf(beatriz, ana, pedro), encontrados)
    }
}
