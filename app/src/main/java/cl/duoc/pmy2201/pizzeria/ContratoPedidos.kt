package cl.duoc.pmy2201.pizzeria

import android.content.ContentResolver
import android.net.Uri
import android.provider.BaseColumns

/**
 * Contrato de [PedidosProvider]: lo que una app externa necesita para consultar los pedidos del día
 * (autoridad, URI, columnas, tipos MIME y permiso de lectura).
 *
 * Los valores se entregan sin formato para que la otra app los procese: [ESTADO] es el nombre del enum
 * (por ejemplo, `EN_CAMINO`) y [TOTAL] es el número (`Double`), no el texto `$11.990`.
 */
object ContratoPedidos {

    /** Autoridad del provider; debe coincidir con `android:authorities` del manifest. */
    const val AUTHORITY: String = "cl.duoc.pmy2201.pizzeria.provider"

    /** Ruta de la lista de pedidos dentro de la autoridad. */
    const val RUTA_PEDIDOS: String = "pedidos"

    /** URI de la lista de pedidos; para un pedido se agrega su id (`/pedidos/{id}`). */
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/$RUTA_PEDIDOS")

    /** Columna con el id del pedido. */
    const val _ID: String = BaseColumns._ID

    /** Columna con el nombre del cliente. */
    const val CLIENTE: String = "cliente"

    /** Columna con el teléfono normalizado del cliente. */
    const val TELEFONO: String = "telefono"

    /** Columna con la dirección de entrega del pedido. */
    const val DIRECCION_ENTREGA: String = "direccion_entrega"

    /** Columna con el estado del pedido: el nombre del enum, por ejemplo `EN_CAMINO`. */
    const val ESTADO: String = "estado"

    /** Columna con el total final del pedido, con descuentos, como número sin formato. */
    const val TOTAL: String = "total"

    /** Todas las columnas, en el orden en que se entregan cuando la consulta no indica cuáles. */
    val COLUMNAS: Array<String> = arrayOf(_ID, CLIENTE, TELEFONO, DIRECCION_ENTREGA, ESTADO, TOTAL)

    /** Tipo MIME de la lista de pedidos. */
    const val TIPO_LISTA: String = "${ContentResolver.CURSOR_DIR_BASE_TYPE}/vnd.$AUTHORITY.$RUTA_PEDIDOS"

    /** Tipo MIME de un pedido. */
    const val TIPO_ITEM: String = "${ContentResolver.CURSOR_ITEM_BASE_TYPE}/vnd.$AUTHORITY.$RUTA_PEDIDOS"

    /** Permiso que necesita una app externa para consultar el provider. */
    const val PERMISO_LECTURA: String = "cl.duoc.pmy2201.pizzeria.permission.LEER_PEDIDOS"
}
