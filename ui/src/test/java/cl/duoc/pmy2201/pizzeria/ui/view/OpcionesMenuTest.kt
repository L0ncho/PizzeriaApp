package cl.duoc.pmy2201.pizzeria.ui.view

import cl.duoc.pmy2201.pizzeria.ui.viewmodel.Pantalla
import kotlin.test.Test
import kotlin.test.assertEquals

class OpcionesMenuTest {

    @Test
    fun opcionesMenuTieneUnaOpcionPorPantallaEnElOrdenDelEnum() {
        val pantallasDelMenu: List<Pantalla> = opcionesMenu.map { opcion: OpcionMenu -> opcion.pantalla }

        assertEquals(Pantalla.entries.toList(), pantallasDelMenu)
    }

    @Test
    fun tituloDeDevuelveUnTituloDistintoParaCadaPantalla() {
        val titulos: Set<Int> = Pantalla.entries.map { pantalla: Pantalla -> tituloDe(pantalla) }.toSet()

        assertEquals(Pantalla.entries.size, titulos.size)
    }

    @Test
    fun accesosDirectosExcluyenInicioYConservanElOrdenDelResto() {
        val pantallasDeAccesos: List<Pantalla> = accesosDirectos().map { opcion: OpcionMenu -> opcion.pantalla }

        assertEquals(
            listOf(Pantalla.NUEVO_PEDIDO, Pantalla.PEDIDOS, Pantalla.CLIENTES, Pantalla.REPARTIDORES, Pantalla.PRODUCTOS),
            pantallasDeAccesos
        )
    }
}
