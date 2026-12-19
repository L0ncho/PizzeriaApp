package cl.duoc.pmy2201.pizzeria.model

import cl.duoc.pmy2201.pizzeria.service.PedidoService
import cl.duoc.pmy2201.pizzeria.util.RANGO_CANTIDAD_PIZZAS
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PedidoTest {

    private val tolerancia: Double = 0.01

    private val fecha: LocalDate = LocalDate.of(2026, 11, 4)

    private val pepperoni: PizzaClasica = PizzaClasica(
        nombre = "Pepperoni",
        precio = 11990.0,
        ingredientes = mapOf("Masa" to 1, "Pepperoni" to 80)
    )

    private val napolitana: PizzaClasica = PizzaClasica(
        nombre = "Napolitana",
        precio = 10990.0,
        ingredientes = mapOf("Masa" to 1, "Tomate" to 150)
    )

    private val ana: Cliente = Cliente(
        nombre = "Ana Pérez",
        telefono = "+56931717552",
        correo = "ana@example.com",
        direccion = "Av. Siempre Viva 123"
    )

    private val pedro: Cliente = Cliente(
        nombre = "Pedro Soto",
        telefono = "+56223456789",
        correo = "pedro@example.com",
        direccion = "Calle Falsa 456"
    )

    private fun crearPedido(idPedido: Int, cliente: Cliente, producto: Producto, cantidad: Int): Pedido = Pedido(
        idPedido = idPedido,
        cliente = cliente,
        items = listOf(ItemPedido(producto = producto, cantidad = cantidad)),
        notas = null,
        fecha = fecha
    )

    @Test
    fun sumarPepperoniYNapolitanaDelMismoClienteCombinaLineasYRecalculaTotal() {
        val pedidoPepperoni: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)
        val pedidoNapolitana: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = napolitana, cantidad = 2)

        val combinado: Pedido = pedidoPepperoni + pedidoNapolitana

        assertEquals(2, combinado.items.size)
        assertEquals(4, combinado.cantidadPizzas())
        assertEquals(34470.0, combinado.calcularTotal().total, tolerancia)
    }

    @Test
    fun sumarPepperoniConPepperoniDejaUnaSolaLineaConCantidadSumada() {
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = pepperoni, cantidad = 2)

        val combinado: Pedido = primero + segundo

        assertEquals(1, combinado.items.size)
        assertEquals(pepperoni, combinado.items.first().producto)
        assertEquals(4, combinado.items.first().cantidad)
    }

    @Test
    fun sumarPedidosDeClientesDistintosLanzaExcepcion() {
        val pedidoAna: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)
        val pedidoPedro: Pedido = crearPedido(idPedido = 2, cliente = pedro, producto = pepperoni, cantidad = 2)

        assertFailsWith<IllegalArgumentException> {
            pedidoAna + pedidoPedro
        }
    }

    @Test
    fun sumarPedidosDeFechasDistintasLanzaExcepcion() {
        val pedidoHoy: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)
        val pedidoManana: Pedido = Pedido(
            idPedido = 2,
            cliente = ana,
            items = listOf(ItemPedido(producto = napolitana, cantidad = 1)),
            notas = null,
            fecha = fecha.plusDays(1)
        )

        assertFailsWith<IllegalArgumentException> {
            pedidoHoy + pedidoManana
        }
    }

    @Test
    fun pedidoCombinadoTieneIdDistintoDeLosOriginales() {
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = napolitana, cantidad = 1)

        val combinado: Pedido = primero + segundo

        assertNotEquals(primero.idPedido, combinado.idPedido)
        assertNotEquals(segundo.idPedido, combinado.idPedido)
        assertTrue(combinado.idPedido >= Pedido.ID_INICIAL_COMBINADOS)
    }

    @Test
    fun dosCombinacionesSeguidasTienenIdsDistintos() {
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = napolitana, cantidad = 1)

        val combinado1: Pedido = primero + segundo
        val combinado2: Pedido = primero + segundo

        assertNotEquals(combinado1.idPedido, combinado2.idPedido)
    }

    @Test
    fun idInicialCombinadosEsMayorQueLaCapacidadDiaria() {
        assertTrue(PedidoService.CAPACIDAD_PEDIDOS_DIA < Pedido.ID_INICIAL_COMBINADOS)
    }

    @Test
    fun desestructuracionEntregaClienteProductosYTotal() {
        val pedido: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 2)

        val (cliente: Cliente, productos: List<ItemPedido>, total: Double) = pedido

        assertSame(ana, cliente)
        assertEquals(pedido.items, productos)
        assertEquals(pedido.calcularTotal().total, total, tolerancia)
    }

    @Test
    fun pedidoSinDireccionEntregaUsaLaDireccionDelCliente() {
        val pedido: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1)

        assertEquals("Av. Siempre Viva 123", pedido.direccionEntrega)
    }

    @Test
    fun sumarPedidosConDireccionesDeEntregaDistintasLanzaExcepcion() {
        val pedidoCasa: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1)
        val pedidoOficina: Pedido = Pedido(
            idPedido = 2,
            cliente = ana,
            items = listOf(ItemPedido(producto = napolitana, cantidad = 1)),
            notas = null,
            fecha = fecha,
            direccionEntrega = "Calle Oficina 789"
        )

        assertFailsWith<IllegalArgumentException> {
            pedidoCasa + pedidoOficina
        }
    }

    @Test
    fun sumarPedidosConMismaDireccionConOtrasMayusculasYEspaciosConservaLaDelPrimero() {
        val primero: Pedido = Pedido(
            idPedido = 1,
            cliente = ana,
            items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
            notas = null,
            fecha = fecha,
            direccionEntrega = "Calle Oficina 789"
        )
        val segundo: Pedido = Pedido(
            idPedido = 2,
            cliente = ana,
            items = listOf(ItemPedido(producto = napolitana, cantidad = 1)),
            notas = null,
            fecha = fecha,
            direccionEntrega = "  calle OFICINA 789 "
        )

        val combinado: Pedido = primero + segundo

        assertEquals("Calle Oficina 789", combinado.direccionEntrega)
    }

    @Test
    fun sumarPedidosQueJuntosSuperanElLimiteDePizzasLanzaExcepcion() {
        val limite: Int = RANGO_CANTIDAD_PIZZAS.last
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 60)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = napolitana, cantidad = limite - 60 + 1)

        assertFailsWith<IllegalArgumentException> {
            primero + segundo
        }
    }

    @Test
    fun sumarPedidosQueSuperanElLimiteEnUnaMismaPizzaLanzaExcepcion() {
        val limite: Int = RANGO_CANTIDAD_PIZZAS.last
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 60)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = pepperoni, cantidad = limite - 60 + 1)

        val excepcion: IllegalArgumentException = assertFailsWith<IllegalArgumentException> {
            primero + segundo
        }

        val mensaje: String = excepcion.message.orEmpty()
        assertTrue(mensaje.contains("alguna pizza superaría el máximo"))
        assertFalse(mensaje.contains("el total superaría el máximo"))
    }

    @Test
    fun sumarPedidosQueSumanExactamenteElLimiteDePizzasFunciona() {
        val limite: Int = RANGO_CANTIDAD_PIZZAS.last
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 60)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = pepperoni, cantidad = limite - 60)

        val combinado: Pedido = primero + segundo

        assertEquals(limite, combinado.cantidadPizzas())
        assertEquals(limite, combinado.items.single().cantidad)
    }

    @Test
    fun pedidoNuevoParteEnRecepcionado() {
        val pedido: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1)

        assertEquals(EstadoPedido.RECEPCIONADO, pedido.estado)
    }

    @Test
    fun pedidoCombinadoParteEnRecepcionado() {
        val primero: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1)
            .copiar(estado = EstadoPedido.EN_CAMINO)
        val segundo: Pedido = crearPedido(idPedido = 2, cliente = ana, producto = napolitana, cantidad = 1)

        val combinado: Pedido = primero + segundo

        assertEquals(EstadoPedido.RECEPCIONADO, combinado.estado)
    }

    @Test
    fun siguienteEstadoRecorreRecepcionadoEnPreparacionEnCaminoYEntregado() {
        var pedido: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1)
        val recorridoEsperado: List<EstadoPedido> = listOf(
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.EN_CAMINO,
            EstadoPedido.ENTREGADO
        )

        assertEquals(EstadoPedido.RECEPCIONADO, pedido.estado)
        recorridoEsperado.forEach { estadoEsperado: EstadoPedido ->
            val siguiente: EstadoPedido? = pedido.siguienteEstado()
            assertEquals(estadoEsperado, siguiente)
            pedido = pedido.copiar(estado = estadoEsperado)
        }
        assertNull(pedido.siguienteEstado())
    }

    @Test
    fun siguienteEstadoDePedidoEntregadoEsNull() {
        val pedido: Pedido = crearPedidoEnEstado(EstadoPedido.ENTREGADO)

        assertNull(pedido.siguienteEstado())
    }

    @Test
    fun siguienteEstadoDePedidosCanceladosEsNull() {
        val canceladoEnRecepcion: Pedido = crearPedidoEnEstado(EstadoPedido.CANCELADO_EN_RECEPCION)
        val canceladoEnPreparacion: Pedido = crearPedidoEnEstado(EstadoPedido.CANCELADO_EN_PREPARACION)

        assertNull(canceladoEnRecepcion.siguienteEstado())
        assertNull(canceladoEnPreparacion.siguienteEstado())
    }

    @Test
    fun estadoCancelacionEnCadaEstado() {
        val esperados: Map<EstadoPedido, EstadoPedido?> = mapOf(
            EstadoPedido.RECEPCIONADO to EstadoPedido.CANCELADO_EN_RECEPCION,
            EstadoPedido.EN_PREPARACION to EstadoPedido.CANCELADO_EN_PREPARACION,
            EstadoPedido.EN_CAMINO to null,
            EstadoPedido.ENTREGADO to null,
            EstadoPedido.CANCELADO_EN_RECEPCION to null,
            EstadoPedido.CANCELADO_EN_PREPARACION to null
        )

        assertEquals(EstadoPedido.entries.toSet(), esperados.keys)
        esperados.forEach { (estado: EstadoPedido, cancelacionEsperada: EstadoPedido?) ->
            assertEquals(cancelacionEsperada, crearPedidoEnEstado(estado).estadoCancelacion(), "Estado $estado")
        }
    }

    @Test
    fun copiarCambiaSoloEstadoYRepartidorSinModificarElOriginal() {
        val original: Pedido = Pedido(
            idPedido = 7,
            cliente = ana,
            items = listOf(ItemPedido(producto = pepperoni, cantidad = 2)),
            notas = "Sin cebolla",
            fecha = fecha,
            direccionEntrega = "Los Aromos 45"
        )
        val repartidor: Repartidor = Repartidor(
            id = 1,
            nombre = "Matías Rojas",
            telefono = "+56911111111",
            disponible = false,
            distanciaKm = 3.5
        )

        val copia: Pedido = original.copiar(estado = EstadoPedido.EN_CAMINO, repartidor = repartidor)

        assertEquals(EstadoPedido.EN_CAMINO, copia.estado)
        assertSame(repartidor, copia.repartidor)
        assertEquals(original.idPedido, copia.idPedido)
        assertSame(original.cliente, copia.cliente)
        assertEquals(original.items, copia.items)
        assertEquals(original.notas, copia.notas)
        assertEquals(original.fecha, copia.fecha)
        assertEquals(original.direccionEntrega, copia.direccionEntrega)
        assertEquals(EstadoPedido.RECEPCIONADO, original.estado)
        assertNull(original.repartidor)
    }

    @Test
    fun plusAgrupaPorProductoYTamano() {
        val primero: Pedido = Pedido(
            idPedido = 1,
            cliente = ana,
            items = listOf(
                ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.MEDIANA),
                ItemPedido(producto = pepperoni, cantidad = 1, tamano = TamanoPizza.FAMILIAR)
            ),
            notas = null,
            fecha = fecha
        )
        val segundo: Pedido = Pedido(
            idPedido = 2,
            cliente = ana,
            items = listOf(
                ItemPedido(producto = pepperoni, cantidad = 1, tamano = TamanoPizza.MEDIANA),
                ItemPedido(producto = pepperoni, cantidad = 2, tamano = TamanoPizza.FAMILIAR),
                ItemPedido(producto = napolitana, cantidad = 1, tamano = TamanoPizza.FAMILIAR)
            ),
            notas = null,
            fecha = fecha
        )

        val combinado: Pedido = primero + segundo

        assertEquals(
            listOf(
                ItemPedido(producto = pepperoni, cantidad = 3, tamano = TamanoPizza.MEDIANA),
                ItemPedido(producto = pepperoni, cantidad = 3, tamano = TamanoPizza.FAMILIAR),
                ItemPedido(producto = napolitana, cantidad = 1, tamano = TamanoPizza.FAMILIAR)
            ),
            combinado.items
        )
        assertEquals(98930.0, combinado.calcularTotal().subtotal, tolerancia)
    }

    @Test
    fun pedidoNuevoTieneSuEstadoInicialEnElHistorial() {
        val antes: Long = System.currentTimeMillis()

        val pedido: Pedido = crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1)

        val despues: Long = System.currentTimeMillis()
        val cambio: CambioEstado = pedido.historial.single()
        assertEquals(EstadoPedido.RECEPCIONADO, cambio.estado)
        assertTrue(cambio.momento in antes..despues)
    }

    @Test
    fun cambiarEstadoAgregaAlHistorialSinModificarElOriginal() {
        val original: Pedido = Pedido(
            idPedido = 7,
            cliente = ana,
            items = listOf(ItemPedido(producto = pepperoni, cantidad = 1)),
            notas = null,
            fecha = fecha,
            historial = listOf(CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 100L))
        )
        val repartidor: Repartidor = Repartidor(
            id = 1,
            nombre = "Matías Rojas",
            telefono = "+56911111111",
            disponible = false,
            distanciaKm = 3.5
        )

        val enPreparacion: Pedido = original.cambiarEstado(estado = EstadoPedido.EN_PREPARACION, momento = 200L)
        val enCamino: Pedido = enPreparacion.cambiarEstado(
            estado = EstadoPedido.EN_CAMINO,
            momento = 300L,
            repartidor = repartidor
        )

        assertEquals(EstadoPedido.EN_CAMINO, enCamino.estado)
        assertSame(repartidor, enCamino.repartidor)
        assertEquals(
            listOf(
                CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 100L),
                CambioEstado(estado = EstadoPedido.EN_PREPARACION, momento = 200L),
                CambioEstado(estado = EstadoPedido.EN_CAMINO, momento = 300L)
            ),
            enCamino.historial
        )
        assertEquals(listOf(CambioEstado(estado = EstadoPedido.RECEPCIONADO, momento = 100L)), original.historial)
        assertEquals(EstadoPedido.RECEPCIONADO, original.estado)
        assertEquals(enCamino.historial, enCamino.copiar(cliente = pedro).historial)
    }

    private fun crearPedidoEnEstado(estado: EstadoPedido): Pedido =
        crearPedido(idPedido = 1, cliente = ana, producto = pepperoni, cantidad = 1).copiar(estado = estado)
}
