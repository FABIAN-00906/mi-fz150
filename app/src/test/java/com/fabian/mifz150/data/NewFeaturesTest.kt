package com.fabian.mifz150.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fabian.mifz150.data.local.AttachmentEntity
import com.fabian.mifz150.data.local.AttachmentOwner
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.data.local.RiderEntity
import com.fabian.mifz150.data.repository.BackupData
import com.fabian.mifz150.data.repository.BackupRepository
import com.fabian.mifz150.data.repository.FuelRepository
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.InvalidBackupException
import com.fabian.mifz150.data.repository.OdometerRepository
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class NewFeaturesTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneId.of("America/Bogota")).toInstant(), ZoneId.of("America/Bogota"))
    private lateinit var context: Context
    private lateinit var db: MiFzDatabase
    private lateinit var odometer: OdometerRepository
    private lateinit var garage: GarageRepository
    private lateinit var fuel: FuelRepository
    private lateinit var photos: File
    private lateinit var backup: BackupRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MiFzDatabase::class.java).allowMainThreadQueries().build()
        odometer = OdometerRepository(db, clock)
        garage = GarageRepository(db, odometer, clock)
        fuel = FuelRepository(db, odometer, clock)
        photos = File(context.filesDir, "photos-test").apply { deleteRecursively(); mkdirs() }
        backup = BackupRepository(db) { photos }
    }

    @After
    fun tearDown() {
        db.close()
        photos.deleteRecursively()
    }

    private suspend fun onboard(km: Int = 10_000) =
        garage.completeOnboarding(RiderEntity(name = "Fabián"), MotorcycleEntity(odometerKm = km, plate = "ABC12D"))

    @Test
    fun `tanquear sube el kilometraje y alimenta el estimado`() = runTest {
        onboard(10_000)
        fuel.save(FuelEntity(date = today, odometerKm = 10_250, gallons = 2.5, totalCop = 40_000))
        assertThat(garage.odometerKm.first()).isEqualTo(10_250)
        assertThat(odometer.currentEstimate().lastKnownKm).isEqualTo(10_250)

        val id = fuel.fills.first().single().id
        val edited = fuel.save(FuelEntity(id = id, date = today, odometerKm = 10_250, gallons = 2.0, totalCop = 32_000))
        assertThat(edited).isEqualTo(id)
        assertThat(fuel.fills.first().single().gallons).isEqualTo(2.0)
    }

    @Test
    fun `una tanqueada vieja no baja el kilometraje`() = runTest {
        onboard(10_000)
        fuel.save(FuelEntity(date = today.minusDays(20), odometerKm = 9_500, gallons = 3.0, totalCop = 48_000))
        assertThat(garage.odometerKm.first()).isEqualTo(10_000)
    }

    @Test
    fun `la copia de seguridad vuelve con datos y fotos`() = runTest {
        onboard(10_000)
        db.purchaseDao().upsert(PurchaseEntity(name = "Llanta", brand = "Kasarena", priceCop = 279_000, date = today))
        fuel.save(FuelEntity(date = today, odometerKm = 10_100, gallons = 1.5, totalCop = 24_000))
        File(photos, "foto1.jpg").writeBytes(byteArrayOf(1, 2, 3))
        db.attachmentDao().insert(AttachmentEntity(ownerType = AttachmentOwner.PURCHASE, ownerId = 1, fileName = "foto1.jpg", createdOn = today))

        val out = ByteArrayOutputStream()
        backup.export(out)

        // Se borra todo y se restaura.
        db.clearAllTables()
        photos.listFiles()?.forEach { it.delete() }
        val restored = backup.restore(ByteArrayInputStream(out.toByteArray()))

        assertThat(restored.purchases.single().brand).isEqualTo("Kasarena")
        assertThat(garage.odometerKm.first()).isEqualTo(10_100)
        assertThat(fuel.fills.first()).hasSize(1)
        assertThat(File(photos, "foto1.jpg").readBytes()).isEqualTo(byteArrayOf(1, 2, 3))
    }

    @Test
    fun `una copia danada no toca los datos actuales`() = runTest {
        onboard(10_000)
        val bad = ByteArrayOutputStream().also { bytes ->
            ZipOutputStream(bytes).use { zip ->
                zip.putNextEntry(ZipEntry(BackupRepository.DATA_ENTRY))
                zip.write(BackupRepository.json.encodeToString(BackupData.serializer(), BackupData()).toByteArray())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry(BackupRepository.PHOTOS_PREFIX + "../../databases/x"))
                zip.write(byteArrayOf(9))
                zip.closeEntry()
            }
        }
        assertThrows(InvalidBackupException::class.java) {
            kotlinx.coroutines.runBlocking { backup.restore(ByteArrayInputStream(bad.toByteArray())) }
        }
        assertThat(garage.odometerKm.first()).isEqualTo(10_000)

        assertThrows(InvalidBackupException::class.java) {
            kotlinx.coroutines.runBlocking { backup.restore(ByteArrayInputStream("no soy un zip".toByteArray())) }
        }
        assertThrows(InvalidBackupException::class.java) { BackupRepository.parse("{\"format\": 99}") }
        assertThrows(InvalidBackupException::class.java) { BackupRepository.parse("{ roto") }
    }
}
