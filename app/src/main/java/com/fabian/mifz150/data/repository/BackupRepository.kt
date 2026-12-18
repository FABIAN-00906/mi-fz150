package com.fabian.mifz150.data.repository

import androidx.room.withTransaction
import com.fabian.mifz150.data.local.AttachmentEntity
import com.fabian.mifz150.data.local.DocumentEntity
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.data.local.IntervalOverrideEntity
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.OdometerReadingEntity
import com.fabian.mifz150.data.local.PlanItemEntity
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.data.local.RiderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Todo lo que guarda la app, en un solo objeto. */
@Serializable
data class BackupData(
    val format: Int = BackupRepository.FORMAT,
    val riders: List<RiderEntity> = emptyList(),
    val motorcycles: List<MotorcycleEntity> = emptyList(),
    val maintenance: List<MaintenanceEntity> = emptyList(),
    val purchases: List<PurchaseEntity> = emptyList(),
    val planItems: List<PlanItemEntity> = emptyList(),
    val documents: List<DocumentEntity> = emptyList(),
    val intervalOverrides: List<IntervalOverrideEntity> = emptyList(),
    val fuel: List<FuelEntity> = emptyList(),
    val odometerReadings: List<OdometerReadingEntity> = emptyList(),
    val attachments: List<AttachmentEntity> = emptyList(),
)

class InvalidBackupException(message: String) : Exception(message)

/**
 * Copia de seguridad en un .zip: `backup.json` con todos los datos y `photos/` con las fotos.
 * Restaurar reemplaza todo lo que hay en la app.
 */
class BackupRepository(
    private val db: MiFzDatabase,
    private val photosDir: () -> File,
) {
    private val dao = db.backupDao()

    suspend fun snapshot(): BackupData = db.withTransaction {
        BackupData(
            riders = dao.riders(),
            motorcycles = dao.motorcycles(),
            maintenance = dao.maintenance(),
            purchases = dao.purchases(),
            planItems = dao.planItems(),
            documents = dao.documents(),
            intervalOverrides = dao.overrides(),
            fuel = dao.fuel(),
            odometerReadings = dao.odometer(),
            attachments = dao.attachments(),
        )
    }

    suspend fun export(output: OutputStream) {
        val data = snapshot()
        withContext(Dispatchers.IO) {
            ZipOutputStream(output.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(DATA_ENTRY))
                zip.write(json.encodeToString(BackupData.serializer(), data).toByteArray())
                zip.closeEntry()
                data.attachments.map { it.fileName }.distinct().forEach { name ->
                    val file = File(photosDir(), name)
                    if (file.isFile) {
                        zip.putNextEntry(ZipEntry(PHOTOS_PREFIX + name))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    /** Lee la copia y, solo si es válida, reemplaza los datos y las fotos de la app. */
    suspend fun restore(input: InputStream): BackupData {
        val staging = withContext(Dispatchers.IO) { File(photosDir().parentFile, "restore-staging").apply { deleteRecursively(); mkdirs() } }
        try {
            val data = withContext(Dispatchers.IO) {
                try {
                    readZip(input, staging)
                } catch (e: ZipException) {
                    throw InvalidBackupException("El archivo está dañado: ${e.message}")
                }
            }
            db.withTransaction {
                dao.clearAttachments(); dao.clearOdometer(); dao.clearFuel(); dao.clearOverrides()
                dao.clearDocuments(); dao.clearPlanItems(); dao.clearPurchases(); dao.clearMaintenance()
                dao.clearMotorcycles(); dao.clearRiders()
                dao.insertRiders(data.riders)
                dao.insertMotorcycles(data.motorcycles)
                dao.insertMaintenance(data.maintenance)
                dao.insertPurchases(data.purchases)
                dao.insertPlanItems(data.planItems)
                dao.insertDocuments(data.documents)
                dao.insertOverrides(data.intervalOverrides)
                dao.insertFuel(data.fuel)
                dao.insertOdometer(data.odometerReadings)
                dao.insertAttachments(data.attachments)
            }
            withContext(Dispatchers.IO) {
                val photos = photosDir()
                photos.listFiles()?.forEach { it.delete() }
                staging.listFiles()?.forEach { it.copyTo(File(photos, it.name), overwrite = true) }
            }
            return data
        } finally {
            withContext(Dispatchers.IO) { staging.deleteRecursively() }
        }
    }

    private fun readZip(input: InputStream, staging: File): BackupData {
        var data: BackupData? = null
        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name
                when {
                    name == DATA_ENTRY -> data = parse(zip.readBytes().decodeToString())
                    name.startsWith(PHOTOS_PREFIX) -> {
                        val fileName = name.removePrefix(PHOTOS_PREFIX)
                        if (!SAFE_NAME.matches(fileName)) throw InvalidBackupException("Archivo no válido en la copia: $name")
                        File(staging, fileName).outputStream().use { zip.copyTo(it) }
                    }
                }
            }
        }
        return data ?: throw InvalidBackupException("El archivo no es una copia de Mi FZ")
    }

    companion object {
        const val FORMAT = 1
        const val DATA_ENTRY = "backup.json"
        const val PHOTOS_PREFIX = "photos/"
        private val SAFE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,99}$")

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

        fun parse(text: String): BackupData {
            val data = try {
                json.decodeFromString(BackupData.serializer(), text)
            } catch (e: IllegalArgumentException) {
                throw InvalidBackupException("La copia está dañada: ${e.message}")
            }
            if (data.format > FORMAT) throw InvalidBackupException("La copia es de una versión más nueva de la app")
            if (data.attachments.any { !SAFE_NAME.matches(it.fileName) }) throw InvalidBackupException("La copia trae fotos con nombres no válidos")
            return data
        }
    }
}
