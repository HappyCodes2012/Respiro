package com.happy.codes.respiro.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Expected values come from the published formulas evaluated independently.
 * TODO(verify): cross-check a few rows against an official DOTS / IPF GL calculator before release.
 */
class StrengthScoresTest {

    @Test
    fun `male 100 kg bodyweight, 700 kg total`() {
        val s = StrengthScores.of(700.0, 100.0, Sex.MALE)!!
        assertEquals(430.86, s.dots, 0.01)
        assertEquals(88.43, s.ipfGl, 0.01)
        assertEquals(426.01, s.wilks, 0.01)
    }

    @Test
    fun `female 60 kg bodyweight, 400 kg total`() {
        val s = StrengthScores.of(400.0, 60.0, Sex.FEMALE)!!
        assertEquals(443.42, s.dots, 0.01)
        assertEquals(90.42, s.ipfGl, 0.01)
        assertEquals(445.95, s.wilks, 0.01)
    }

    @Test
    fun `heavier lifter at same total scores lower`() {
        assertTrue(StrengthScores.dots(600.0, 110.0, Sex.MALE) < StrengthScores.dots(600.0, 90.0, Sex.MALE))
    }

    @Test
    fun `invalid input gives null`() {
        assertNull(StrengthScores.of(0.0, 80.0, Sex.MALE))
        assertNull(StrengthScores.of(500.0, -1.0, Sex.FEMALE))
        assertNull(StrengthScores.of(Double.NaN, 80.0, Sex.MALE))
    }
}
