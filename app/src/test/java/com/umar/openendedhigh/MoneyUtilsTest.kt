package com.umar.openendedhigh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class MoneyUtilsTest {

    @Test
    fun calculateNetPkr_usesExactBigDecimalMath() {
        val sar = BigDecimal("1000.00")
        val fee = BigDecimal("15.00")
        val rate = BigDecimal("74.55")

        // (1000 - 15) * 74.55 = 985 * 74.55 = 73431.75
        val netPkr = MoneyUtils.calculateNetPkr(sar, fee, rate)
        assertEquals(BigDecimal("73431.75"), netPkr)
    }

    @Test
    fun parseDecimal_rejectsInvalidText() {
        assertNull(MoneyUtils.parseDecimal(""))
        assertNull(MoneyUtils.parseDecimal("abc"))
        assertEquals(BigDecimal("125.50"), MoneyUtils.parseDecimal("125.50"))
    }
}
