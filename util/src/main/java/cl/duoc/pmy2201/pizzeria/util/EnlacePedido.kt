package cl.duoc.pmy2201.pizzeria.util

import java.net.URI
import java.net.URISyntaxException

/**
 * Retorna el id de pedido de un enlace con la forma `pizzeria://pedido/{id}`, o null si el enlace no la cumple.
 *
 * El id se retorna solo si el esquema es `pizzeria`, el host es `pedido` y la ruta tiene exactamente un segmento
 * con un entero mayor que 0. Se usa [URI] y no `android.net.Uri` porque este módulo no depende de Android.
 *
 * Ejemplos:
 * - `"pizzeria://pedido/7"` → `7`
 * - `"pizzeria://pedido/0"`, `"pizzeria://pedido/-3"`, `"pizzeria://pedido/abc"` → `null`
 * - `"pizzeria://pedido"`, `"pizzeria://pedido/7/extra"` → `null`
 * - `"https://pedido/7"`, `"pizzeria://cliente/7"`, `null` → `null`
 */
fun idPedidoDesdeEnlace(enlace: String?): Int? {
    if (enlace == null) return null
    val uri: URI = try {
        URI(enlace)
    } catch (excepcion: URISyntaxException) {
        return null
    }
    if (uri.scheme != "pizzeria" || uri.host != "pedido") return null
    val segmentos: List<String> = uri.path.orEmpty().removePrefix("/").split("/")
    val id: Int? = if (segmentos.size == 1) segmentos.single().toIntOrNull() else null
    return id?.takeIf { valor: Int -> valor > 0 }
}
