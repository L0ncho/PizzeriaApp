package cl.duoc.pmy2201.pizzeria

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import cl.duoc.pmy2201.pizzeria.model.Pedido

/** Código del [UriMatcher] para la lista de pedidos (`/pedidos`). */
private const val CODIGO_LISTA: Int = 1

/** Código del [UriMatcher] para un pedido (`/pedidos/#`). */
private const val CODIGO_ITEM: Int = 2

/**
 * Content Provider de solo lectura que comparte los pedidos del día con otras apps de la pizzería,
 * según [ContratoPedidos]. Lo protege el permiso [ContratoPedidos.PERMISO_LECTURA].
 *
 * Los pedidos se leen del `pedidoRepository` del [ContenedorDependencias]. Como esos datos viven solo en
 * memoria, si el proceso de la app arrancó únicamente para atender la consulta, la lista viene vacía.
 * No entrega el correo del cliente: solo las columnas de [ContratoPedidos.COLUMNAS].
 */
class PedidosProvider : ContentProvider() {

    private val uriMatcher: UriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(ContratoPedidos.AUTHORITY, ContratoPedidos.RUTA_PEDIDOS, CODIGO_LISTA)
        addURI(ContratoPedidos.AUTHORITY, "${ContratoPedidos.RUTA_PEDIDOS}/#", CODIGO_ITEM)
    }

    /**
     * Retorna true sin tocar el contenedor: Android crea los providers antes de llamar a
     * [PizzeriaApplication.onCreate], así que aquí el contenedor todavía no existe. Se obtiene recién en [query].
     */
    override fun onCreate(): Boolean = true

    /**
     * Retorna un cursor con las columnas de [projection] (o todas las de [ContratoPedidos.COLUMNAS] si es null):
     * todos los pedidos con `/pedidos`, o solo el del id con `/pedidos/{id}` (cursor vacío si no existe).
     *
     * [selection], [selectionArgs] y [sortOrder] se ignoran: los pedidos se entregan siempre completos y
     * en orden de registro.
     *
     * Las columnas se validan antes de leer los pedidos, para que una columna inexistente falle siempre,
     * aunque la consulta no tenga filas que entregar.
     *
     * @throws IllegalArgumentException si [uri] no es de este provider o si [projection] pide una columna que no existe.
     */
    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor {
        val columnas: Array<String> = projection ?: ContratoPedidos.COLUMNAS
        val desconocidas: List<String> = columnas.filterNot { columna: String -> columna in ContratoPedidos.COLUMNAS }
        require(desconocidas.isEmpty()) { "Columnas desconocidas: ${desconocidas.joinToString(", ")}" }
        val pedidos: List<Pedido> = when (uriMatcher.match(uri)) {
            CODIGO_LISTA -> pedidosDelDia()
            CODIGO_ITEM -> {
                val id: Long = ContentUris.parseId(uri)
                pedidosDelDia().filter { pedido: Pedido -> pedido.idPedido.toLong() == id }
            }
            else -> throw IllegalArgumentException("URI desconocida: $uri")
        }
        val cursor: MatrixCursor = MatrixCursor(columnas, pedidos.size)
        pedidos.forEach { pedido: Pedido ->
            cursor.addRow(columnas.map { columna: String -> valorDe(pedido, columna) })
        }
        return cursor
    }

    /** Retorna [ContratoPedidos.TIPO_LISTA] o [ContratoPedidos.TIPO_ITEM] según [uri], o null si no es de este provider. */
    override fun getType(uri: Uri): String? = when (uriMatcher.match(uri)) {
        CODIGO_LISTA -> ContratoPedidos.TIPO_LISTA
        CODIGO_ITEM -> ContratoPedidos.TIPO_ITEM
        else -> null
    }

    /**
     * No se permite: el provider es de solo lectura. Los pedidos se crean solo con los servicios de la app,
     * que aplican las reglas de negocio.
     */
    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("El provider de pedidos es de solo lectura")

    /** No se permite: los pedidos cambian solo con los servicios de la app (ver [insert]). */
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException("El provider de pedidos es de solo lectura")

    /** No se permite: los pedidos no se eliminan desde fuera de la app (ver [insert]). */
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException("El provider de pedidos es de solo lectura")

    /** Retorna los pedidos del día desde el contenedor de [PizzeriaApplication]. */
    private fun pedidosDelDia(): List<Pedido> {
        val aplicacion: PizzeriaApplication =
            (context ?: error("El provider aún no está adjunto a un contexto")).applicationContext as PizzeriaApplication
        return aplicacion.contenedor.pedidoRepository.pedidos.value
    }

    /**
     * Retorna el valor de [columna] para [pedido], sin formato.
     *
     * @throws IllegalArgumentException si [columna] no es de [ContratoPedidos.COLUMNAS].
     */
    private fun valorDe(pedido: Pedido, columna: String): Any = when (columna) {
        ContratoPedidos._ID -> pedido.idPedido
        ContratoPedidos.CLIENTE -> pedido.cliente.nombre
        ContratoPedidos.TELEFONO -> pedido.cliente.telefono
        ContratoPedidos.DIRECCION_ENTREGA -> pedido.direccionEntrega
        ContratoPedidos.ESTADO -> pedido.estado.name
        ContratoPedidos.TOTAL -> pedido.calcularTotal().total
        else -> throw IllegalArgumentException("Columna desconocida: $columna")
    }
}
