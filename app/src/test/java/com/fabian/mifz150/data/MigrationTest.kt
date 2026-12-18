package com.fabian.mifz150.data

import android.app.Application
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabian.mifz150.data.local.MiFzDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La versión 2 agrega tablas nuevas sin tocar lo que el dueño ya tenía guardado. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], application = Application::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), MiFzDatabase::class.java)

    @Test
    fun `de la version 1 a la 2 se conservan los datos`() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL("INSERT INTO purchase (id, name, brand, priceCop, date) VALUES (1, 'Llanta', 'Kasarena', 279000, 20788)")
        }
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT brand, priceCop FROM purchase").use { c ->
                assertThat(c.moveToFirst()).isTrue()
                assertThat(c.getString(0)).isEqualTo("Kasarena")
                assertThat(c.getLong(1)).isEqualTo(279_000)
            }
            db.query("SELECT COUNT(*) FROM fuel").use { c ->
                c.moveToFirst()
                assertThat(c.getInt(0)).isEqualTo(0)
            }
        }
    }

    private companion object {
        const val DB = "migration-test"
    }
}
