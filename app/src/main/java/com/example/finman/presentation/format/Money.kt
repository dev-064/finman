package com.example.finman.presentation.format

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val inr: NumberFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
    minimumFractionDigits = 0
    maximumFractionDigits = 2
}

/** 1250.5 -> "1,250.50" in Indian grouping (1,00,000 stays 1,00,000). */
fun formatAmount(value: Double): String = inr.format(value)

/** "₹1,250.50" — sign kept outside, so caller decides + / −. */
fun formatRupees(value: Double): String = "\u20b9" + formatAmount(value)

fun formatMonthLong(month: String): String = runCatching {
    java.time.YearMonth.parse(month).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
}.getOrDefault(month)

fun formatMonthShort(month: String): String = runCatching {
    java.time.YearMonth.parse(month).format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH))
}.getOrDefault(month)

fun dayLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
}

fun timeLabel(epochMillis: Long): String =
    java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH))

/** "FOOD" -> "Food"; used on chips and list labels. */
fun categoryLabel(name: String): String =
    name.lowercase(Locale.ENGLISH).replaceFirstChar { it.uppercase(Locale.ENGLISH) }
