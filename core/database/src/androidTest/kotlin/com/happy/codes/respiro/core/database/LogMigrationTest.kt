package com.happy.codes.respiro.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Logs written by v1 survive the v2 upgrade with every set intact and no variation. */
@RunWith(AndroidJUnit4::class)
class LogMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LogDatabase::class.java)

    @Test
    fun v1SetsSurviveTheUpgrade() {
        helper.createDatabase(DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO logged_set (lift, weight, unit, reps, rpeHalves, note, day, createdAt) " +
                    "VALUES ('SQUAT', 15250, 'KG', 3, 16, 'heavy', 20789, 1)",
            )
        }
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT lift, weight, reps, note, variation FROM logged_set").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("SQUAT", c.getString(0))
                assertEquals(15250L, c.getLong(1))
                assertEquals(3, c.getInt(2))
                assertEquals("heavy", c.getString(3))
                assertTrue(c.isNull(4))
            }
        }
    }

    private companion object {
        const val DB = "migration-test.db"
    }
}
