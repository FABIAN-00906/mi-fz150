package com.fabian.mifz150.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        RiderEntity::class,
        MotorcycleEntity::class,
        MaintenanceEntity::class,
        PurchaseEntity::class,
        PlanItemEntity::class,
        DocumentEntity::class,
        IntervalOverrideEntity::class,
        FuelEntity::class,
        OdometerReadingEntity::class,
        AttachmentEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
@TypeConverters(Converters::class)
abstract class MiFzDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun planDao(): PlanDao
    abstract fun documentDao(): DocumentDao
    abstract fun fuelDao(): FuelDao
    abstract fun odometerDao(): OdometerDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val NAME = "mi_fz.db"

        fun build(context: Context): MiFzDatabase =
            Room.databaseBuilder(context, MiFzDatabase::class.java, NAME).build()
    }
}
