package com.happy.codes.respiro.core.datastore

import com.happy.codes.respiro.core.domain.Defaults
import com.happy.codes.respiro.core.domain.Lift
import com.happy.codes.respiro.core.domain.SavedBar
import com.happy.codes.respiro.core.domain.UserSettings
import com.happy.codes.respiro.core.domain.PlateStock
import com.happy.codes.respiro.core.domain.SessionSet
import com.happy.codes.respiro.core.domain.WarmupScheme
import com.happy.codes.respiro.core.domain.WarmupStep
import com.happy.codes.respiro.core.domain.TimerState
import com.happy.codes.respiro.core.domain.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsCodecTest {

    @Test
    fun `plates round trip`() {
        val plates = Defaults.plates(WeightUnit.KG)
        assertEquals(plates, SettingsCodec.decodePlates(SettingsCodec.encodePlates(plates)))
    }

    @Test
    fun `empty plate list is kept empty`() {
        assertEquals(emptyList<PlateStock>(), SettingsCodec.decodePlates(""))
    }

    @Test
    fun `corrupt plates decode to null`() {
        assertNull(SettingsCodec.decodePlates("2500:x"))
        assertNull(SettingsCodec.decodePlates("abc"))
        assertNull(SettingsCodec.decodePlates("-5:2"))
        assertNull(SettingsCodec.decodePlates(null))
    }

    @Test
    fun `presets round trip and reject junk`() {
        assertEquals(listOf(45, 90), SettingsCodec.decodePresets(SettingsCodec.encodePresets(listOf(45, 90))))
        assertNull(SettingsCodec.decodePresets("60,zero"))
        assertNull(SettingsCodec.decodePresets("60,-1"))
        assertNull(SettingsCodec.decodePresets(""))
    }

    @Test
    fun `every timer state round trips`() {
        listOf(
            TimerState.Idle(90_000),
            TimerState.Running(90_000, 1_700_000_000_000),
            TimerState.Paused(90_000, 42_000),
            TimerState.Finished(90_000, 1_700_000_000_000),
        ).forEach { assertEquals(it, SettingsCodec.decodeTimer(SettingsCodec.encodeTimer(it))) }
    }

    @Test
    fun `corrupt timer decodes to null`() {
        assertNull(SettingsCodec.decodeTimer("X|1|2"))
        assertNull(SettingsCodec.decodeTimer("R|1"))
        assertNull(SettingsCodec.decodeTimer("R|a|2"))
        assertNull(SettingsCodec.decodeTimer(null))
    }

    @Test
    fun `free users get default presets and plates`() {
        val s = UserSettings(customPresetsSec = listOf(30), plates = listOf(PlateStock(100, 1)))
        assertEquals(Defaults.FREE_PRESETS_SEC, s.presetsSec(isPro = false))
        assertEquals(listOf(30), s.presetsSec(isPro = true))
        assertEquals(Defaults.plates(WeightUnit.KG), s.platesFor(isPro = false))
        assertEquals(listOf(PlateStock(100, 1)), s.platesFor(isPro = true))
    }

    @Test
    fun `bars round trip, including names with separators`() {
        val bars = Defaults.bars(WeightUnit.KG) + SavedBar("Deadlift bar, 27: stiff|x", 2700)
        assertEquals(bars, SettingsCodec.decodeBars(SettingsCodec.encodeBars(bars)))
    }

    @Test
    fun `corrupt bars decode to null`() {
        assertNull(SettingsCodec.decodeBars("Olympic:0"))
        assertNull(SettingsCodec.decodeBars("Olympic"))
        assertNull(SettingsCodec.decodeBars(":2000"))
    }

    @Test
    fun `warm-up scheme round trip`() {
        val scheme = WarmupScheme("Squat ramp", listOf(WarmupStep.bar(10), WarmupStep.of(50, 5), WarmupStep.of(85, 1)))
        assertEquals(scheme, SettingsCodec.decodeScheme(SettingsCodec.encodeScheme(scheme)))
    }

    @Test
    fun `corrupt warm-up scheme decodes to null`() {
        assertNull(SettingsCodec.decodeScheme("name|"))
        assertNull(SettingsCodec.decodeScheme("name|140:5"))
        assertNull(SettingsCodec.decodeScheme("name|B:0"))
        assertNull(SettingsCodec.decodeScheme(null))
    }

    @Test
    fun `session round trip`() {
        val sets = listOf(SessionSet(6000, 5), SessionSet(10000, 3))
        assertEquals(sets, SettingsCodec.decodeSession(SettingsCodec.encodeSession(sets)))
        assertEquals(emptyList<SessionSet>(), SettingsCodec.decodeSession(""))
        assertNull(SettingsCodec.decodeSession("6000:x"))
    }

    @Test
    fun `meet attempts round trip and skip bad entries`() {
        val a = mapOf(Lift.SQUAT to listOf(15000L, 16000L, 16750L), Lift.BENCH to listOf(10000L, 10500L, 11250L))
        assertEquals(a, SettingsCodec.decodeAttempts(SettingsCodec.encodeAttempts(a)))
        assertEquals(mapOf(Lift.DEADLIFT to listOf(1L, 2L, 3L)), SettingsCodec.decodeAttempts("NOPE=1,2,3;SQUAT=1,2;DEADLIFT=1,2,3"))
        assertEquals(emptyMap<Lift, List<Long>>(), SettingsCodec.decodeAttempts(null))
    }

    @Test
    fun `custom lifts round trip with any text`() {
        val lifts = mapOf(Lift.SQUAT to listOf("Pause squat", "Low-bar; 2|3=ok"), Lift.BENCH to listOf("Close-grip bench"))
        assertEquals(lifts, SettingsCodec.decodeLifts(SettingsCodec.encodeLifts(lifts)))
        assertEquals(emptyMap<Lift, List<String>>(), SettingsCodec.decodeLifts("NOPE=x"))
    }
}
