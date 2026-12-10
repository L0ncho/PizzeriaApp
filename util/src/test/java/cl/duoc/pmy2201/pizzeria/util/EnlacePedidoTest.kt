package cl.duoc.pmy2201.pizzeria.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EnlacePedidoTest {

    @Test
    fun enlaceValidoRetornaElId() {
        val id: Int? = idPedidoDesdeEnlace("pizzeria://pedido/7")

        assertEquals(7, id)
    }

    @Test
    fun otroEsquemaRetornaNull() {
        assertNull(idPedidoDesdeEnlace("https://pedido/7"))
    }

    @Test
    fun otroHostRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://cliente/7"))
    }

    @Test
    fun enlaceSinIdRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido"))
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/"))
    }

    @Test
    fun idNoNumericoRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/abc"))
    }

    @Test
    fun idCeroRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/0"))
    }

    @Test
    fun idNegativoRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/-3"))
    }

    @Test
    fun segmentosDeMasRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/7/extra"))
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/7/"))
    }

    @Test
    fun enlaceNullRetornaNull() {
        assertNull(idPedidoDesdeEnlace(null))
    }

    @Test
    fun textoQueNoEsUriRetornaNull() {
        assertNull(idPedidoDesdeEnlace("pizzeria://pedido/7 8"))
    }
}
