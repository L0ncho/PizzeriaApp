package cl.duoc.pmy2201.pizzeria

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.model.Repartidor
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.ui.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Margen, en milisegundos, que se suma a las esperas para absorber la lentitud del emulador. */
private const val MARGEN_MILLIS: Long = 10_000L

/** Intervalo, en milisegundos, entre cada revisión de una condición que se espera. */
private const val INTERVALO_MILLIS: Long = 250L

/**
 * Prueba de [EntregaService] con el [ContenedorDependencias] real de [PizzeriaApplication]: inicia el reparto
 * de un pedido En camino, comprueba sus notificaciones y que se entrega tras [EntregaService.DURACION_REPARTO_MILLIS].
 *
 * Mientras se inicia el servicio queda abierta [PedidosActivity], porque desde Android 12 un servicio en primer
 * plano no puede iniciarse con la app en segundo plano.
 */
class EntregaServiceTest {

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val contenedor: ContenedorDependencias =
        ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor

    @Before
    fun prepararPermisos() {
        concederNotificaciones()
    }

    /** Revisa [condicion] cada [INTERVALO_MILLIS] hasta que se cumpla o pasen [timeoutMillis]; retorna si se cumplió. */
    private fun esperarHasta(timeoutMillis: Long, condicion: () -> Boolean): Boolean {
        val limite: Long = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < limite) {
            if (condicion()) return true
            Thread.sleep(INTERVALO_MILLIS)
        }
        return condicion()
    }

    /** Indica si la app tiene una notificación activa con el texto [texto]. */
    private fun hayNotificacionConTexto(texto: String): Boolean {
        val notificaciones: Array<StatusBarNotification> =
            contexto.getSystemService(NotificationManager::class.java).activeNotifications
        return notificaciones.any { activa: StatusBarNotification ->
            activa.notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() == texto
        }
    }

    /** Registra un pedido para [nombre] y lo avanza hasta En camino con el servicio del contenedor. */
    private fun registrarPedidoEnCamino(nombre: String): Pedido {
        val pedido: Pedido = registrarPedido(nombre)
        contenedor.pedidoService.avanzarEstado(pedido.idPedido)
        val resultado: ResultadoCambioEstado = contenedor.pedidoService.avanzarEstado(pedido.idPedido)
        assertTrue(resultado is ResultadoCambioEstado.Actualizado)
        val enCamino: Pedido = (resultado as ResultadoCambioEstado.Actualizado).pedido
        assertEquals(EstadoPedido.EN_CAMINO, enCamino.estado)
        return enCamino
    }

    @Test
    fun entregaServiceEntregaElPedidoLiberaAlRepartidorYNotifica() {
        val nombre: String = nombreUnico()
        val pedido: Pedido = registrarPedidoEnCamino(nombre)
        val repartidor: Repartidor? = pedido.repartidor
        assertNotNull(repartidor)
        val textoEnCamino: String = contexto.getString(R.string.notificacion_en_camino, pedido.idPedido, nombre)
        val textoEntregado: String = contexto.getString(R.string.notificacion_entregado, pedido.idPedido, nombre)

        ActivityScenario.launch(PedidosActivity::class.java).use {
            ContextCompat.startForegroundService(contexto, EntregaService.crearIntent(contexto, pedido.idPedido))

            assertTrue(esperarHasta(MARGEN_MILLIS) { hayNotificacionConTexto(textoEnCamino) })

            val entregado: Boolean = esperarHasta(EntregaService.DURACION_REPARTO_MILLIS + MARGEN_MILLIS) {
                contenedor.pedidoService.buscarPorId(pedido.idPedido)?.estado == EstadoPedido.ENTREGADO
            }
            assertTrue(entregado)
            val repartidorActual: Repartidor? = contenedor.repartidorRepository.repartidores.value
                .find { actual: Repartidor -> actual.id == repartidor?.id }
            assertEquals(true, repartidorActual?.disponible)
            assertTrue(esperarHasta(MARGEN_MILLIS) { hayNotificacionConTexto(textoEntregado) })
        }
    }
}
