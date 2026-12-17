package com.umar.openendedhigh

import java.math.BigDecimal

/**
 * Pure BigDecimal analytics helper for ReportsActivity.
 * Computes category totals, monthly sent vs spent summaries,
 * month with most savings, and top spending place without Float/Double.
 */
object ReportsCalculator {

    data class MonthlySummary(
        val monthKey: String,
        val sentPkr: BigDecimal,
        val spentPkr: BigDecimal,
        val savingsPkr: BigDecimal
    )

    fun categoryTotals(expenses: List<Expense>): Map<String, BigDecimal> {
        val grouped = linkedMapOf<String, BigDecimal>()
        for (expense in expenses) {
            val current = grouped[expense.category] ?: BigDecimal.ZERO
            grouped[expense.category] = current.add(expense.pkrAmount)
        }
        return grouped.entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }
    }

    fun monthlySummaries(
        transfers: List<Transfer>,
        expenses: List<Expense>
    ): List<MonthlySummary> {
        val sentByMonth = mutableMapOf<String, BigDecimal>()
        for (transfer in transfers) {
            val key = MoneyUtils.isoMonthKey(transfer.date)
            sentByMonth[key] = (sentByMonth[key] ?: BigDecimal.ZERO).add(transfer.pkrAmount)
        }

        val spentByMonth = mutableMapOf<String, BigDecimal>()
        for (expense in expenses) {
            val key = MoneyUtils.isoMonthKey(expense.date)
            spentByMonth[key] = (spentByMonth[key] ?: BigDecimal.ZERO).add(expense.pkrAmount)
        }

        val allMonths = (sentByMonth.keys + spentByMonth.keys).distinct().sorted()
        return allMonths.map { monthKey ->
            val sent = sentByMonth[monthKey] ?: BigDecimal.ZERO
            val spent = spentByMonth[monthKey] ?: BigDecimal.ZERO
            MonthlySummary(
                monthKey = monthKey,
                sentPkr = sent,
                spentPkr = spent,
                savingsPkr = sent.subtract(spent)
            )
        }
    }

    fun bestSavingsMonth(summaries: List<MonthlySummary>): MonthlySummary? {
        return summaries.maxByOrNull { it.savingsPkr }
    }

    fun topSpendingPlace(expenses: List<Expense>): Pair<String, BigDecimal>? {
        if (expenses.isEmpty()) return null

        val totalsByNormalizedKey = mutableMapOf<String, BigDecimal>()
        val displayNames = mutableMapOf<String, String>()

        for (expense in expenses) {
            val clean = expense.place.trim()
            if (clean.isEmpty()) continue
            val key = clean.lowercase()
            displayNames.putIfAbsent(key, clean)
            totalsByNormalizedKey[key] =
                (totalsByNormalizedKey[key] ?: BigDecimal.ZERO).add(expense.pkrAmount)
        }

        val topEntry = totalsByNormalizedKey.maxByOrNull { it.value } ?: return null
        val displayName = displayNames[topEntry.key] ?: topEntry.key
        return displayName to topEntry.value
    }
}
