package com.fabian.mifz150.domain

/**
 * Cosas que se le hacen a la moto, con intervalos sugeridos para una FZ 150 2.0.
 * Los intervalos se pueden cambiar en la app; estos son solo los valores iniciales.
 */
enum class MaintenanceType(
    val label: String,
    val part: MotoPart,
    val defaultIntervalKm: Int?,
    val defaultIntervalDays: Int?,
) {
    OIL_CHANGE("Cambio de aceite", MotoPart.ENGINE, 1_500, 90),
    SPARK_PLUG("Cambio de bujía", MotoPart.ENGINE, 8_000, null),
    VALVE_ADJUST("Calibración de válvulas", MotoPart.ENGINE, 6_000, null),
    ENGINE_WORK("Trabajo de motor", MotoPart.ENGINE, null, null),

    AIR_FILTER("Filtro de aire", MotoPart.TANK, 5_000, null),
    INJECTOR_CLEAN("Limpieza de inyector y cuerpo de aceleración", MotoPart.TANK, 10_000, null),

    CHAIN_TENSION("Tensión de cadena", MotoPart.CHAIN, 500, 15),
    CHAIN_LUBE("Lubricación de cadena", MotoPart.CHAIN, 500, 15),
    DRIVE_KIT("Kit de arrastre", MotoPart.CHAIN, 15_000, null),

    FRONT_TIRE("Cambio de llanta delantera", MotoPart.FRONT_WHEEL, 15_000, 1_460),
    FRONT_BRAKE("Pastillas de freno delantero", MotoPart.FRONT_WHEEL, 8_000, null),

    REAR_TIRE("Cambio de llanta trasera", MotoPart.REAR_WHEEL, 12_000, 1_460),
    REAR_BRAKE("Freno trasero", MotoPart.REAR_WHEEL, 10_000, null),

    BATTERY_CHANGE("Cambio de batería", MotoPart.BATTERY, null, 730),
    ELECTRICAL("Revisión eléctrica", MotoPart.BATTERY, null, null),

    FORK_OIL("Aceite de telescópicas", MotoPart.FRONT_END, 15_000, 730),
    BRAKE_FLUID("Líquido de frenos", MotoPart.FRONT_END, null, 730),
    STEERING("Cunas de dirección", MotoPart.FRONT_END, null, null),

    BULBS("Bombillos y luces", MotoPart.LIGHTS, null, null),

    EXHAUST_CHECK("Revisión de exhosto y empaque", MotoPart.EXHAUST, null, null),

    MECHANIC_VISIT("Revisión en el taller", MotoPart.GENERAL, 3_000, 120),
    TIRE_PRESSURE("Presión de llantas", MotoPart.GENERAL, null, 15),
    WASH("Lavada", MotoPart.GENERAL, null, 15),
    OTHER("Otro", MotoPart.GENERAL, null, null),
    ;

    val defaultInterval: ServiceInterval get() = ServiceInterval(defaultIntervalKm, defaultIntervalDays)

    companion object {
        fun forPart(part: MotoPart): List<MaintenanceType> = entries.filter { it.part == part }
    }
}

/** Cada cuánto se debe repetir algo. Cualquiera de los dos límites que llegue primero manda. */
data class ServiceInterval(val km: Int?, val days: Int?) {
    val isEmpty: Boolean get() = km == null && days == null
}
