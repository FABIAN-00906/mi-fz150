package com.fabian.mifz150.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatos en español de Colombia: pesos sin decimales, kilómetros con punto de miles. */
object Format {
    val colombia: Locale = Locale.forLanguageTag("es-CO")

    private val number: NumberFormat = NumberFormat.getIntegerInstance(colombia)
    private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy", colombia)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", colombia)

    fun thousands(value: Long): String = synchronized(number) { number.format(value) }

    fun cop(value: Long): String = "$" + thousands(value)

    /** Un decimal, con coma: 1,8 o 95,3. */
    fun decimal(value: Double): String = String.format(colombia, "%.1f", value)

    fun km(value: Int): String = thousands(value.toLong()) + " km"

    fun date(value: LocalDate): String = value.format(shortDate).replace(".", "")

    fun monthYear(value: LocalDate): String =
        value.format(monthYear).replaceFirstChar { it.titlecase(colombia) }

    /** "en 3 días", "hoy", "hace 5 días". */
    fun relativeDays(days: Long): String = when {
        days == 0L -> "hoy"
        days == 1L -> "mañana"
        days == -1L -> "ayer"
        days > 0 -> "en $days días"
        else -> "hace ${-days} días"
    }

    /** Solo dígitos, para campos numéricos. */
    fun digitsOnly(input: String, maxLength: Int = 12): String = input.filter(Char::isDigit).take(maxLength)
}
