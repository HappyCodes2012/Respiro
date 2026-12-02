package com.happy.codes.respiro.data

import com.happy.codes.respiro.domain.PlateStock
import com.happy.codes.respiro.domain.TimerState
import com.happy.codes.respiro.domain.WeightUnit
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
}
