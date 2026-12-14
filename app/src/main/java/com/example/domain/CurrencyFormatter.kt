package com.example.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CurrencyFormatter {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(amount: Double, includeDecimals: Boolean = true): String {
        val formatter = NumberFormat.getCurrencyInstance(indianLocale).apply {
            minimumFractionDigits = if (includeDecimals) 2 else 0
            maximumFractionDigits = if (includeDecimals) 2 else 0
        }
        return formatter.format(amount)
    }

    fun formatGrams(grams: Double): String {
        return String.format(Locale.US, "%.2f g", grams)
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "—"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", indianLocale)
        return sdf.format(Date(millis))
    }
}
