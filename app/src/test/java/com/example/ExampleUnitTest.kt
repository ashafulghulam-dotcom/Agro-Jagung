package com.example

import com.example.util.formatMonthKeyIndonesian
import com.example.util.formatRupiahCompact
import com.example.util.formatWeight
import com.example.util.monthKeyFromMillis
import com.example.util.shiftMonthKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun shiftMonthKey_handlesYearRollover() {
        assertEquals("2026-01", shiftMonthKey("2025-12", 1))
        assertEquals("2025-12", shiftMonthKey("2026-01", -1))
        assertEquals("2026-06", shiftMonthKey("2026-04", 2))
    }

    @Test
    fun formatMonthKeyIndonesian_returnsReadableMonthAndYear() {
        assertEquals("Januari 2026", formatMonthKeyIndonesian("2026-01"))
        assertEquals("Desember 2025", formatMonthKeyIndonesian("2025-12"))
    }

    @Test
    fun monthKeyFromMillis_formatsYearMonthZeroPadded() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15, 12, 0, 0)
        }
        assertEquals("2026-03", monthKeyFromMillis(cal.timeInMillis))
    }

    @Test
    fun formatWeight_switchesToTonAtThousandKg() {
        val tonText = formatWeight(2500.0)
        assertTrue(tonText.endsWith("ton"))
        val kgText = formatWeight(450.0)
        assertTrue(kgText.endsWith("kg"))
    }

    @Test
    fun formatRupiahCompact_formatsMillionsAndThousands() {
        assertTrue(formatRupiahCompact(15_500_000L).contains("jt"))
        assertTrue(formatRupiahCompact(750_000L).contains("rb"))
    }
}
