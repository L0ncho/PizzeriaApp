package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.data.PedidoRepository
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryQueFallaFalso
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryFalso
import cl.duoc.pmy2201.pizzeria.model.CambioEstado
import cl.duoc.pmy2201.pizzeria.model.Cliente
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.ItemPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.PizzaClasica
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PedidoServiceTest {

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val cliente: Cliente = Cliente(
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

    private val itemsDeUnaPizza: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = 1))

    /** Stock suficiente para más de 101 pedidos de una pizza Pepperoni. */
    private val inventario: MutableMap<String, Int> = mutableMapOf(
        "Masa" to 200,
        "Pepperoni" to 20000
    )

    /** Diego (2.0 km) es el disponible más cercano: Camila está más cerca, pero no está disponible. */
    private val repartidorRepository: RepartidorRepositoryFalso = RepartidorRepositoryFalso(
        listOf(
            Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = true, distanciaKm = 3.5),
            Repartidor(id = 2, nombre = "Camila Fuentes", telefono = "+56922222222", disponible = false, distanciaKm = 1.2),
            Repartidor(id = 3, nombre = "Diego Soto", telefono = "+56933333333", disponible = true, distanciaKm = 2.0)
        )
    )

    private val pedidoRepository: PedidoRepositoryEnMemoria =
        PedidoRepositoryEnMemoria(capacidad = PedidoService.CAPACIDAD_PEDIDOS_DIA)

    /** Hora que entrega el reloj del servicio; cada prueba la cambia para fijar el momento de cada cambio. */
    private var ahora: Long = 1000L

    /**
     * Crea el servicio con el reloj [ahora] y, por defecto, un inventario sobre [inventario], [repartidorRepository]
     * y [pedidoRepository].
     */
    private fun crearServicio(
        repartidores: RepartidorRepositoryFalso = repartidorRepository,
        inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(inventario),
        pedidos: PedidoRepository = pedidoRepository
    ): PedidoService = PedidoService(
        inventarioService = InventarioService(inventarioRepository),
        asignacionRepartidorService = AsignacionRepartidorService(repartidores),
        pedidoRepository = pedidos,
        reloj = { ahora }
    )

    private fun registrarPedidos(servicio: PedidoService, cantidad: Int) {
        repeat(cantidad) { registrarPedido(servicio) }
    }

    private fun registrarPedido(servicio: PedidoService): Pedido {
        val resultado: ResultadoRegistro = servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)
        return assertIs<ResultadoRegistro.Registrado>(resultado).pedido
    }

    /** Avanza [veces] el pedido [idPedido], comprobando que cada avance se aplique, y retorna el último pedido. */
    private fun avanzar(servicio: PedidoService, idPedido: Int, veces: Int): Pedido =
        (1..veces).map { _: Int ->
            assertIs<ResultadoCambioEstado.Actualizado>(servicio.avanzarEstado(idPedido)).pedido
        }.last()

    /** Registra un pedido y lo deja en el [estado] indicado usando solo el servicio. */
    private fun registrarPedidoEnEstado(servicio: PedidoService, estado: EstadoPedido): Pedido {
        val pedido: Pedido = registrarPedido(servicio)
        return when (estado) {
            EstadoPedido.RECEPCIONADO -> pedido
            EstadoPedido.EN_PREPARACION -> avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 1)
            EstadoPedido.EN_CAMINO -> avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 2)
            EstadoPedido.ENTREGADO -> avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 3)
            EstadoPedido.CANCELADO_EN_RECEPCION ->
                assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(pedido.idPedido)).pedido
            EstadoPedido.CANCELADO_EN_PREPARACION -> {
                avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 1)
                assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(pedido.idPedido)).pedido
            }
        }
    }

    @Test
    fun conNoventaYNuevePedidosElPedidoCienQuedaRegistrado() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 99)

        val resultado: ResultadoRegistro = servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)

        val registrado: ResultadoRegistro.Registrado = assertIs<ResultadoRegistro.Registrado>(resultado)
        assertEquals(100, registrado.pedido.idPedido)
        assertEquals(100, servicio.pedidosDelDia().size)
    }

    @Test
    fun conCienPedidosElPedidoCientoUnoRetornaSinCapacidad() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 100)

        val resultado: ResultadoRegistro = servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)

        assertSame(ResultadoRegistro.SinCapacidad, resultado)
    }

    @Test
    fun pedidoCientoUnoSinCapacidadNoSeAgregaALosPedidosDelDia() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 100)

        servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)

        val pedidos: Array<Pedido> = servicio.pedidosDelDia()
        assertEquals(100, pedidos.size)
        assertEquals((1..100).toList(), pedidos.map { pedido: Pedido -> pedido.idPedido })
    }

    @Test
    fun pedidoCientoUnoSinCapacidadNoDescuentaIngredientes() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 100)
        val inventarioAntes: Map<String, Int> = inventario.toMap()

        servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)

        assertEquals(inventarioAntes, inventario.toMap())
    }

    @Test
    fun pizzaConCantidadMayorQueElMaximoLanzaExcepcionSinModificarNada() {
        val servicio: PedidoService = crearServicio()
        val inventarioAntes: Map<String, Int> = inventario.toMap()
        val items: List<ItemPedido> = listOf(ItemPedido(producto = pepperoni, cantidad = RANGO_CANTIDAD_PIZZAS.last + 1))

        assertFailsWith<IllegalArgumentException> {
            servicio.registrarPedido(cliente = cliente, items = items, notas = null)
        }

        assertEquals(inventarioAntes, inventario.toMap())
        assertTrue(servicio.pedidosDelDia().isEmpty())
    }

    @Test
    fun totalDePizzasMayorQueElMaximoLanzaExcepcionSinModificarNada() {
        val servicio: PedidoService = crearServicio()
        val inventarioAntes: Map<String, Int> = inventario.toMap()
        val items: List<ItemPedido> = listOf(
            ItemPedido(producto = pepperoni, cantidad = 60),
            ItemPedido(producto = pepperoni, cantidad = 41)
        )

        assertFailsWith<IllegalArgumentException> {
            servicio.registrarPedido(cliente = cliente, items = items, notas = null)
        }

        assertEquals(inventarioAntes, inventario.toMap())
        assertTrue(servicio.pedidosDelDia().isEmpty())
    }

    @Test
    fun registrarDejaElPedidoEnRecepcionadoSinRepartidorYNoCambiaLosRepartidores() {
        val servicio: PedidoService = crearServicio()
        val repartidoresAntes: List<Repartidor> = repartidorRepository.repartidores.value

        val pedido: Pedido = registrarPedido(servicio)

        assertEquals(EstadoPedido.RECEPCIONADO, pedido.estado)
        assertNull(pedido.repartidor)
        assertSame(repartidoresAntes, repartidorRepository.repartidores.value)
        assertEquals(
            listOf(true, false, true),
            repartidorRepository.repartidores.value.map { repartidor: Repartidor -> repartidor.disponible }
        )
    }

    @Test
    fun avanzarDeRecepcionadoAEnPreparacionNoAsignaRepartidor() {
        val servicio: PedidoService = crearServicio()
        val pedido: Pedido = registrarPedido(servicio)
        val repartidoresAntes: List<Repartidor> = repartidorRepository.repartidores.value

        val resultado: ResultadoCambioEstado = servicio.avanzarEstado(pedido.idPedido)

        val actualizado: Pedido = assertIs<ResultadoCambioEstado.Actualizado>(resultado).pedido
        assertEquals(EstadoPedido.EN_PREPARACION, actualizado.estado)
        assertNull(actualizado.repartidor)
        assertSame(actualizado, servicio.buscarPorId(pedido.idPedido))
        assertSame(repartidoresAntes, repartidorRepository.repartidores.value)
    }

    @Test
    fun avanzarDeEnPreparacionAEnCaminoAsignaAlDisponibleMasCercanoYQuedaNoDisponible() {
        val servicio: PedidoService = crearServicio()
        val pedido: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_PREPARACION)

        val resultado: ResultadoCambioEstado = servicio.avanzarEstado(pedido.idPedido)

        val actualizado: Pedido = assertIs<ResultadoCambioEstado.Actualizado>(resultado).pedido
        assertEquals(EstadoPedido.EN_CAMINO, actualizado.estado)
        assertEquals(3, actualizado.repartidor?.id)
        assertSame(actualizado, servicio.buscarPorId(pedido.idPedido))
        assertEquals(
            listOf(true, false, false),
            repartidorRepository.repartidores.value.map { repartidor: Repartidor -> repartidor.disponible }
        )
    }

    @Test
    fun avanzarAEnCaminoSinRepartidoresDisponiblesRetornaSinRepartidorSinCambiarNada() {
        val sinDisponibles: RepartidorRepositoryFalso = RepartidorRepositoryFalso(
            listOf(
                Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = false, distanciaKm = 3.5)
            )
        )
        val servicio: PedidoService = crearServicio(repartidores = sinDisponibles)
        val pedido: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_PREPARACION)
        val pedidosAntes: List<Pedido> = pedidoRepository.pedidos.value
        val repartidoresAntes: List<Repartidor> = sinDisponibles.repartidores.value

        val resultado: ResultadoCambioEstado = servicio.avanzarEstado(pedido.idPedido)

        assertSame(ResultadoCambioEstado.SinRepartidor, resultado)
        assertSame(pedidosAntes, pedidoRepository.pedidos.value)
        assertSame(repartidoresAntes, sinDisponibles.repartidores.value)
        assertEquals(EstadoPedido.EN_PREPARACION, servicio.buscarPorId(pedido.idPedido)?.estado)
        assertNull(servicio.buscarPorId(pedido.idPedido)?.repartidor)
    }

    @Test
    fun avanzarDeEnCaminoAEntregadoLiberaAlRepartidorYElPedidoLoConserva() {
        val servicio: PedidoService = crearServicio()
        val pedido: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_CAMINO)

        val resultado: ResultadoCambioEstado = servicio.avanzarEstado(pedido.idPedido)

        val actualizado: Pedido = assertIs<ResultadoCambioEstado.Actualizado>(resultado).pedido
        assertEquals(EstadoPedido.ENTREGADO, actualizado.estado)
        assertEquals(3, actualizado.repartidor?.id)
        assertSame(actualizado, servicio.buscarPorId(pedido.idPedido))
        assertEquals(
            listOf(true, false, true),
            repartidorRepository.repartidores.value.map { repartidor: Repartidor -> repartidor.disponible }
        )
    }

    @Test
    fun avanzarPedidoEntregadoOCanceladoRetornaNoPermitido() {
        val servicio: PedidoService = crearServicio()
        val finales: List<Pedido> = listOf(
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.ENTREGADO),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_RECEPCION),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_PREPARACION)
        )
        val pedidosAntes: List<Pedido> = pedidoRepository.pedidos.value
        val repartidoresAntes: List<Repartidor> = repartidorRepository.repartidores.value

        finales.forEach { pedido: Pedido ->
            assertSame(ResultadoCambioEstado.NoPermitido, servicio.avanzarEstado(pedido.idPedido), "Estado ${pedido.estado}")
        }
        assertSame(pedidosAntes, pedidoRepository.pedidos.value)
        assertSame(repartidoresAntes, repartidorRepository.repartidores.value)
    }

    @Test
    fun avanzarConIdInexistenteRetornaNoEncontrado() {
        val servicio: PedidoService = crearServicio()
        registrarPedido(servicio)

        val resultado: ResultadoCambioEstado = servicio.avanzarEstado(99)

        assertSame(ResultadoCambioEstado.NoEncontrado, resultado)
    }

    @Test
    fun cadaAvanceDeEstadoPublicaUnaListaNueva() {
        val servicio: PedidoService = crearServicio()
        val pedido: Pedido = registrarPedido(servicio)

        repeat(3) {
            val listaAnterior: List<Pedido> = pedidoRepository.pedidos.value
            assertIs<ResultadoCambioEstado.Actualizado>(servicio.avanzarEstado(pedido.idPedido))
            assertNotSame(listaAnterior, pedidoRepository.pedidos.value)
        }
    }

    @Test
    fun cancelarEnRecepcionadoDevuelveLosIngredientes() {
        val servicio: PedidoService = crearServicio()
        val inventarioAntesDeRegistrar: Map<String, Int> = inventario.toMap()
        val pedido: Pedido = registrarPedido(servicio)
        val listaAnterior: List<Pedido> = pedidoRepository.pedidos.value

        val resultado: ResultadoCambioEstado = servicio.cancelar(pedido.idPedido)

        val cancelado: Pedido = assertIs<ResultadoCambioEstado.Actualizado>(resultado).pedido
        assertEquals(EstadoPedido.CANCELADO_EN_RECEPCION, cancelado.estado)
        assertSame(cancelado, servicio.buscarPorId(pedido.idPedido))
        assertNotSame(listaAnterior, pedidoRepository.pedidos.value)
        assertEquals(inventarioAntesDeRegistrar, inventario.toMap())
    }

    @Test
    fun cancelarEnPreparacionNoDevuelveLosIngredientes() {
        val servicio: PedidoService = crearServicio()
        val pedido: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_PREPARACION)
        val inventarioAntesDeCancelar: Map<String, Int> = inventario.toMap()

        val resultado: ResultadoCambioEstado = servicio.cancelar(pedido.idPedido)

        val cancelado: Pedido = assertIs<ResultadoCambioEstado.Actualizado>(resultado).pedido
        assertEquals(EstadoPedido.CANCELADO_EN_PREPARACION, cancelado.estado)
        assertSame(cancelado, servicio.buscarPorId(pedido.idPedido))
        assertEquals(inventarioAntesDeCancelar, inventario.toMap())
    }

    @Test
    fun cancelarEnCaminoEntregadoOCanceladoRetornaNoPermitidoSinCambiarNada() {
        val servicio: PedidoService = crearServicio()
        val noCancelables: List<Pedido> = listOf(
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_CAMINO),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.ENTREGADO),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_RECEPCION),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_PREPARACION)
        )
        val pedidosAntes: List<Pedido> = pedidoRepository.pedidos.value
        val repartidoresAntes: List<Repartidor> = repartidorRepository.repartidores.value
        val inventarioAntes: Map<String, Int> = inventario.toMap()

        noCancelables.forEach { pedido: Pedido ->
            assertSame(ResultadoCambioEstado.NoPermitido, servicio.cancelar(pedido.idPedido), "Estado ${pedido.estado}")
        }
        assertSame(pedidosAntes, pedidoRepository.pedidos.value)
        assertSame(repartidoresAntes, repartidorRepository.repartidores.value)
        assertEquals(inventarioAntes, inventario.toMap())
    }

    @Test
    fun cancelarConFalloAlGuardarNoCambiaElInventarioNiElPedido() {
        val servicio: PedidoService = crearServicio(pedidos = PedidoRepositoryQueFallaFalso())
        val pedido: Pedido = registrarPedido(servicio)
        val inventarioAntesDeCancelar: Map<String, Int> = inventario.toMap()

        assertFailsWith<IllegalStateException> { servicio.cancelar(pedido.idPedido) }

        assertEquals(inventarioAntesDeCancelar, inventario.toMap())
        assertEquals(EstadoPedido.RECEPCIONADO, servicio.buscarPorId(pedido.idPedido)?.estado)
    }

    @Test
    fun cancelarSiNoSePuedenDevolverLosIngredientesDejaElPedidoSinCancelar() {
        val inventarioRepository: InventarioRepositoryFalso = InventarioRepositoryFalso(inventario)
        val servicio: PedidoService = crearServicio(inventarioRepository = inventarioRepository)
        val pedido: Pedido = registrarPedido(servicio)
        inventarioRepository.actualizar(mapOf("Pepperoni" to Int.MAX_VALUE))
        val inventarioAntesDeCancelar: Map<String, Int> = inventario.toMap()

        assertFailsWith<ArithmeticException> { servicio.cancelar(pedido.idPedido) }

        assertSame(pedido, servicio.buscarPorId(pedido.idPedido))
        assertEquals(inventarioAntesDeCancelar, inventario.toMap())
    }

    @Test
    fun cancelarConIdInexistenteRetornaNoEncontrado() {
        val servicio: PedidoService = crearServicio()
        registrarPedido(servicio)

        val resultado: ResultadoCambioEstado = servicio.cancelar(99)

        assertSame(ResultadoCambioEstado.NoEncontrado, resultado)
    }

    @Test
    fun conCienPedidosCancelarUnoNoPermiteRegistrarElCientoUno() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 100)
        assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(1))

        val resultado: ResultadoRegistro = servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)

        assertSame(ResultadoRegistro.SinCapacidad, resultado)
        assertEquals(100, servicio.pedidosDelDia().size)
    }

    @Test
    fun pedidoEnRepartoDeDevuelveElPedidoEnCaminoDeEseRepartidor() {
        val servicio: PedidoService = crearServicio()
        registrarPedido(servicio)
        val enCamino: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_CAMINO)

        val pedido: Pedido? = servicio.pedidoEnRepartoDe(idRepartidor = 3)

        assertSame(enCamino, pedido)
    }

    @Test
    fun pedidoEnRepartoDeDevuelveNullSiElRepartidorNoLlevaNinguno() {
        val servicio: PedidoService = crearServicio()
        registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_CAMINO)

        assertNull(servicio.pedidoEnRepartoDe(idRepartidor = 1))
        assertNull(servicio.pedidoEnRepartoDe(idRepartidor = 2))
    }

    @Test
    fun pedidoEnRepartoDeDevuelveNullDespuesDeEntregarlo() {
        val servicio: PedidoService = crearServicio()
        val entregado: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.ENTREGADO)
        assertEquals(3, entregado.repartidor?.id)

        val pedido: Pedido? = servicio.pedidoEnRepartoDe(idRepartidor = 3)

        assertNull(pedido)
    }

    @Test
    fun historialRegistraCadaCambioHastaEntregadoConSuMomento() {
        val servicio: PedidoService = crearServicio()
        ahora = 1000L
        val pedido: Pedido = registrarPedido(servicio)
        ahora = 2000L
        avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 1)
        ahora = 3000L
        avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 1)
        ahora = 4000L

        val entregado: Pedido = avanzar(servicio = servicio, idPedido = pedido.idPedido, veces = 1)

        val esperado: List<CambioEstado> = listOf(
            CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 1000L),
            CambioEstado(estado = EstadoPedido.EN_PREPARACION, momento = 2000L),
            CambioEstado(estado = EstadoPedido.EN_CAMINO, momento = 3000L),
            CambioEstado(estado = EstadoPedido.ENTREGADO, momento = 4000L)
        )
        assertEquals(esperado, entregado.historial)
        assertEquals(esperado, servicio.buscarPorId(pedido.idPedido)?.historial)
    }

    @Test
    fun historialRegistraLaCancelacionEnRecepcionYEnPreparacion() {
        val servicio: PedidoService = crearServicio()
        ahora = 1000L
        val enRecepcion: Pedido = registrarPedido(servicio)
        val enPreparacion: Pedido = registrarPedido(servicio)
        ahora = 2000L
        avanzar(servicio = servicio, idPedido = enPreparacion.idPedido, veces = 1)
        ahora = 3000L

        val canceladoEnRecepcion: Pedido =
            assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(enRecepcion.idPedido)).pedido
        val canceladoEnPreparacion: Pedido =
            assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(enPreparacion.idPedido)).pedido

        assertEquals(
            listOf(
                CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 1000L),
                CambioEstado(estado = EstadoPedido.CANCELADO_EN_RECEPCION, momento = 3000L)
            ),
            canceladoEnRecepcion.historial
        )
        assertEquals(
            listOf(
                CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 1000L),
                CambioEstado(estado = EstadoPedido.EN_PREPARACION, momento = 2000L),
                CambioEstado(estado = EstadoPedido.CANCELADO_EN_PREPARACION, momento = 3000L)
            ),
            canceladoEnPreparacion.historial
        )
    }

    @Test
    fun avanzarSinRepartidorNoAgregaAlHistorial() {
        val sinDisponibles: RepartidorRepositoryFalso = RepartidorRepositoryFalso(
            listOf(
                Repartidor(id = 1, nombre = "Matías Rojas", telefono = "+56911111111", disponible = false, distanciaKm = 3.5)
            )
        )
        val servicio: PedidoService = crearServicio(repartidores = sinDisponibles)
        val pedido: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_PREPARACION)
        ahora = 5000L

        assertSame(ResultadoCambioEstado.SinRepartidor, servicio.avanzarEstado(pedido.idPedido))

        assertEquals(pedido.historial, servicio.buscarPorId(pedido.idPedido)?.historial)
    }

    @Test
    fun eliminarPedidoEntregadoOCanceladoLoQuitaYRetornaEliminado() {
        val servicio: PedidoService = crearServicio()
        val enCurso: Pedido = registrarPedido(servicio)
        val finales: List<Pedido> = listOf(
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.ENTREGADO),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_RECEPCION),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_PREPARACION)
        )

        finales.forEach { pedido: Pedido ->
            assertSame(ResultadoEliminacionPedido.Eliminado, servicio.eliminar(pedido.idPedido), "Estado ${pedido.estado}")
            assertNull(servicio.buscarPorId(pedido.idPedido))
        }

        assertEquals(listOf(enCurso.idPedido), servicio.pedidosDelDia().map { pedido: Pedido -> pedido.idPedido })
        assertEquals(4, pedidoRepository.totalRegistrados)
    }

    @Test
    fun eliminarPedidoEnCursoRetornaEnCursoSinCambiarNada() {
        val servicio: PedidoService = crearServicio()
        val enCurso: List<Pedido> = listOf(
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.RECEPCIONADO),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_PREPARACION),
            registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.EN_CAMINO)
        )
        val pedidosAntes: List<Pedido> = pedidoRepository.pedidos.value

        enCurso.forEach { pedido: Pedido ->
            assertSame(ResultadoEliminacionPedido.EnCurso, servicio.eliminar(pedido.idPedido), "Estado ${pedido.estado}")
        }

        assertSame(pedidosAntes, pedidoRepository.pedidos.value)
    }

    @Test
    fun eliminarConIdInexistenteRetornaNoEncontrado() {
        val servicio: PedidoService = crearServicio()
        val entregado: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.ENTREGADO)
        assertSame(ResultadoEliminacionPedido.Eliminado, servicio.eliminar(entregado.idPedido))

        assertSame(ResultadoEliminacionPedido.NoEncontrado, servicio.eliminar(99))
        assertSame(ResultadoEliminacionPedido.NoEncontrado, servicio.eliminar(entregado.idPedido))
    }

    @Test
    fun eliminarNoCambiaInventarioNiRepartidores() {
        val servicio: PedidoService = crearServicio()
        val entregado: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.ENTREGADO)
        val cancelado: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_RECEPCION)
        val inventarioAntes: Map<String, Int> = inventario.toMap()
        val repartidoresAntes: List<Repartidor> = repartidorRepository.repartidores.value

        assertSame(ResultadoEliminacionPedido.Eliminado, servicio.eliminar(entregado.idPedido))
        assertSame(ResultadoEliminacionPedido.Eliminado, servicio.eliminar(cancelado.idPedido))

        assertEquals(inventarioAntes, inventario.toMap())
        assertSame(repartidoresAntes, repartidorRepository.repartidores.value)
    }

    @Test
    fun despuesDeEliminarElUltimoPedidoElSiguienteIdNoSeReutiliza() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 2)
        val tercero: Pedido = registrarPedidoEnEstado(servicio = servicio, estado = EstadoPedido.CANCELADO_EN_RECEPCION)
        assertEquals(3, tercero.idPedido)
        assertSame(ResultadoEliminacionPedido.Eliminado, servicio.eliminar(tercero.idPedido))

        val siguiente: Pedido = registrarPedido(servicio)

        assertEquals(4, siguiente.idPedido)
        assertEquals(listOf(1, 2, 4), servicio.pedidosDelDia().map { pedido: Pedido -> pedido.idPedido })
    }

    @Test
    fun conCienPedidosEliminarUnoNoPermiteRegistrarElCientoUno() {
        val servicio: PedidoService = crearServicio()
        registrarPedidos(servicio = servicio, cantidad = 100)
        assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(1))
        assertSame(ResultadoEliminacionPedido.Eliminado, servicio.eliminar(1))

        val resultado: ResultadoRegistro = servicio.registrarPedido(cliente = cliente, items = itemsDeUnaPizza, notas = null)

        assertSame(ResultadoRegistro.SinCapacidad, resultado)
        assertEquals(99, servicio.pedidosDelDia().size)
        assertEquals(100, pedidoRepository.totalRegistrados)
    }

    @Test
    fun listarConCadaFiltroRetornaLosPedidosEnOrdenDeRegistro() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        assertEquals(listOf(1, 2, 3, 4, 5, 6), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "")))
        assertEquals(listOf(1, 4), ids(servicio.listar(filtro = FiltroPedidos.EN_CURSO, busqueda = "")))
        assertEquals(listOf(2, 5), ids(servicio.listar(filtro = FiltroPedidos.ENTREGADOS, busqueda = "")))
        assertEquals(listOf(3, 6), ids(servicio.listar(filtro = FiltroPedidos.CANCELADOS, busqueda = "")))
    }

    @Test
    fun listarBuscaPorNombreSinDistinguirMayusculasNiEspacios() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        assertEquals(listOf(2, 4, 6), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "  pEDRO so to ")))
        assertEquals(listOf(1, 3, 5), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "ANAPÉREZ")))
    }

    @Test
    fun listarBuscaPorTelefonoSinEspacios() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        assertEquals(listOf(2, 4, 6), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "9 8765 4321")))
        assertEquals(listOf(1, 3, 5), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "3171")))
    }

    @Test
    fun listarCombinaFiltroYBusqueda() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        assertEquals(listOf(5), ids(servicio.listar(filtro = FiltroPedidos.ENTREGADOS, busqueda = "ana")))
        assertEquals(listOf(4), ids(servicio.listar(filtro = FiltroPedidos.EN_CURSO, busqueda = "pedro")))
        assertEquals(listOf(6), ids(servicio.listar(filtro = FiltroPedidos.CANCELADOS, busqueda = "pedro")))
        assertTrue(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "Camila").isEmpty())
    }

    @Test
    fun listarConBusquedaVaciaIncluyeTodos() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        assertEquals(listOf(1, 2, 3, 4, 5, 6), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "")))
        assertEquals(listOf(1, 2, 3, 4, 5, 6), ids(servicio.listar(filtro = FiltroPedidos.TODOS, busqueda = "   ")))
    }

    @Test
    fun pedidosEsperandoPreparacionIncluyeElRecepcionadoQueSuperaLosMinutos() {
        val servicio: PedidoService = crearServicio()
        ahora = 1000L
        val pedido: Pedido = registrarPedido(servicio)

        val esperando: List<Pedido> = servicio.pedidosEsperandoPreparacion(ahora = 1000L + 60_001L, minutos = 1)

        assertEquals(listOf(pedido.idPedido), ids(esperando))
    }

    @Test
    fun pedidosEsperandoPreparacionNoIncluyeElQueLlevaJustoLosMinutos() {
        val servicio: PedidoService = crearServicio()
        ahora = 1000L
        registrarPedido(servicio)

        val esperando: List<Pedido> = servicio.pedidosEsperandoPreparacion(ahora = 1000L + 60_000L, minutos = 1)

        assertTrue(esperando.isEmpty())
    }

    @Test
    fun pedidosEsperandoPreparacionNoIncluyeElQueLlevaMenosDeLosMinutos() {
        val servicio: PedidoService = crearServicio()
        ahora = 1000L
        registrarPedido(servicio)

        val esperando: List<Pedido> = servicio.pedidosEsperandoPreparacion(ahora = 1000L + 59_999L, minutos = 1)

        assertTrue(esperando.isEmpty())
    }

    @Test
    fun pedidosEsperandoPreparacionNoIncluyeOtrosEstados() {
        val servicio: PedidoService = crearServicio()
        ahora = 1000L
        listOf(
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.EN_CAMINO,
            EstadoPedido.ENTREGADO,
            EstadoPedido.CANCELADO_EN_RECEPCION,
            EstadoPedido.CANCELADO_EN_PREPARACION
        ).forEach { estado: EstadoPedido -> registrarPedidoEnEstado(servicio = servicio, estado = estado) }

        val esperando: List<Pedido> = servicio.pedidosEsperandoPreparacion(ahora = 1000L + 600_000L, minutos = 1)

        assertTrue(esperando.isEmpty())
    }

    @Test
    fun pedidosDelCorreoRetornaSoloLosDelClienteConEseCorreo() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        val pedidos: List<Pedido> = servicio.pedidosDelCorreo("ana@example.com")

        assertEquals(setOf(1, 3, 5), ids(pedidos).toSet())
        assertTrue(pedidos.all { pedido: Pedido -> pedido.cliente == cliente })
    }

    @Test
    fun pedidosDelCorreoNoDistingueMayusculasNiEspaciosEnLosExtremos() {
        val servicio: PedidoService = crearServicio()
        val pedroEnMayusculas: Cliente = Cliente(
            nombre = "Pedro Soto",
            telefono = "+56987654321",
            correo = " Pedro@Example.COM ",
            direccion = "Calle Falsa 456"
        )
        val pedido: Pedido = registrarPedidoDe(servicio = servicio, clienteDelPedido = pedroEnMayusculas)

        val pedidos: List<Pedido> = servicio.pedidosDelCorreo("  PEDRO@example.com ")

        assertEquals(listOf(pedido.idPedido), ids(pedidos))
    }

    @Test
    fun pedidosDelCorreoRetornaElMasRecientePrimero() {
        val servicio: PedidoService = crearServicio()
        registrarPedidosParaListar(servicio)

        val pedidos: List<Pedido> = servicio.pedidosDelCorreo("ana@example.com")

        assertEquals(listOf(5, 3, 1), ids(pedidos))
    }

    @Test
    fun pedidosDelCorreoNoIncluyeClientesSinCorreoNiCoincideConCorreoVacio() {
        val servicio: PedidoService = crearServicio()
        val sinCorreo: Cliente = Cliente(
            nombre = "Luis Díaz",
            telefono = "+56955555555",
            correo = null,
            direccion = "Pasaje Uno 12"
        )
        registrarPedidoDe(servicio = servicio, clienteDelPedido = sinCorreo)
        registrarPedidoDe(servicio = servicio, clienteDelPedido = cliente)

        assertTrue(servicio.pedidosDelCorreo("").isEmpty())
        assertTrue(servicio.pedidosDelCorreo("   ").isEmpty())
        assertTrue(servicio.pedidosDelCorreo("luis@example.com").isEmpty())
    }

    private fun registrarPedidoDe(servicio: PedidoService, clienteDelPedido: Cliente): Pedido {
        val resultado: ResultadoRegistro =
            servicio.registrarPedido(cliente = clienteDelPedido, items = itemsDeUnaPizza, notas = null)
        return assertIs<ResultadoRegistro.Registrado>(resultado).pedido
    }

    /**
     * Registra seis pedidos: 1 de Ana Recepcionado, 2 de Pedro Entregado, 3 de Ana Cancelado en recepción,
     * 4 de Pedro En preparación, 5 de Ana Entregado y 6 de Pedro Cancelado en preparación.
     */
    private fun registrarPedidosParaListar(servicio: PedidoService) {
        registrarPedidoDe(servicio = servicio, clienteDelPedido = cliente)
        avanzar(servicio = servicio, idPedido = registrarPedidoDe(servicio = servicio, clienteDelPedido = pedro).idPedido, veces = 3)
        assertIs<ResultadoCambioEstado.Actualizado>(
            servicio.cancelar(registrarPedidoDe(servicio = servicio, clienteDelPedido = cliente).idPedido)
        )
        avanzar(servicio = servicio, idPedido = registrarPedidoDe(servicio = servicio, clienteDelPedido = pedro).idPedido, veces = 1)
        avanzar(servicio = servicio, idPedido = registrarPedidoDe(servicio = servicio, clienteDelPedido = cliente).idPedido, veces = 3)
        val sexto: Pedido = registrarPedidoDe(servicio = servicio, clienteDelPedido = pedro)
        avanzar(servicio = servicio, idPedido = sexto.idPedido, veces = 1)
        assertIs<ResultadoCambioEstado.Actualizado>(servicio.cancelar(sexto.idPedido))
    }

    private fun ids(pedidos: List<Pedido>): List<Int> = pedidos.map { pedido: Pedido -> pedido.idPedido }
}
