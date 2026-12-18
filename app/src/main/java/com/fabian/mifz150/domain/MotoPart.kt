package com.fabian.mifz150.domain

/** Zonas de la FZ 150 2.0 que se pueden tocar en el dibujo de la moto. */
enum class MotoPart(val label: String, val description: String) {
    FRONT_WHEEL("Llanta delantera", "Llanta, rin y freno de disco delantero"),
    REAR_WHEEL("Llanta trasera", "Llanta, rin y freno trasero"),
    ENGINE("Motor", "Motor 149 cc monocilíndrico, aceite, bujía y válvulas"),
    CHAIN("Cadena", "Cadena, piñón y corona (kit de arrastre)"),
    BATTERY("Batería", "Batería y sistema eléctrico, debajo del sillín"),
    TANK("Tanque e inyección", "Tanque, filtro de aire e inyección"),
    FRONT_END("Suspensión y dirección", "Telescópicas, dirección y líquido de frenos"),
    LIGHTS("Luces", "Farola, direccionales y stop"),
    EXHAUST("Exhosto", "Exhosto, silenciador y empaque del múltiple"),
    GENERAL("Moto completa", "Revisiones generales, lavadas y presión de llantas"),
}
