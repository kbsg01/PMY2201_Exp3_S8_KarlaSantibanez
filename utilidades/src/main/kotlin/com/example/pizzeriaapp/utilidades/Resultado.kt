package com.example.pizzeriaapp.utilidades

// Manejo de errores común a todos los módulos: una operación devuelve Exito o Error
// en lugar de lanzar excepciones hasta la interfaz.
sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>
    data class Error(val mensajes: List<String>) : Resultado<Nothing> {
        constructor(mensaje: String) : this(listOf(mensaje))
    }
}

// Ejecuta un bloque y convierte las excepciones de validación (require / IllegalArgument / IllegalState)
// en un Resultado.Error con un mensaje legible.
inline fun <T> intentar(bloque: () -> T): Resultado<T> =
    try {
        Resultado.Exito(bloque())
    } catch (e: IllegalArgumentException) {
        Resultado.Error(e.message ?: "Dato inválido.")
    } catch (e: IllegalStateException) {
        Resultado.Error(e.message ?: "Operación no permitida.")
    }

inline fun <T, R> Resultado<T>.mapear(transformar: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(transformar(valor))
    is Resultado.Error -> this
}
