package com.travelplanner.ui

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

// Turns stored values into the text people read. Display only: no rules live here.

private val dateFormat = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)
private val shortDateFormat = DateTimeFormatter.ofPattern("MMM d", Locale.US)
private val timeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

// "2027-06-01" -> "Tue, Jun 1, 2027"
fun formatDate(isoDate: String): String = LocalDate.parse(isoDate).format(dateFormat)

// "2027-06-01" -> "Jun 1"
fun formatShortDate(isoDate: String): String = LocalDate.parse(isoDate).format(shortDateFormat)

// "15:00" -> "3:00 PM"
fun formatTime(time: String): String = LocalTime.parse(time).format(timeFormat)

// "2027-06-01T08:15" -> "Jun 1 · 8:15 AM"
fun formatDateTime(dateTime: String): String {
    val value = LocalDateTime.parse(dateTime)
    return value.toLocalDate().format(shortDateFormat) + " · " + value.toLocalTime().format(timeFormat)
}

// "2027-06-01" to "2027-06-10" -> "Jun 1 – 10, 2027"
fun formatDateRange(start: String, end: String): String {
    val s = LocalDate.parse(start)
    val e = LocalDate.parse(end)
    return when {
        s.year != e.year -> "${s.format(shortDateFormat)}, ${s.year} – ${e.format(shortDateFormat)}, ${e.year}"
        s.month == e.month -> "${s.format(shortDateFormat)} – ${e.dayOfMonth}, ${e.year}"
        else -> "${s.format(shortDateFormat)} – ${e.format(shortDateFormat)}, ${e.year}"
    }
}

fun travelersLabel(count: Int): String = if (count == 1) "1 traveler" else "$count travelers"

// 25000 cents in "CAD" -> "$250.00"
fun formatMoney(cents: Long, currency: String): String {
    val format = NumberFormat.getCurrencyInstance(Locale.CANADA)
    try {
        format.currency = Currency.getInstance(currency)
    } catch (e: Exception) {
        // unknown code: keep the default currency symbol
    }
    return format.format(BigDecimal(cents).movePointLeft(2))
}

val CURRENCIES = listOf("CAD", "USD", "EUR", "GBP", "JPY", "CNY", "AUD", "MXN", "BRL", "QAR")

// The date picker works in milliseconds (UTC); the app stores "yyyy-MM-dd".
fun millisToIsoDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

fun isoDateToMillis(isoDate: String): Long =
    LocalDate.parse(isoDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
