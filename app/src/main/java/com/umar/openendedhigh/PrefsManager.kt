package com.umar.openendedhigh

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Single storage manager for GharKharch.
 * All data (profile, reference rate, transfers, expenses, sample comparison rates)
 * is saved in SharedPreferences using Gson JSON serialization.
 */
class PrefsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // Custom BigDecimal serializer/deserializer so exact decimal strings are stored in JSON
    private val gson: Gson = GsonBuilder()
        .registerTypeAdapter(BigDecimal::class.java, object : JsonSerializer<BigDecimal> {
            override fun serialize(
                src: BigDecimal?,
                typeOfSrc: Type?,
                context: JsonSerializationContext?
            ): JsonElement {
                return JsonPrimitive((src ?: BigDecimal.ZERO).toPlainString())
            }
        })
        .registerTypeAdapter(BigDecimal::class.java, object : JsonDeserializer<BigDecimal> {
            override fun deserialize(
                json: JsonElement?,
                typeOfT: Type?,
                context: JsonDeserializationContext?
            ): BigDecimal {
                return try {
                    BigDecimal(json?.asString ?: "0")
                } catch (_: Exception) {
                    BigDecimal.ZERO
                }
            }
        })
        .create()

    // -------------------- User Profile --------------------

    fun saveUserProfile(name: String, role: String) {
        prefs.edit {
            putString(KEY_USER_NAME, name.trim())
            putString(KEY_USER_ROLE, role)
        }
    }

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""

    fun getUserRole(): String = prefs.getString(KEY_USER_ROLE, "") ?: ""

    fun hasUserProfile(): Boolean = getUserName().isNotBlank() && getUserRole().isNotBlank()

    fun getDisplayUserTag(): String {
        val name = getUserName().ifBlank { "Guest" }
        val role = getUserRole().ifBlank { ROLE_SENDER }
        return "$name ($role)"
    }

    // -------------------- Reference SAR -> PKR Rate --------------------

    fun saveReferenceRate(rate: BigDecimal) {
        prefs.edit {
            putString(KEY_REFERENCE_RATE, rate.toPlainString())
        }
    }

    fun getReferenceRate(): BigDecimal {
        val raw = prefs.getString(KEY_REFERENCE_RATE, DEFAULT_RATE) ?: DEFAULT_RATE
        return MoneyUtils.parseDecimal(raw)?.takeIf { it > BigDecimal.ZERO }
            ?: BigDecimal(DEFAULT_RATE)
    }

    // -------------------- Transfers --------------------

    fun getTransfers(): List<Transfer> {
        val json = prefs.getString(KEY_TRANSFERS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<Transfer>>() {}.type
            gson.fromJson<List<Transfer>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTransfers(transfers: List<Transfer>) {
        prefs.edit {
            putString(KEY_TRANSFERS, gson.toJson(transfers))
        }
    }

    fun addTransfer(transfer: Transfer) {
        val list = getTransfers().toMutableList()
        list.add(0, transfer)
        saveTransfers(list)
    }

    fun updateTransfer(updated: Transfer) {
        val list = getTransfers().map { if (it.id == updated.id) updated else it }
        saveTransfers(list)
    }

    fun deleteTransfer(transferId: String) {
        val list = getTransfers().filterNot { it.id == transferId }
        saveTransfers(list)
    }

    fun getTransferById(transferId: String): Transfer? {
        return getTransfers().firstOrNull { it.id == transferId }
    }

    // -------------------- Expenses --------------------

    fun getExpenses(): List<Expense> {
        val json = prefs.getString(KEY_EXPENSES, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<Expense>>() {}.type
            gson.fromJson<List<Expense>>(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveExpenses(expenses: List<Expense>) {
        prefs.edit {
            putString(KEY_EXPENSES, gson.toJson(expenses))
        }
    }

    fun addExpense(expense: Expense) {
        val list = getExpenses().toMutableList()
        list.add(0, expense)
        saveExpenses(list)
    }

    fun updateExpense(updated: Expense) {
        val list = getExpenses().map { if (it.id == updated.id) updated else it }
        saveExpenses(list)
    }

    fun deleteExpense(expenseId: String) {
        val list = getExpenses().filterNot { it.id == expenseId }
        saveExpenses(list)
    }

    fun getExpenseById(expenseId: String): Expense? {
        return getExpenses().firstOrNull { it.id == expenseId }
    }

    // -------------------- Totals & Budget Calculations (BigDecimal) --------------------

    fun getTotalSentPkr(): BigDecimal {
        return getTransfers().fold(BigDecimal.ZERO) { acc, item ->
            acc.add(item.pkrAmount)
        }
    }

    fun getTotalSpentPkr(): BigDecimal {
        return getExpenses().fold(BigDecimal.ZERO) { acc, item ->
            acc.add(item.pkrAmount)
        }
    }

    fun getRemainingBalancePkr(): BigDecimal {
        return getTotalSentPkr().subtract(getTotalSpentPkr())
    }

    /**
     * Returns spent percentage (0..999) calculated using BigDecimal.
     * Returns 0 if total sent is zero or less.
     */
    fun getSpentPercentage(): Int {
        val sent = getTotalSentPkr()
        if (sent <= BigDecimal.ZERO) return 0
        val spent = getTotalSpentPkr()
        return spent.multiply(BigDecimal(100))
            .divide(sent, 0, RoundingMode.HALF_UP)
            .toInt()
            .coerceAtLeast(0)
    }

    // -------------------- Notification Threshold Flag (Phase 5) --------------------

    fun was80PercentAlertSent(): Boolean = prefs.getBoolean(KEY_ALERT_80_SENT, false)

    fun set80PercentAlertSent(sent: Boolean) {
        prefs.edit {
            putBoolean(KEY_ALERT_80_SENT, sent)
        }
    }

    // -------------------- Sample Service Comparison Rates (Phase 4) --------------------

    fun getServiceRates(): List<ServiceRate> {
        val json = prefs.getString(KEY_SERVICE_RATES, null)
        if (json != null) {
            try {
                val type = object : TypeToken<List<ServiceRate>>() {}.type
                val parsed = gson.fromJson<List<ServiceRate>>(json, type)
                if (!parsed.isNullOrEmpty()) return parsed
            } catch (_: Exception) {
                // Fall back to default sample list below
            }
        }
        val defaults = defaultSampleServices()
        saveServiceRates(defaults)
        return defaults
    }

    fun saveServiceRates(rates: List<ServiceRate>) {
        prefs.edit {
            putString(KEY_SERVICE_RATES, gson.toJson(rates))
        }
    }

    fun resetServiceRatesToDefault(): List<ServiceRate> {
        val defaults = defaultSampleServices()
        saveServiceRates(defaults)
        return defaults
    }

    private fun defaultSampleServices(): List<ServiceRate> = listOf(
        ServiceRate(
            id = "stc_pay",
            serviceName = "STC Pay",
            feeSar = BigDecimal("15.00"),
            exchangeRate = BigDecimal("74.60"),
            transferSpeed = "Instant"
        ),
        ServiceRate(
            id = "al_rajhi",
            serviceName = "Al Rajhi Tahweel",
            feeSar = BigDecimal("10.00"),
            exchangeRate = BigDecimal("74.45"),
            transferSpeed = "Same Day"
        ),
        ServiceRate(
            id = "remitly",
            serviceName = "Remitly",
            feeSar = BigDecimal("12.00"),
            exchangeRate = BigDecimal("74.80"),
            transferSpeed = "Minutes"
        ),
        ServiceRate(
            id = "western_union",
            serviceName = "Western Union",
            feeSar = BigDecimal("20.00"),
            exchangeRate = BigDecimal("74.20"),
            transferSpeed = "Minutes"
        ),
        ServiceRate(
            id = "meezan_bank",
            serviceName = "Meezan Bank (Roshan / Wire)",
            feeSar = BigDecimal("0.00"),
            exchangeRate = BigDecimal("74.10"),
            transferSpeed = "1–2 Business Days"
        )
    )

    companion object {
        private const val PREFS_NAME = "gharkharch_prefs"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_REFERENCE_RATE = "reference_rate"
        private const val KEY_TRANSFERS = "transfers_json"
        private const val KEY_EXPENSES = "expenses_json"
        private const val KEY_SERVICE_RATES = "service_rates_json"
        private const val KEY_ALERT_80_SENT = "alert_80_sent"

        private const val DEFAULT_RATE = "74.50"

        const val ROLE_SENDER = "Sender"
        const val ROLE_FAMILY = "Family Member"
    }
}
