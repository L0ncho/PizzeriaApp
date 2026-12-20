package cl.duoc.pmy2201.pizzeria.util

import kotlin.reflect.KClass
import kotlin.reflect.KFunction
import kotlin.reflect.KProperty1
import kotlin.reflect.full.declaredMemberFunctions
import kotlin.reflect.full.memberProperties

/** Lista por reflection los nombres de las propiedades y los métodos de una clase. */
object AnalizadorClases {

    /** Retorna los nombres de las propiedades de [clase], incluidas las heredadas, en orden alfabético. */
    fun propiedadesDe(clase: KClass<*>): List<String> =
        clase.memberProperties
            .map { propiedad: KProperty1<out Any, *> -> propiedad.name }
            .sorted()

    /** Retorna los nombres de las funciones declaradas en [clase], sin las heredadas, en orden alfabético. */
    fun metodosDe(clase: KClass<*>): List<String> =
        clase.declaredMemberFunctions
            .map { funcion: KFunction<*> -> funcion.name }
            .sorted()
}
