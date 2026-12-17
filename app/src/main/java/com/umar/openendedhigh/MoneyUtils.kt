package com.umar.openendedhigh

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Utility functions for exact BigDecimal money math, formatting, and date conversions.
 * Never uses Float or Double for money.
 */
object MoneyUtils {

    private val numberFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    private val rateFormat = DecimalFormat("#,##0.00##", DecimalFormatSymbols(Locale.US))

    private const val ISO_DATE_PATTERN = "yyyy-MM-dd"
    private const val DISPLAY_DATE_PATTERN = "dd MMM yyyy"
    private const val MONTH_KEY_PATTERN = "yyyy-MM"
    private const val MONTH_LABEL_PATTERN = "MMM yyyy"

    /**
     * Safely parses user decimal text into BigDecimal, or returns null if invalid.
     */
    fun parseDecimal(input: String?): BigDecimal? {
        val cleaned = input?.trim()?.replace(",", "") ?: return null
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned)
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Calculates net PKR received after deducting fee in SAR:
     * (sarAmount - feeSar) * exchangeRate, rounded to 2 decimal places.
     */
    fun calculateNetPkr(
        sarAmount: BigDecimal,
        feeSar: BigDecimal,
        exchangeRate: BigDecimal
    ): BigDecimal {
        val netSar = sarAmount.subtract(feeSar)
        if (netSar <= BigDecimal.ZERO || exchangeRate <= BigDecimal.ZERO) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }
        return netSar.multiply(exchangeRate).setScale(2, RoundingMode.HALF_UP)
    }

    fun formatPkr(amount: BigDecimal): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        return "PKR ${numberFormat.format(scaled)}"
    }

    fun formatSar(amount: BigDecimal): String {
        val scaled = amount.setScale(2, RoundingMode.HALF_UP)
        return "SAR ${numberFormat.format(scaled)}"
    }

    fun formatRate(rate: BigDecimal): String {
        return rateFormat.format(rate)
    }

    fun todayIsoDate(): String {
        val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US)
        return sdf.format(Date())
    }

    fun formatDisplayDate(isoDate: String): String {
        return try {
            val parser = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US)
            val formatter = SimpleDateFormat(DISPLAY_DATE_PATTERN, Locale.US)
            val date = parser.parse(isoDate)
            if (date != null) formatter.format(date) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun isoMonthKey(isoDate: String): String {
        return if (isoDate.length >= 7) isoDate.substring(0, 7) else isoDate
    }

    fun formatMonthLabel(monthKey: String): String {
        return try {
            val parser = SimpleDateFormat(MONTH_KEY_PATTERN, Locale.US)
            val formatter = SimpleDateFormat(MONTH_LABEL_PATTERN, Locale.US)
            val date = parser.parse(monthKey)
            if (date != null) formatter.format(date) else monthKey
        } catch (_: Exception) {
            monthKey
        }
    }

    /**
     * MaterialDatePicker returns UTC midnight milliseconds; format in UTC so the day never shifts.
     */
    fun utcMillisToIsoDate(utcMillis: Long): String {
        val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(utcMillis))
    }

    fun isoDateToUtcMillis(isoDate: String): Long {
        return try {
            val sdf = SimpleDateFormat(ISO_DATE_PATTERN, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(isoDate)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }
}
