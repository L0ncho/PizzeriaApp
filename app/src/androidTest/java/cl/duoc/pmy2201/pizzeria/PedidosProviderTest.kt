package cl.duoc.pmy2201.pizzeria

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PermissionInfo
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.pmy2201.pizzeria.model.EstadoPedido
import cl.duoc.pmy2201.pizzeria.model.Pedido
import cl.duoc.pmy2201.pizzeria.service.ResultadoCambioEstado
import cl.duoc.pmy2201.pizzeria.util.normalizarTelefono
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Prueba de [PedidosProvider] con el [ContenedorDependencias] real de [PizzeriaApplication].
 *
 * Consulta con el `contentResolver` del contexto de la app, que comparte su firma; como la consulta sale del
 * mismo proceso, no pasa por el permiso de lectura, así que el permiso se comprueba en la configuración
 * registrada en el sistema. Los pedidos se registran con [registrarPedido] en el contenedor que se comparte
 * con las demás pruebas, por eso cada cliente lleva un nombre único ([nombreUnico]).
 */
class PedidosProviderTest {

    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private val resolver: ContentResolver = contexto.contentResolver

    private val contenedor: ContenedorDependencias =
        ApplicationProvider.getApplicationContext<PizzeriaApplication>().contenedor

    /** URI de [pedido] dentro del provider (`/pedidos/{id}`). */
    private fun uriDe(pedido: Pedido): Uri =
        ContentUris.withAppendedId(ContratoPedidos.CONTENT_URI, pedido.idPedido.toLong())

    /** Consulta [uri] con [projection] y falla la prueba si el provider retorna null. */
    private fun consultar(uri: Uri, projection: Array<String>? = null): Cursor {
        val cursor: Cursor? = resolver.query(uri, projection, null, null, null)
        assertNotNull(cursor)
        return cursor as Cursor
    }

    @Test
    fun consultarPedidosIncluyeElPedidoRegistradoConSusDatos() {
        val nombre: String = nombreUnico()
        val pedido: Pedido = registrarPedido(nombre)

        consultar(ContratoPedidos.CONTENT_URI).use { cursor: Cursor ->
            var encontrado: Boolean = false
            while (cursor.moveToNext()) {
                if (cursor.getInt(cursor.getColumnIndexOrThrow(ContratoPedidos._ID)) == pedido.idPedido) {
                    encontrado = true
                    assertEquals(nombre, cursor.getString(cursor.getColumnIndexOrThrow(ContratoPedidos.CLIENTE)))
                    assertEquals(
                        normalizarTelefono("912345678"),
                        cursor.getString(cursor.getColumnIndexOrThrow(ContratoPedidos.TELEFONO))
                    )
                    assertEquals(
                        "Avenida Siempre Viva 742",
                        cursor.getString(cursor.getColumnIndexOrThrow(ContratoPedidos.DIRECCION_ENTREGA))
                    )
                    assertEquals("RECEPCIONADO", cursor.getString(cursor.getColumnIndexOrThrow(ContratoPedidos.ESTADO)))
                    assertEquals(
                        pedido.calcularTotal().total,
                        cursor.getDouble(cursor.getColumnIndexOrThrow(ContratoPedidos.TOTAL)),
                        0.0
                    )
                }
            }
            assertTrue(encontrado)
        }
    }

    @Test
    fun consultarUnPedidoPorIdDevuelveSoloEsePedido() {
        registrarPedido(nombreUnico())
        val pedido: Pedido = registrarPedido(nombreUnico())

        consultar(uriDe(pedido)).use { cursor: Cursor ->
            assertEquals(1, cursor.count)
            assertTrue(cursor.moveToFirst())
            assertEquals(pedido.idPedido, cursor.getInt(cursor.getColumnIndexOrThrow(ContratoPedidos._ID)))
        }
    }

    @Test
    fun consultarUnIdInexistenteDevuelveUnCursorVacio() {
        val uri: Uri = ContentUris.withAppendedId(ContratoPedidos.CONTENT_URI, Int.MAX_VALUE.toLong())

        consultar(uri).use { cursor: Cursor ->
            assertEquals(0, cursor.count)
        }
    }

    @Test
    fun consultarConProjectionDevuelveSoloEsasColumnas() {
        val pedido: Pedido = registrarPedido(nombreUnico())
        val projection: Array<String> = arrayOf(ContratoPedidos._ID, ContratoPedidos.CLIENTE)

        consultar(uriDe(pedido), projection).use { cursor: Cursor ->
            assertArrayEquals(projection, cursor.columnNames)
        }
    }

    @Test
    fun consultarUnaUriDesconocidaLanzaIllegalArgumentException() {
        val uri: Uri = Uri.parse("content://${ContratoPedidos.AUTHORITY}/desconocida")

        assertThrows(IllegalArgumentException::class.java) {
            resolver.query(uri, null, null, null, null)
        }
    }

    @Test
    fun consultarUnaColumnaDesconocidaLanzaIllegalArgumentExceptionAunqueNoHayaFilas() {
        val uri: Uri = ContentUris.withAppendedId(ContratoPedidos.CONTENT_URI, Int.MAX_VALUE.toLong())
        val projection: Array<String> = arrayOf(ContratoPedidos._ID, "columna_desconocida")

        assertThrows(IllegalArgumentException::class.java) {
            resolver.query(uri, projection, null, null, null)
        }
    }

    @Test
    fun consultarDespuesDeAvanzarUnPedidoMuestraSuNuevoEstado() {
        val pedido: Pedido = registrarPedido(nombreUnico())
        val resultado: ResultadoCambioEstado = contenedor.pedidoService.avanzarEstado(pedido.idPedido)
        assertTrue(resultado is ResultadoCambioEstado.Actualizado)

        consultar(uriDe(pedido)).use { cursor: Cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(
                EstadoPedido.EN_PREPARACION.name,
                cursor.getString(cursor.getColumnIndexOrThrow(ContratoPedidos.ESTADO))
            )
        }
    }

    @Test
    fun getTypeDevuelveElTipoDeListaYElDeItem() {
        val uriItem: Uri = ContentUris.withAppendedId(ContratoPedidos.CONTENT_URI, 1L)

        assertEquals(ContratoPedidos.TIPO_LISTA, resolver.getType(ContratoPedidos.CONTENT_URI))
        assertEquals(ContratoPedidos.TIPO_ITEM, resolver.getType(uriItem))
    }

    @Test
    fun insertarActualizarYEliminarLanzanUnsupportedOperationException() {
        val valores: ContentValues = ContentValues()

        assertThrows(UnsupportedOperationException::class.java) {
            resolver.insert(ContratoPedidos.CONTENT_URI, valores)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            resolver.update(ContratoPedidos.CONTENT_URI, valores, null, null)
        }
        assertThrows(UnsupportedOperationException::class.java) {
            resolver.delete(ContratoPedidos.CONTENT_URI, null, null)
        }
    }

    @Test
    fun elProviderEstaExportadoConElPermisoDeLectura() {
        @Suppress("DEPRECATION")
        val info: ProviderInfo? = contexto.packageManager.resolveContentProvider(ContratoPedidos.AUTHORITY, 0)

        assertNotNull(info)
        assertTrue(info?.exported == true)
        assertEquals(ContratoPedidos.PERMISO_LECTURA, info?.readPermission)
    }

    @Test
    fun elPermisoDeLecturaEsDeNivelSignature() {
        val info: PermissionInfo = contexto.packageManager.getPermissionInfo(ContratoPedidos.PERMISO_LECTURA, 0)

        @Suppress("DEPRECATION")
        val nivelBase: Int = info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
        assertEquals(PermissionInfo.PROTECTION_SIGNATURE, nivelBase)
    }
}
