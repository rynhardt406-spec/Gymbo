package com.example.myapplication

import com.example.myapplication.data.BmiBand
import com.example.myapplication.data.BodyStats
import com.example.myapplication.data.BmiResult
import com.example.myapplication.data.Measurement
import com.example.myapplication.data.Sex
import com.example.myapplication.data.bmiPercentile
import com.example.myapplication.data.bmiResult
import com.example.myapplication.data.estimateBodyFat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class BmiTest {
    private data class Case(val sex: Sex, val months: Double, val bmi: Double, val percentile: Double)

    /** BMI values at the 5th/50th/85th/95th percentiles, copied from CDC's published table. */
    private val cdc = listOf(
        Case(Sex.Male, 24.5, 14.71929257, 5.0),
        Case(Sex.Male, 24.5, 16.54777487, 50.0),
        Case(Sex.Male, 24.5, 18.11954923, 85.0),
        Case(Sex.Male, 24.5, 19.27889813, 95.0),
        Case(Sex.Male, 60.5, 13.83854804, 5.0),
        Case(Sex.Male, 60.5, 15.41914163, 50.0),
        Case(Sex.Male, 60.5, 16.84075838, 85.0),
        Case(Sex.Male, 60.5, 17.93892524, 95.0),
        Case(Sex.Male, 120.5, 14.21865508, 5.0),
        Case(Sex.Male, 120.5, 16.64613844, 50.0),
        Case(Sex.Male, 120.5, 19.3904113, 85.0),
        Case(Sex.Male, 120.5, 22.15409238, 95.0),
        Case(Sex.Male, 180.5, 16.55481067, 5.0),
        Case(Sex.Male, 180.5, 19.85766121, 50.0),
        Case(Sex.Male, 180.5, 23.45117065, 85.0),
        Case(Sex.Male, 180.5, 26.83688026, 95.0),
        Case(Sex.Male, 215.5, 18.20014256, 5.0),
        Case(Sex.Male, 215.5, 21.84303819, 50.0),
        Case(Sex.Male, 215.5, 25.59716095, 85.0),
        Case(Sex.Male, 215.5, 28.89847621, 95.0),
        Case(Sex.Male, 239.5, 19.10550722, 5.0),
        Case(Sex.Male, 239.5, 22.99908062, 50.0),
        Case(Sex.Male, 239.5, 27.01575092, 85.0),
        Case(Sex.Male, 239.5, 30.54859414, 95.0),
        Case(Sex.Female, 24.5, 14.3801866, 5.0),
        Case(Sex.Female, 24.5, 16.38804056, 50.0),
        Case(Sex.Female, 24.5, 17.97371413, 85.0),
        Case(Sex.Female, 24.5, 19.05823845, 95.0),
        Case(Sex.Female, 60.5, 13.52091027, 5.0),
        Case(Sex.Female, 60.5, 15.15188405, 50.0),
        Case(Sex.Female, 60.5, 16.80197195, 85.0),
        Case(Sex.Female, 60.5, 18.25738105, 95.0),
        Case(Sex.Female, 120.5, 14.03535405, 5.0),
        Case(Sex.Female, 120.5, 16.86231366, 50.0),
        Case(Sex.Female, 120.5, 19.98399779, 85.0),
        Case(Sex.Female, 120.5, 22.98257733, 95.0),
        Case(Sex.Female, 180.5, 16.30973602, 5.0),
        Case(Sex.Female, 180.5, 19.9305662, 50.0),
        Case(Sex.Female, 180.5, 24.04502533, 85.0),
        Case(Sex.Female, 180.5, 28.12369169, 95.0),
        Case(Sex.Female, 215.5, 17.52617667, 5.0),
        Case(Sex.Female, 215.5, 21.24797262, 50.0),
        Case(Sex.Female, 215.5, 25.64067435, 85.0),
        Case(Sex.Female, 215.5, 30.26811799, 95.0),
        Case(Sex.Female, 239.5, 17.82126653, 5.0),
        Case(Sex.Female, 239.5, 21.71189225, 50.0),
        Case(Sex.Female, 239.5, 26.4624291, 85.0),
        Case(Sex.Female, 239.5, 31.73068625, 95.0),
    )

    @Test fun percentilesMatchCdcPublishedValues() {
        for (c in cdc) {
            val p = bmiPercentile(c.bmi, c.months, c.sex)!!
            assertEquals("$c", c.percentile, p, 0.05)
        }
    }

    @Test fun sexChangesChildPercentile() {
        // Same BMI and age, different reference: 15-year-old girls have a higher median BMI.
        val boy = bmiPercentile(20.0, 180.5, Sex.Male)!!
        val girl = bmiPercentile(20.0, 180.5, Sex.Female)!!
        assertTrue("boy $boy girl $girl", boy > girl)
    }

    @Test fun outsideTableIsNull() {
        assertNull(bmiPercentile(16.0, 23.0, Sex.Male))
        assertNull(bmiPercentile(22.0, 241.0, Sex.Female))
    }

    @Test fun adultBandsUseDisplayedRounding() {
        assertEquals(BmiBand.Healthy, BmiBand.ofAdult(24.94))
        assertEquals(BmiBand.Overweight, BmiBand.ofAdult(24.95)) // shown as 25.0
        assertEquals(BmiBand.Underweight, BmiBand.ofAdult(18.44))
        assertEquals(BmiBand.Obese, BmiBand.ofAdult(30.0))
    }

    @Test fun bodyFatDeurenberg() {
        // 1.2*24.7 + 0.23*31 - 10.8 - 5.4 = 20.57; women: +10.8
        assertEquals(20.57, estimateBodyFat(24.7, 31, Sex.Male), 0.001)
        assertEquals(31.37, estimateBodyFat(24.7, 31, Sex.Female), 0.001)
    }

    private fun bornYearsAgo(years: Int): Long {
        val now = Calendar.getInstance()
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(now.get(Calendar.YEAR) - years, now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    private fun stats(sex: Sex?, ageYears: Int?) = BodyStats(
        sex = sex,
        heightCm = 170.0,
        birthDateUtc = ageYears?.let(::bornYearsAgo),
        weights = listOf(Measurement("w", 0, 60.0)),
    )

    @Test fun resultKinds() {
        assertTrue(stats(null, null).bmiResult() is BmiResult.Adult)
        assertTrue(stats(null, 15).bmiResult() is BmiResult.NeedsSex)
        assertTrue(stats(Sex.Female, 15).bmiResult() is BmiResult.Child)
        assertTrue(stats(Sex.Female, 1).bmiResult() is BmiResult.TooYoung)
        assertTrue(stats(Sex.Male, 19).bmiResult() is BmiResult.Child)
        // On the 20th birthday itself, adult ranges apply (matches the Age tile).
        assertTrue(stats(Sex.Male, 20).bmiResult() is BmiResult.Adult)
        val adult = stats(Sex.Male, 20).bmiResult() as BmiResult.Adult
        assertEquals(20.76, adult.bmi, 0.01)
        assertTrue(adult.bodyFat != null)
        assertNull((stats(null, 30).bmiResult() as BmiResult.Adult).bodyFat)
    }

    @Test fun ageOnBirthdayIsExact() {
        val s = stats(null, 30)
        assertEquals(30, s.age)
        assertEquals(360.0, s.ageMonths!!, 0.05)
    }

    private fun utc(y: Int, m: Int, d: Int) = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear(); set(y, m - 1, d)
    }.timeInMillis

    private fun local(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, d) }

    @Test fun ageMonthsNeverGoesBackwards() {
        // Born 31 Jan: through February into March, every day adds a little.
        val s = BodyStats(birthDateUtc = utc(2015, 1, 31))
        var prev = -1.0
        var day = local(2015, 2, 20)
        repeat(40) {
            val m = s.ageMonthsOn(day)!!
            assertTrue("$m after $prev on ${day.time}", m > prev)
            prev = m
            day = (day.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        }
    }

    @Test fun ageMonthsUsesElapsedDays() {
        // Born 15 Jan, on 14 Mar (non-leap): 58 days = 1.906 months.
        val s = BodyStats(birthDateUtc = utc(2015, 1, 15))
        assertEquals(58 / 30.4375, s.ageMonthsOn(local(2015, 3, 14))!!, 1e-9)
        assertNull(s.ageMonthsOn(local(2015, 1, 14)))
        assertEquals(0.0, s.ageMonthsOn(local(2015, 1, 15))!!, 1e-9)
    }

    @Test fun wholeYearAgeTurnsOnBirthday() {
        val s = BodyStats(birthDateUtc = utc(2006, 12, 21))
        assertEquals(19, s.ageOn(local(2026, 12, 20)))
        assertEquals(20, s.ageOn(local(2026, 12, 21)))
    }
}
