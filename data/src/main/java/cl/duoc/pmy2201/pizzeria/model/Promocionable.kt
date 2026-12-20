package cl.duoc.pmy2201.pizzeria.model

import kotlin.reflect.full.hasAnnotation

/**
 * Marca las clases de pizza que reciben la promoción especial (ver [PERIODO_PROMOCION]).
 * Se conserva en tiempo de ejecución para que [esPromocionable] la lea por reflection.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class Promocionable

/** Indica si la clase de [producto] está marcada con [Promocionable]. */
fun esPromocionable(producto: Producto): Boolean = producto::class.hasAnnotation<Promocionable>()
