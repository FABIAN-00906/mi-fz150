package com.fabian.mifz150.domain

/** Cómo se pinta la moto en la pantalla de inicio. */
enum class MotoStyle(val label: String) { REAL("Realista"), NEON("Neón") }

/** Colores de pintura de la FZ 150 2.0 (aproximados) para el modo realista. */
enum class MotoPaint(val label: String, val argb: Long) {
    BLUE("Azul", 0xFF1D4ED8),
    BLACK("Negro", 0xFF23262D),
    RED("Rojo", 0xFFC8102E),
    WHITE("Blanco", 0xFFE7EAF0),
    GRAY("Gris", 0xFF6B7280),
    GREEN("Verde", 0xFF2F7D4A),
    ;

    val next: MotoPaint get() = entries[(ordinal + 1) % entries.size]

    companion object {
        /** El color anotado en la tarjeta de propiedad ("Azul", "negro mate"...), si se reconoce. */
        fun fromColorName(name: String?): MotoPaint? {
            val text = name?.lowercase()?.trim().orEmpty()
            if (text.isEmpty()) return null
            return when {
                "azul" in text -> BLUE
                "negr" in text -> BLACK
                "roj" in text -> RED
                "blanc" in text -> WHITE
                "gris" in text || "plat" in text -> GRAY
                "verde" in text -> GREEN
                else -> null
            }
        }
    }
}

data class MotoLook(val style: MotoStyle = MotoStyle.REAL, val paint: MotoPaint? = null) {
    /** Si no se escogió pintura, se usa el color de la moto, y si no, azul Yamaha. */
    fun paintFor(colorName: String?): MotoPaint = paint ?: MotoPaint.fromColorName(colorName) ?: MotoPaint.BLUE
}
