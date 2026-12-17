package com.umar.openendedhigh

import java.math.BigDecimal
import java.util.UUID

/**
 * Represents a money transfer sent from abroad (SAR) and received in Pakistan (PKR).
 * All monetary amounts and exchange rates use BigDecimal for exact precision.
 */
data class Transfer(
    val id: String = UUID.randomUUID().toString(),
    val recipient: String,
    val service: String,
    val date: String, // Stored as yyyy-MM-dd for easy sorting and month filtering
    val sarAmount: BigDecimal,
    val feeSar: BigDecimal,
    val exchangeRate: BigDecimal, // SAR -> PKR rate saved with this transfer
    val pkrAmount: BigDecimal,    // Calculated PKR received: (sarAmount - feeSar) * exchangeRate
    val note: String = "",
    val createdBy: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Represents a household expense recorded in Pakistan (PKR).
 * Uses BigDecimal for exact precision.
 */
data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val pkrAmount: BigDecimal,
    val category: String,
    val place: String,
    val date: String, // Stored as yyyy-MM-dd
    val note: String = "",
    val createdBy: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Represents a remittance service's sample fee & exchange rate for comparison.
 * Users can edit these sample values on the Compare screen.
 */
data class ServiceRate(
    val id: String,
    val serviceName: String,
    val feeSar: BigDecimal,
    val exchangeRate: BigDecimal,
    val transferSpeed: String
)
