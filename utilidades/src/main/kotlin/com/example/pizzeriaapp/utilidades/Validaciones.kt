package com.example.pizzeriaapp.utilidades

const val TELEFONO_PREDETERMINADO = "(000) 000-0000"
const val CORREO_PREDETERMINADO = "correo@invalido.com"
const val CODIGO_PAIS_DEFECTO = "56"

// Rango permitido para cantidades de pizzas o ingredientes adicionales
val RANGO_CANTIDAD = 1..100

// Formato estándar: nombre@dominio.com (dominio con al menos una extensión de 2+ letras)
private val REGEX_CORREO = Regex("""^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$""")

// Solo se permiten dígitos, espacios, paréntesis, guiones y un "+" inicial
private val REGEX_TELEFONO_CARACTERES = Regex("""^\+?[\d\s()-]+$""")

fun esCorreoValido(correo: String): Boolean = REGEX_CORREO.matches(correo.trim())

// Normaliza un teléfono al formato uniforme +CC (XXX) XXX-XXXX.
// Celulares chilenos (9 dígitos) quedan como +56 (XXX) XXX-XXX. Devuelve null si el formato no es válido.
fun formatearTelefono(entrada: String, codigoPais: String = CODIGO_PAIS_DEFECTO): String? {
    val limpio = entrada.trim()
    if (!REGEX_TELEFONO_CARACTERES.matches(limpio)) return null

    val digitos = limpio.filter { it.isDigit() }
    val (cc, nacional) = when (digitos.length) {
        9, 10 -> codigoPais to digitos
        11 -> if (digitos.startsWith(codigoPais)) codigoPais to digitos.drop(codigoPais.length) else return null
        12 -> digitos.take(2) to digitos.drop(2)
        else -> return null
    }
    return "+$cc (${nacional.take(3)}) ${nacional.substring(3, 6)}-${nacional.drop(6)}"
}

fun validarTelefono(entrada: String?): String =
    entrada?.let { formatearTelefono(it) } ?: TELEFONO_PREDETERMINADO

fun validarCorreo(entrada: String?): String =
    entrada?.trim()?.lowercase()?.takeIf { esCorreoValido(it) } ?: CORREO_PREDETERMINADO

// Valida una cantidad ingresada como texto (por ejemplo, desde un campo de formulario)
fun validarCantidad(texto: String): Int? = texto.trim().toIntOrNull()?.takeIf { it in RANGO_CANTIDAD }

// Convierte el texto ingresado en un costo válido; lanza IllegalArgumentException si no lo es
fun ingresarPrecio(texto: String): Int {
    val valor = texto.trim().toIntOrNull()
        ?: throw IllegalArgumentException("El costo '$texto' no es un número válido.")
    require(valor >= 0) { "El costo no puede ser negativo (ingresaste $valor)." }
    return valor
}

// Nombre de persona: 2 a 60 caracteres, solo letras (con tildes), espacios, apóstrofo y guion
private val REGEX_NOMBRE = Regex("""^[\p{L}][\p{L} '\-]{1,59}$""")

fun esNombreValido(nombre: String): Boolean = REGEX_NOMBRE.matches(nombre.trim())

// Normaliza espacios repetidos: "  ana   morales " -> "ana morales"
fun normalizarNombre(nombre: String): String = nombre.trim().split(Regex("\\s+")).joinToString(" ")

// Validación estricta para formularios: devuelve la lista de errores (vacía si todo es válido).
// A diferencia de validarTelefono/validarCorreo, no reemplaza datos inválidos por valores por defecto.
fun erroresDeCliente(nombre: String, telefono: String, correo: String): List<String> = buildList {
    if (!esNombreValido(nombre)) add("Ingresa un nombre válido (solo letras, 2 a 60 caracteres).")
    if (formatearTelefono(telefono) == null) add("Ingresa un teléfono válido, por ejemplo +56 9 1234 5678.")
    if (!esCorreoValido(correo)) add("Ingresa un correo válido, por ejemplo nombre@dominio.cl.")
}

// Dirección de entrega (semana 8): 5 a 120 caracteres y al menos un número (la numeración de la calle).
const val LARGO_MAXIMO_DIRECCION = 120
const val LARGO_MAXIMO_NOTAS = 200

fun errorDeDireccion(direccion: String): String? {
    val limpia = direccion.trim()
    return when {
        limpia.isEmpty() -> "Ingresa la dirección de entrega."
        limpia.length < 5 -> "La dirección es muy corta."
        limpia.length > LARGO_MAXIMO_DIRECCION -> "La dirección no puede superar $LARGO_MAXIMO_DIRECCION caracteres."
        limpia.none { it.isDigit() } -> "Incluye la numeración, por ejemplo «Av. Matta 1250»."
        else -> null
    }
}

fun errorDeNotas(notas: String): String? =
    if (notas.trim().length > LARGO_MAXIMO_NOTAS) "Las notas no pueden superar $LARGO_MAXIMO_NOTAS caracteres." else null

// Validación de los datos de entrega de un pedido. Ambos son opcionales en el Modelo (los pedidos
// antiguos no los tienen); si vienen, deben ser válidos.
fun erroresDeEntrega(direccion: String?, notas: String?): List<String> = listOfNotNull(
    direccion?.let { errorDeDireccion(it) },
    notas?.let { errorDeNotas(it) }
)
