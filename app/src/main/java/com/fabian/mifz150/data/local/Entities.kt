@file:UseSerializers(LocalDateSerializer::class)

package com.fabian.mifz150.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.MotoPart
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import java.time.LocalDate

/** El dueño de la moto. Siempre hay uno solo, con id 1. */
@Serializable
@Entity(tableName = "rider")
data class RiderEntity(
    @PrimaryKey val id: Int = SINGLE_ID,
    val name: String,
    val nickname: String? = null,
    val documentId: String? = null,
    val phone: String? = null,
    val bloodType: String? = null,
    val licenseNumber: String? = null,
    val licenseCategory: String? = "A2",
    val licenseExpiresOn: LocalDate? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
) {
    companion object { const val SINGLE_ID = 1 }
}

/**
 * La moto, con los datos de la licencia de tránsito (tarjeta de propiedad).
 * Siempre hay una sola, con id 1.
 */
@Serializable
@Entity(tableName = "motorcycle")
data class MotorcycleEntity(
    @PrimaryKey val id: Int = SINGLE_ID,
    val brand: String = "Yamaha",
    val line: String = "FZ 150 2.0",
    val modelYear: Int = 2020,
    val displacementCc: Int = 149,
    val color: String? = null,
    val plate: String? = null,
    val engineNumber: String? = null,
    val chassisNumber: String? = null,
    val vin: String? = null,
    val purchasedOn: LocalDate? = null,
    val odometerKm: Int = 0,
    val odometerUpdatedOn: LocalDate? = null,
    // Licencia de tránsito
    val transitLicenseNumber: String? = null,
    val registeredOn: LocalDate? = null,
    val licenseIssuedOn: LocalDate? = null,
    val transitAuthority: String? = null,
    val serviceType: String? = "Particular",
    val vehicleClass: String? = "Motocicleta",
    val bodyType: String? = "Sin carrocería",
    val fuel: String? = "Gasolina",
    val ownerName: String? = null,
    val ownerDocument: String? = null,
) {
    companion object { const val SINGLE_ID = 1 }
}

@Serializable
@Entity(tableName = "maintenance", indices = [Index("type"), Index("date")])
data class MaintenanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: MaintenanceType,
    val date: LocalDate,
    val odometerKm: Int? = null,
    val costCop: Long? = null,
    val place: String? = null,
    val notes: String? = null,
)

@Serializable
@Entity(tableName = "purchase", indices = [Index("date")])
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String? = null,
    val part: MotoPart? = null,
    val priceCop: Long,
    val date: LocalDate,
    val store: String? = null,
    val notes: String? = null,
)

enum class PlanKind { WISH, TODO }

/** Cosas que quiero comprar o que tengo pendientes por hacerle a la moto. */
@Serializable
@Entity(tableName = "plan_item", indices = [Index("kind"), Index("done")])
data class PlanItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: PlanKind,
    val title: String,
    val part: MotoPart? = null,
    val estimatedCostCop: Long? = null,
    /** 0 baja, 1 media, 2 alta. */
    val priority: Int = 1,
    val done: Boolean = false,
    val createdOn: LocalDate,
    val completedOn: LocalDate? = null,
    val notes: String? = null,
)

@Serializable
@Entity(tableName = "document")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: DocumentType,
    val number: String? = null,
    val issuer: String? = null,
    val issuedOn: LocalDate? = null,
    val expiresOn: LocalDate? = null,
    val costCop: Long? = null,
    val notes: String? = null,
)

/** Intervalo personalizado para un tipo de mantenimiento. Si no hay fila, se usa el de fábrica. */
@Serializable
@Entity(tableName = "interval_override")
data class IntervalOverrideEntity(
    @PrimaryKey val type: MaintenanceType,
    @ColumnInfo(name = "interval_km") val intervalKm: Int?,
    @ColumnInfo(name = "interval_days") val intervalDays: Int?,
)

/** Una tanqueada. El consumo se calcula entre tanqueadas con tanque lleno. */
@Serializable
@Entity(tableName = "fuel", indices = [Index("date"), Index("odometerKm")])
data class FuelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val odometerKm: Int,
    val gallons: Double,
    val totalCop: Long,
    val fullTank: Boolean = true,
    val station: String? = null,
    val notes: String? = null,
)

/** Cada vez que se anota el kilometraje, para estimar cuánto se rueda al día. */
@Serializable
@Entity(tableName = "odometer_reading", indices = [Index("date")])
data class OdometerReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val km: Int,
)

/** De quién es una foto. MOTO son las fotos de la licencia de tránsito (id 1). */
enum class AttachmentOwner { DOCUMENT, PURCHASE, MAINTENANCE, FUEL, MOTO }

/** Foto guardada en la carpeta privada de la app (`files/photos/fileName`). */
@Serializable
@Entity(tableName = "attachment", indices = [Index("ownerType", "ownerId")])
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: AttachmentOwner,
    val ownerId: Long,
    val fileName: String,
    val createdOn: LocalDate,
)
