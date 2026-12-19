package cl.duoc.pmy2201.pizzeria

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.ui.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Tiempo máximo, en milisegundos, para esperar que una notificación aparezca. */
private const val ESPERA_APARECE_MILLIS: Long = 10_000L

/** Tiempo, en milisegundos, que se espera para comprobar que una notificación no aparece. */
private const val ESPERA_NO_APARECE_MILLIS: Long = 2_000L

/** Adelanto del reloj de prueba, para que un pedido recién registrado lleve más de un minuto esperando. */
private const val ADELANTO_RELOJ_MILLIS: Long = 2 * 60_000L

/**
 * Pruebas de las notificaciones automáticas con el [ContenedorDependencias] real de [PizzeriaApplication]:
 * el recordatorio de pedidos pendientes al personal ([RecordatorioPedidos]) y la promoción al abrir [ClienteActivity].
 *
 * El recordatorio se prueba con una instancia propia cuyo reloj va adelantado, para no esperar un minuto real.
 */
class NotificacionesAutomaticasTest {

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val contenedor: ContenedorDependencias =
        ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor

    /** Pedidos registrados por la prueba; se cancelan al terminar. */
    private val pedidosRegistrados: MutableList<Pedido> = mutableListOf()

    @Before
    fun prepararPermisos() {
        concederNotificaciones()
    }

    /**
     * Cierra la sesión y cancela los pedidos registrados, para que el recordatorio de la app no los avise después
     * en otras pruebas.
     */
    @After
    fun limpiar() {
        cerrarSesionDePrueba()
        pedidosRegistrados.forEach { pedido: Pedido -> contenedor.pedidoService.cancelar(pedido.idPedido) }
    }

    /** Crea un recordatorio con los servicios del contenedor y el reloj adelantado [ADELANTO_RELOJ_MILLIS]. */
    private fun crearRecordatorio(): RecordatorioPedidos = RecordatorioPedidos(
        contexto = contexto,
        pedidoService = contenedor.pedidoService,
        sesionRepository = contenedor.sesionRepository,
        reloj = { System.currentTimeMillis() + ADELANTO_RELOJ_MILLIS }
    )

    /** Registra un pedido de un cliente nuevo y lo guarda para cancelarlo al final. */
    private fun registrarPedidoDePrueba(): Pedido = registrarPedido(nombreUnico()).also { pedido: Pedido ->
        pedidosRegistrados.add(pedido)
    }

    @Test
    fun recordatorioDeUnPedidoViejoApareceUnaSolaVez() {
        iniciarSesionPersonal()
        val pedido: Pedido = registrarPedidoDePrueba()
        val texto: String = contexto.getString(R.string.notificacion_recordatorio, pedido.idPedido)
        val recordatorio: RecordatorioPedidos = crearRecordatorio()

        recordatorio.revisar()
        assertTrue(esperarHasta(ESPERA_APARECE_MILLIS) { hayNotificacionConTexto(texto) })
        assertEquals(1, contarNotificacionesConTexto(texto))

        NotificationManagerCompat.from(contexto).cancel(RecordatorioPedidos.TAG_RECORDATORIO, pedido.idPedido)
        assertTrue(esperarHasta(ESPERA_APARECE_MILLIS) { !hayNotificacionConTexto(texto) })
        recordatorio.revisar()

        assertFalse(esperarHasta(ESPERA_NO_APARECE_MILLIS) { hayNotificacionConTexto(texto) })
    }

    @Test
    fun conSesionDeClienteElRecordatorioNoNotifica() {
        iniciarSesionCliente()
        val pedido: Pedido = registrarPedidoDePrueba()
        val texto: String = contexto.getString(R.string.notificacion_recordatorio, pedido.idPedido)

        crearRecordatorio().revisar()

        assertFalse(esperarHasta(ESPERA_NO_APARECE_MILLIS) { hayNotificacionConTexto(texto) })
    }

    @Test
    fun abrirClienteActivityMuestraLaNotificacionDePromocion() {
        iniciarSesionCliente()
        val texto: String = contexto.getString(R.string.promocion_descuento)
        NotificationManagerCompat.from(contexto).cancel(ID_NOTIFICACION_PROMOCION)
        assertTrue(esperarHasta(ESPERA_APARECE_MILLIS) { !hayNotificacionConTexto(texto) })

        ActivityScenario.launch(ClienteActivity::class.java).use {
            assertTrue(esperarHasta(ESPERA_APARECE_MILLIS) { hayNotificacionConTexto(texto) })
        }
    }
}
