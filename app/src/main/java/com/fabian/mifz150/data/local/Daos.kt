package com.fabian.mifz150.data.local

import androidx.room.Dao
import androidx.room.Delete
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
