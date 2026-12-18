package com.fabian.mifz150.ui.garage

import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.RiderEntity
import java.time.LocalDate

val BloodTypes = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")
val LicenseCategories = listOf("A1", "A2", "B1", "C1")

private fun String.clean(): String? = trim().takeIf { it.isNotEmpty() }

/** Datos del dueño tal como se escriben en el formulario. */
data class RiderForm(
    val name: String = "",
    val nickname: String = "",
    val documentId: String = "",
    val phone: String = "",
    val bloodType: String? = null,
    val licenseNumber: String = "",
    val licenseCategory: String? = "A2",
    val licenseExpiresOn: LocalDate? = null,
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
) {
    val isValid: Boolean get() = name.isNotBlank()

    fun toEntity() = RiderEntity(
        name = name.trim(),
        nickname = nickname.clean(),
        documentId = documentId.clean(),
        phone = phone.clean(),
        bloodType = bloodType,
        licenseNumber = licenseNumber.clean(),
        licenseCategory = licenseCategory,
        licenseExpiresOn = licenseExpiresOn,
        emergencyContactName = emergencyContactName.clean(),
        emergencyContactPhone = emergencyContactPhone.clean(),
    )

    companion object {
        fun from(e: RiderEntity) = RiderForm(
            name = e.name,
            nickname = e.nickname.orEmpty(),
            documentId = e.documentId.orEmpty(),
            phone = e.phone.orEmpty(),
            bloodType = e.bloodType,
            licenseNumber = e.licenseNumber.orEmpty(),
            licenseCategory = e.licenseCategory,
            licenseExpiresOn = e.licenseExpiresOn,
            emergencyContactName = e.emergencyContactName.orEmpty(),
            emergencyContactPhone = e.emergencyContactPhone.orEmpty(),
        )
    }
}

/** Datos de la moto y de la licencia de tránsito tal como se escriben en el formulario. */
data class MotoForm(
    val line: String = "FZ 150 2.0",
    val modelYear: String = "2020",
    val color: String = "",
    val plate: String = "",
    val odometerKm: String = "",
    val engineNumber: String = "",
    val chassisNumber: String = "",
    val vin: String = "",
    val purchasedOn: LocalDate? = null,
    val transitLicenseNumber: String = "",
    val registeredOn: LocalDate? = null,
    val licenseIssuedOn: LocalDate? = null,
    val transitAuthority: String = "",
    val serviceType: String = "Particular",
    val vehicleClass: String = "Motocicleta",
    val bodyType: String = "Sin carrocería",
    val fuel: String = "Gasolina",
    val ownerName: String = "",
    val ownerDocument: String = "",
) {
    val normalizedPlate: String get() = plate.uppercase().filter { it.isLetterOrDigit() }

    /** Placa de moto en Colombia: tres letras, dos números y una letra (ABC12D). */
    val plateError: String?
        get() = if (plate.isNotBlank() && !PLATE_REGEX.matches(normalizedPlate)) "Debe ser como ABC12D" else null

    val yearError: String?
        get() = modelYear.toIntOrNull().let { if (it == null || it !in 1990..2100) "Año inválido" else null }

    val isValid: Boolean get() = plateError == null && yearError == null

    fun toEntity(base: MotorcycleEntity = MotorcycleEntity()) = base.copy(
        line = line.trim().ifEmpty { "FZ 150 2.0" },
        modelYear = modelYear.toIntOrNull() ?: base.modelYear,
        color = color.clean(),
        plate = normalizedPlate.ifEmpty { null },
        odometerKm = odometerKm.toIntOrNull() ?: base.odometerKm,
        engineNumber = engineNumber.clean()?.uppercase(),
        chassisNumber = chassisNumber.clean()?.uppercase(),
        vin = vin.clean()?.uppercase(),
        purchasedOn = purchasedOn,
        transitLicenseNumber = transitLicenseNumber.clean(),
        registeredOn = registeredOn,
        licenseIssuedOn = licenseIssuedOn,
        transitAuthority = transitAuthority.clean(),
        serviceType = serviceType.clean(),
        vehicleClass = vehicleClass.clean(),
        bodyType = bodyType.clean(),
        fuel = fuel.clean(),
        ownerName = ownerName.clean(),
        ownerDocument = ownerDocument.clean(),
    )

    companion object {
        private val PLATE_REGEX = Regex("^[A-Z]{3}[0-9]{2}[A-Z]?$")

        fun from(e: MotorcycleEntity) = MotoForm(
            line = e.line,
            modelYear = e.modelYear.toString(),
            color = e.color.orEmpty(),
            plate = e.plate.orEmpty(),
            odometerKm = e.odometerKm.toString(),
            engineNumber = e.engineNumber.orEmpty(),
            chassisNumber = e.chassisNumber.orEmpty(),
            vin = e.vin.orEmpty(),
            purchasedOn = e.purchasedOn,
            transitLicenseNumber = e.transitLicenseNumber.orEmpty(),
            registeredOn = e.registeredOn,
            licenseIssuedOn = e.licenseIssuedOn,
            transitAuthority = e.transitAuthority.orEmpty(),
            serviceType = e.serviceType.orEmpty(),
            vehicleClass = e.vehicleClass.orEmpty(),
            bodyType = e.bodyType.orEmpty(),
            fuel = e.fuel.orEmpty(),
            ownerName = e.ownerName.orEmpty(),
            ownerDocument = e.ownerDocument.orEmpty(),
        )
    }
}
