package cl.duoc.pmy2201.pizzeria.service

import cl.duoc.pmy2201.pizzeria.data.InventarioRepositoryFalso
import cl.duoc.pmy2201.pizzeria.data.PedidoRepositoryEnMemoria
import cl.duoc.pmy2201.pizzeria.data.RepartidorRepositoryFalso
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

    /** Crea el servicio con [inventario], [pedidoRepository] y, por defecto, [repartidorRepository]. */
    private fun crearServicio(repartidores: RepartidorRepositoryFalso = repartidorRepository): PedidoService = PedidoService(
        inventarioService = InventarioService(InventarioRepositoryFalso(inventario)),
        asignacionRepartidorService = AsignacionRepartidorService(repartidores),
        pedidoRepository = pedidoRepository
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
}
