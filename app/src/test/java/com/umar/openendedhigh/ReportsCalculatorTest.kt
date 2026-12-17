package com.umar.openendedhigh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.math.BigDecimal

class ReportsCalculatorTest {

    @Test
    fun reportsCalculator_computesBestSavingsMonthAndTopPlace() {
        val transfers = listOf(
            Transfer(
                recipient = "Ammi",
                service = "STC Pay",
                date = "2026-11-05",
                sarAmount = BigDecimal("1000"),
                feeSar = BigDecimal("10"),
                exchangeRate = BigDecimal("74.00"),
                pkrAmount = BigDecimal("73260.00")
            ),
            Transfer(
                recipient = "Ammi",
                service = "Remitly",
                date = "2026-12-05",
                sarAmount = BigDecimal("1200"),
                feeSar = BigDecimal("10"),
                exchangeRate = BigDecimal("75.00"),
                pkrAmount = BigDecimal("89250.00")
            )
        )

        val expenses = listOf(
            Expense(
                pkrAmount = BigDecimal("30000.00"),
                category = "Groceries",
                place = "Imtiaz",
                date = "2026-11-12"
            ),
            Expense(
                pkrAmount = BigDecimal("25000.00"),
                category = "Bills & Utilities",
                place = "LESCO",
                date = "2026-12-10"
            ),
            Expense(
                pkrAmount = BigDecimal("15000.00"),
                category = "Groceries",
                place = "imtiaz",
                date = "2026-12-15"
            )
        )

        val summaries = ReportsCalculator.monthlySummaries(transfers, expenses)
        assertEquals(2, summaries.size)

        val bestMonth = ReportsCalculator.bestSavingsMonth(summaries)
        assertNotNull(bestMonth)
        assertEquals("2026-12", bestMonth?.monthKey)
        assertEquals(BigDecimal("49250.00"), bestMonth?.savingsPkr)

        val topPlace = ReportsCalculator.topSpendingPlace(expenses)
        assertNotNull(topPlace)
        assertEquals("Imtiaz", topPlace?.first)
        assertEquals(BigDecimal("45000.00"), topPlace?.second)
    }
}
