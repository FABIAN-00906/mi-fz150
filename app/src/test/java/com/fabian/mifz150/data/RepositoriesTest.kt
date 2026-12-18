package com.fabian.mifz150.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.local.MiFzDatabase
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.PlanItemEntity
import com.fabian.mifz150.data.local.PlanKind
import com.fabian.mifz150.data.local.RiderEntity
import com.fabian.mifz150.data.repository.GarageRepository
import com.fabian.mifz150.data.repository.MaintenanceRepository
import com.fabian.mifz150.data.repository.OdometerRepository
import com.fabian.mifz150.data.repository.ShoppingRepository
import com.fabian.mifz150.domain.DueState
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.domain.ServiceInterval
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class RepositoriesTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneId.of("America/Bogota")).toInstant(), ZoneId.of("America/Bogota"))
    private lateinit var db: MiFzDatabase
    private lateinit var garage: GarageRepository
    private lateinit var maintenance: MaintenanceRepository
    private lateinit var shopping: ShoppingRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MiFzDatabase::class.java).allowMainThreadQueries().build()
        val odometer = OdometerRepository(db, clock)
        garage = GarageRepository(db, odometer, clock)
        maintenance = MaintenanceRepository(db, odometer, clock)
        shopping = ShoppingRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun onboard(km: Int = 10_000) =
        garage.completeOnboarding(RiderEntity(name = "Fabián"), MotorcycleEntity(odometerKm = km, plate = "ABC12D"))

    @Test
    fun `la bienvenida deja la app configurada`() = runTest {
        assertThat(garage.isSetUp.first()).isFalse()
        onboard()
        assertThat(garage.isSetUp.first()).isTrue()
        assertThat(garage.motorcycle.first()!!.odometerUpdatedOn).isEqualTo(today)
    }

    @Test
    fun `registrar un mantenimiento con mas kilometros sube el odometro`() = runTest {
        onboard(10_000)
        maintenance.save(MaintenanceEntity(type = MaintenanceType.OIL_CHANGE, date = today, odometerKm = 10_450, costCop = 45_000))
        assertThat(garage.odometerKm.first()).isEqualTo(10_450)

        maintenance.save(MaintenanceEntity(type = MaintenanceType.CHAIN_TENSION, date = today, odometerKm = 9_000))
        assertThat(garage.odometerKm.first()).isEqualTo(10_450)
    }

    @Test
    fun `el kilometraje no baja salvo correccion`() = runTest {
        onboard(10_000)
        garage.updateOdometer(9_000)
        assertThat(garage.odometerKm.first()).isEqualTo(10_000)
        garage.updateOdometer(9_000, allowDecrease = true)
        assertThat(garage.odometerKm.first()).isEqualTo(9_000)
    }

    @Test
    fun `los avisos usan el ultimo registro y el intervalo personalizado`() = runTest {
        onboard(10_000)
        maintenance.save(MaintenanceEntity(type = MaintenanceType.OIL_CHANGE, date = today.minusDays(40), odometerKm = 8_000))
        maintenance.save(MaintenanceEntity(type = MaintenanceType.OIL_CHANGE, date = today.minusDays(5), odometerKm = 9_800))

        val oil = maintenance.reminders.first().first { it.type == MaintenanceType.OIL_CHANGE }
        assertThat(oil.last!!.odometerKm).isEqualTo(9_800)
        assertThat(oil.state).isEqualTo(DueState.OK)

        maintenance.setInterval(MaintenanceType.OIL_CHANGE, ServiceInterval(220, null))
        val custom = maintenance.reminders.first().first { it.type == MaintenanceType.OIL_CHANGE }
        assertThat(custom.state).isEqualTo(DueState.SOON)

        maintenance.setInterval(MaintenanceType.OIL_CHANGE, MaintenanceType.OIL_CHANGE.defaultInterval)
        assertThat(maintenance.intervals.first()[MaintenanceType.OIL_CHANGE]).isEqualTo(MaintenanceType.OIL_CHANGE.defaultInterval)
    }

    @Test
    fun `comprar algo de la lista de deseos lo pasa a compras`() = runTest {
        val id = shopping.savePlanItem(
            PlanItemEntity(kind = PlanKind.WISH, title = "Llanta trasera", part = MotoPart.REAR_WHEEL, estimatedCostCop = 300_000, createdOn = today),
        )
        val item = shopping.getPlanItem(id)!!
        shopping.markWishBought(item, 279_000, "Kasarena", "Moto repuestos")

        val purchase = shopping.purchases.first().single()
        assertThat(purchase.name).isEqualTo("Llanta trasera")
        assertThat(purchase.priceCop).isEqualTo(279_000)
        assertThat(purchase.brand).isEqualTo("Kasarena")
        assertThat(purchase.part).isEqualTo(MotoPart.REAR_WHEEL)
        assertThat(shopping.getPlanItem(id)!!.done).isTrue()
        assertThat(shopping.getPlanItem(id)!!.completedOn).isEqualTo(today)
    }
}
