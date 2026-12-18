package com.fabian.mifz150.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Muestra "279000" como "279.000" sin cambiar lo que se guarda. */
object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val formatted = format(digits)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val dotsBefore = (digits.length - 1) / 3 - (digits.length - offset - 1).coerceAtLeast(0) / 3
                return if (offset == 0) 0 else offset + dotsBefore.coerceAtLeast(0)
            }

            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset).count { it != '.' }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }

    fun format(digits: String): String =
        digits.reversed().chunked(3).joinToString(".").reversed()
}
