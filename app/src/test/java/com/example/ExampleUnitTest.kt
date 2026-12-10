package com.example

import com.example.data.auth.PasswordHashUtil
import com.example.domain.FinanceFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun zaTrosakCalculation_matchesFormula() {
        val prihodi = 98000.0
        val rashodi = 42500.0
        val ustedjenoEur = 213.68
        val exchangeRate = 117.0
        val ustedjenoRsd = FinanceFormatter.eurToRsd(ustedjenoEur, exchangeRate)
        val zaTrosak = prihodi - rashodi - ustedjenoRsd

        assertEquals(25000.56, ustedjenoRsd, 0.01)
        assertEquals(30499.44, zaTrosak, 0.01)
    }

    @Test
    fun currencyConversions_areInverse() {
        val rate = 117.0
        val rsd = 58500.0
        val eur = FinanceFormatter.rsdToEur(rsd, rate)
        assertEquals(500.0, eur, 0.001)
        assertEquals(rsd, FinanceFormatter.eurToRsd(eur, rate), 0.001)
    }

    @Test
    fun serbianFormatting_andDateParsing_workCorrectly() {
        assertEquals("01.12.2026.", FinanceFormatter.formatDateSr("2026-12-01"))
        assertEquals("Januar", FinanceFormatter.monthName(1))
        assertEquals("Decembar", FinanceFormatter.monthName(12))
    }

    @Test
    fun passwordHashing_saltsAndVerifiesCorrectly() {
        val salt = PasswordHashUtil.generateSaltHex()
        val hash = PasswordHashUtil.hashPassword("tajna123", salt)
        assertTrue(PasswordHashUtil.verifyPassword("tajna123", salt, hash))
        assertFalse(PasswordHashUtil.verifyPassword("pogresna", salt, hash))
    }

    @Test
    fun isoDateConversion_roundTripsCleanly() {
        val sampleIso = "2026-12-09"
        val millis = FinanceFormatter.isoToUtcMillis(sampleIso)
        assertEquals(sampleIso, FinanceFormatter.utcMillisToIso(millis))
        assertEquals("09.12.2026.", FinanceFormatter.formatDateSr(sampleIso))
    }
}
