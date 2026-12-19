package cl.duoc.pmy2201.pizzeria.model

import kotlin.test.Test
import kotlin.test.assertEquals

class EstadoPedidoTest {

    @Test
    fun soloRecepcionadoEnPreparacionYEnCaminoEstanEnCurso() {
        val enCurso: List<EstadoPedido> = EstadoPedido.entries.filter { estado: EstadoPedido -> estado.enCurso }

        assertEquals(listOf(EstadoPedido.RECEPCIONADO, EstadoPedido.EN_PREPARACION, EstadoPedido.EN_CAMINO), enCurso)
    }
}
