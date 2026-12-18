package com.fabian.mifz150.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fabian.mifz150.AppContainer
import com.fabian.mifz150.data.local.DocumentEntity
import com.fabian.mifz150.data.local.FuelEntity
import com.fabian.mifz150.data.local.MaintenanceEntity
import com.fabian.mifz150.data.local.MotorcycleEntity
import com.fabian.mifz150.data.local.PurchaseEntity
import com.fabian.mifz150.data.local.RiderEntity
import com.fabian.mifz150.domain.DocumentType
import com.fabian.mifz150.domain.MaintenanceType
import com.fabian.mifz150.domain.MotoPart
import com.fabian.mifz150.ui.expenses.ExpensesScreen
import com.fabian.mifz150.ui.fuel.FuelScreen
import com.fabian.mifz150.ui.navigation.MiFzNavigation
import com.fabian.mifz150.ui.onboarding.OnboardingScreen
import com.fabian.mifz150.ui.theme.MiFzTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * Pinta las pantallas principales de verdad (Robolectric con gráficos nativos) para
 * detectar fallas al componer. Si se define `mifz.screenshots.dir`, guarda capturas.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AppRenderTest {
    @get:Rule val compose = createComposeRule()

    private val container = AppContainer(ApplicationProvider.getApplicationContext())

    @After
    fun tearDown() = container.database.close()

    private fun seed() = runBlocking {
        val today = LocalDate.now()
        container.garage.completeOnboarding(
            RiderEntity(name = "Fabián Pérez", nickname = "Fabián", bloodType = "O+", licenseExpiresOn = today.plusYears(3)),
            MotorcycleEntity(plate = "ABC12D", color = "Azul", odometerKm = 23_480),
        )
        container.maintenance.save(MaintenanceEntity(type = MaintenanceType.OIL_CHANGE, date = today.minusDays(40), odometerKm = 22_100, costCop = 48_000, place = "Taller El Paisa"))
        container.maintenance.save(MaintenanceEntity(type = MaintenanceType.CHAIN_TENSION, date = today.minusDays(4), odometerKm = 23_300))
        container.maintenance.save(MaintenanceEntity(type = MaintenanceType.BATTERY_CHANGE, date = today.minusDays(200), costCop = 180_000))
        container.shopping.savePurchase(PurchaseEntity(name = "Llanta trasera", brand = "Kasarena", part = MotoPart.REAR_WHEEL, priceCop = 279_000, date = today.minusDays(20)))
        container.garage.saveDocument(DocumentEntity(type = DocumentType.SOAT, expiresOn = today.plusDays(12)))
        container.fuel.save(FuelEntity(date = today.minusDays(60), odometerKm = 21_300, gallons = 2.8, totalCop = 44_800))
        container.fuel.save(FuelEntity(date = today.minusDays(45), odometerKm = 21_620, gallons = 3.1, totalCop = 49_600, station = "Terpel"))
        container.fuel.save(FuelEntity(date = today.minusDays(28), odometerKm = 21_950, gallons = 1.2, totalCop = 19_800, fullTank = false))
        container.fuel.save(FuelEntity(date = today.minusDays(14), odometerKm = 22_300, gallons = 2.4, totalCop = 39_600, station = "Primax"))
    }

    private fun render(dark: Boolean, content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                MiFzTheme(darkTheme = dark) {
                    Surface(color = MaterialTheme.colorScheme.background, content = content)
                }
            }
        }
        compose.waitForIdle()
    }

    private fun capture(name: String) {
        val dir = System.getProperty("mifz.screenshots.dir") ?: return
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir).mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun bienvenida() {
        render(dark = true) { OnboardingScreen() }
        compose.onNodeWithText("Arranquemos").assertExists()
        capture("01-bienvenida")
        compose.onNodeWithText("Arranquemos").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("¿Quién eres?").assertExists()
        capture("02-quien-eres")
    }

    @Test
    fun inicio_oscuro_y_zoom_al_motor() {
        seed()
        render(dark = true) { MiFzNavigation() }
        compose.onNodeWithText("¿Qué más, Fabián?").assertExists()
        capture("03-inicio-oscuro")
        compose.onNodeWithContentDescription("Encender la moto").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Apagar la moto").assertExists()
        capture("03b-moto-encendida")
        // Vistas: de frente, lado derecho y desde arriba.
        repeat(2) { compose.onNodeWithContentDescription("Cambiar la vista").performClick() }
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        capture("03c-vista-frente")
        compose.onNodeWithContentDescription("Cambiar la vista").performClick()
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        capture("03d-vista-derecha")
        repeat(2) { compose.onNodeWithContentDescription("Cambiar la vista").performClick() }
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        capture("03e-vista-arriba")
        compose.onNodeWithContentDescription("Cambiar la pintura").performClick()
        Thread.sleep(500) // La pintura se guarda en DataStore (hilo aparte).
        compose.onNodeWithContentDescription("Cambiar la vista").performClick()
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        capture("03f-pintura-negra")
        compose.onNodeWithContentDescription("Cambiar el estilo").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Cambiar la pintura").fetchSemanticsNodes().isEmpty() }
        capture("03g-neon")
        compose.onNodeWithContentDescription("Cambiar el estilo").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithContentDescription("Cambiar la pintura").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Motor").performClick()
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        compose.onAllNodesWithText("Cambio de aceite").onFirst().assertExists()
        capture("04-motor")
    }

    @Test
    fun inicio_claro_y_pestanas() {
        seed()
        render(dark = false) { MiFzNavigation() }
        capture("05-inicio-claro")
        compose.onNodeWithText("Compras").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("$279.000").onFirst().assertExists()
        capture("06-compras")
        compose.onNodeWithText("Garaje").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("ABC 12D").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("LICENCIA DE TRÁNSITO").assertExists()
        capture("07-garaje")
        compose.onNodeWithText("Historial").performClick()
        compose.waitForIdle()
        capture("08-historial")
    }

    @Test
    fun gasolina_y_gastos() {
        seed()
        render(dark = true) { FuelScreen(onBack = {}, onAdd = {}, onOpen = {}) }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Terpel", substring = true).fetchSemanticsNodes().isNotEmpty() }
        capture("09-gasolina")
    }

    @Test
    fun gastos_en_graficas() {
        seed()
        render(dark = false) { ExpensesScreen(onBack = {}) }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Gasolina", substring = true).fetchSemanticsNodes().isNotEmpty() }
        capture("10-gastos")
    }
}
