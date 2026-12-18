package com.fabian.mifz150.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.fabian.mifz150.domain.MaintenanceType
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM rider WHERE id = 1")
    fun observeRider(): Flow<RiderEntity?>

    @Query("SELECT * FROM motorcycle WHERE id = 1")
    fun observeMotorcycle(): Flow<MotorcycleEntity?>

    @Query("SELECT * FROM motorcycle WHERE id = 1")
    suspend fun getMotorcycle(): MotorcycleEntity?

    @Query("SELECT * FROM rider WHERE id = 1")
    suspend fun getRider(): RiderEntity?

    @Upsert suspend fun upsertRider(rider: RiderEntity)
    @Upsert suspend fun upsertMotorcycle(moto: MotorcycleEntity)
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<MaintenanceEntity>>

    @Query("SELECT * FROM maintenance ORDER BY date DESC, id DESC")
    suspend fun getAll(): List<MaintenanceEntity>

    @Query("SELECT * FROM maintenance WHERE id = :id")
    suspend fun get(id: Long): MaintenanceEntity?

    @Query("SELECT * FROM maintenance WHERE type = :type ORDER BY date DESC, id DESC LIMIT 1")
    suspend fun latestOf(type: MaintenanceType): MaintenanceEntity?

    @Upsert suspend fun upsert(record: MaintenanceEntity): Long
    @Delete suspend fun delete(record: MaintenanceEntity)

    @Query("SELECT * FROM interval_override")
    fun observeOverrides(): Flow<List<IntervalOverrideEntity>>

    @Query("SELECT * FROM interval_override")
    suspend fun getOverrides(): List<IntervalOverrideEntity>

    @Upsert suspend fun upsertOverride(override: IntervalOverrideEntity)

    @Query("DELETE FROM interval_override WHERE type = :type")
    suspend fun deleteOverride(type: MaintenanceType)
}

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchase ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchase WHERE id = :id")
    suspend fun get(id: Long): PurchaseEntity?

    @Upsert suspend fun upsert(purchase: PurchaseEntity): Long
    @Delete suspend fun delete(purchase: PurchaseEntity)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM plan_item ORDER BY done ASC, priority DESC, createdOn DESC, id DESC")
    fun observeAll(): Flow<List<PlanItemEntity>>

    @Query("SELECT * FROM plan_item WHERE id = :id")
    suspend fun get(id: Long): PlanItemEntity?

    @Upsert suspend fun upsert(item: PlanItemEntity): Long
    @Delete suspend fun delete(item: PlanItemEntity)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM document ORDER BY expiresOn IS NULL, expiresOn ASC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM document")
    suspend fun getAll(): List<DocumentEntity>

    @Query("SELECT * FROM document WHERE id = :id")
    suspend fun get(id: Long): DocumentEntity?

    @Upsert suspend fun upsert(document: DocumentEntity): Long
    @Delete suspend fun delete(document: DocumentEntity)
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuel ORDER BY odometerKm DESC, date DESC, id DESC")
    fun observeAll(): Flow<List<FuelEntity>>

    @Query("SELECT * FROM fuel WHERE id = :id")
    suspend fun get(id: Long): FuelEntity?

    @Upsert suspend fun upsert(fuel: FuelEntity): Long
    @Delete suspend fun delete(fuel: FuelEntity)
}

@Dao
interface OdometerDao {
    @Query("SELECT * FROM odometer_reading ORDER BY date ASC, km ASC")
    fun observeAll(): Flow<List<OdometerReadingEntity>>

    @Query("SELECT * FROM odometer_reading ORDER BY date ASC, km ASC")
    suspend fun getAll(): List<OdometerReadingEntity>

    @Insert suspend fun insert(reading: OdometerReadingEntity): Long
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachment WHERE ownerType = :type AND ownerId = :ownerId ORDER BY id")
    fun observe(type: AttachmentOwner, ownerId: Long): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachment WHERE ownerType = :type AND ownerId = :ownerId")
    suspend fun getFor(type: AttachmentOwner, ownerId: Long): List<AttachmentEntity>

    @Query("SELECT * FROM attachment")
    suspend fun getAll(): List<AttachmentEntity>

    @Insert suspend fun insert(attachment: AttachmentEntity): Long
    @Delete suspend fun delete(attachment: AttachmentEntity)
}

/** Lecturas y borrados de toda la base, para la copia de seguridad. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM rider") suspend fun riders(): List<RiderEntity>
    @Query("SELECT * FROM motorcycle") suspend fun motorcycles(): List<MotorcycleEntity>
    @Query("SELECT * FROM maintenance") suspend fun maintenance(): List<MaintenanceEntity>
    @Query("SELECT * FROM purchase") suspend fun purchases(): List<PurchaseEntity>
    @Query("SELECT * FROM plan_item") suspend fun planItems(): List<PlanItemEntity>
    @Query("SELECT * FROM document") suspend fun documents(): List<DocumentEntity>
    @Query("SELECT * FROM interval_override") suspend fun overrides(): List<IntervalOverrideEntity>
    @Query("SELECT * FROM fuel") suspend fun fuel(): List<FuelEntity>
    @Query("SELECT * FROM odometer_reading") suspend fun odometer(): List<OdometerReadingEntity>
    @Query("SELECT * FROM attachment") suspend fun attachments(): List<AttachmentEntity>

    @Query("DELETE FROM rider") suspend fun clearRiders()
    @Query("DELETE FROM motorcycle") suspend fun clearMotorcycles()
    @Query("DELETE FROM maintenance") suspend fun clearMaintenance()
    @Query("DELETE FROM purchase") suspend fun clearPurchases()
    @Query("DELETE FROM plan_item") suspend fun clearPlanItems()
    @Query("DELETE FROM document") suspend fun clearDocuments()
    @Query("DELETE FROM interval_override") suspend fun clearOverrides()
    @Query("DELETE FROM fuel") suspend fun clearFuel()
    @Query("DELETE FROM odometer_reading") suspend fun clearOdometer()
    @Query("DELETE FROM attachment") suspend fun clearAttachments()

    @Insert suspend fun insertRiders(items: List<RiderEntity>)
    @Insert suspend fun insertMotorcycles(items: List<MotorcycleEntity>)
    @Insert suspend fun insertMaintenance(items: List<MaintenanceEntity>)
    @Insert suspend fun insertPurchases(items: List<PurchaseEntity>)
    @Insert suspend fun insertPlanItems(items: List<PlanItemEntity>)
    @Insert suspend fun insertDocuments(items: List<DocumentEntity>)
    @Insert suspend fun insertOverrides(items: List<IntervalOverrideEntity>)
    @Insert suspend fun insertFuel(items: List<FuelEntity>)
    @Insert suspend fun insertOdometer(items: List<OdometerReadingEntity>)
    @Insert suspend fun insertAttachments(items: List<AttachmentEntity>)
}
