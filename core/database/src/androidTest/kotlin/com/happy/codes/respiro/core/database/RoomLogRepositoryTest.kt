package com.happy.codes.respiro.core.database

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.NewSets
import com.happy.codes.respiro.core.domain.WeightUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomLogRepositoryTest {

    private lateinit var db: LogDatabase
    private lateinit var repo: RoomLogRepository
    private val day = LocalDate.of(2026, 12, 2)
    private val clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, LogDatabase::class.java).build()
        repo = RoomLogRepository(db.logDao(), clock)
    }

    @After
    fun close() = db.close()

    private fun squat(kg: Long, reps: Int, sets: Int = 1, rpe: Int? = null) =
        NewSets(Lift.SQUAT, kg * 100, WeightUnit.KG, reps, sets, rpe, note = "  ")

    @Test
    fun addingThreeSetsStoresThreeRowsForToday() = runBlocking {
        val ids = repo.add(squat(140, 5, sets = 3, rpe = 15))
        assertEquals(3, ids.size)
        val rows = repo.lift(Lift.SQUAT).first()
        assertEquals(3, rows.size)
        rows.forEach {
            assertEquals(day.toEpochDay(), it.day)
            assertEquals(7.5, it.rpe!!, 0.0)
            assertNull("blank notes are dropped", it.note)
        }
    }

    @Test
    fun newestFirstAndPerLift() = runBlocking {
        repo.add(squat(100, 5))
        repo.add(squat(110, 3))
        repo.add(NewSets(Lift.BENCH, 8000, WeightUnit.KG, 5, 1, null, null))
        val squats = repo.lift(Lift.SQUAT).first()
        assertEquals(listOf(11000L, 10000L), squats.map { it.weight })
        assertEquals(11000L, repo.last(Lift.SQUAT)!!.weight)
        assertEquals(3, repo.all.first().size)
    }

    @Test
    fun updateAndDelete() = runBlocking {
        val id = repo.add(squat(100, 5)).single()
        val entry = repo.lift(Lift.SQUAT).first().single()
        repo.update(entry.copy(reps = 6))
        assertEquals(6, repo.lift(Lift.SQUAT).first().single().reps)
        repo.delete(id)
        assertEquals(0, repo.lift(Lift.SQUAT).first().size)
    }
}
