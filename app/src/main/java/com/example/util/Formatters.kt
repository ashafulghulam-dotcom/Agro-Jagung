package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val IndonesianLocale = Locale("id", "ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(IndonesianLocale)
    val prefix = if (amount < 0) "-Rp " else "Rp "
    return "$prefix${formatter.format(abs(amount))}"
}

fun formatRupiahCompact(amount: Long): String {
    val absVal = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        absVal >= 1_000_000_000L -> "${sign}Rp ${String.format(IndonesianLocale, "%.1f", absVal / 1_000_000_000.0)} M"
        absVal >= 1_000_000L -> "${sign}Rp ${String.format(IndonesianLocale, "%.1f", absVal / 1_000_000.0)} jt"
        absVal >= 1_000L -> "${sign}Rp ${String.format(IndonesianLocale, "%.0f", absVal / 1_000.0)} rb"
        else -> "${sign}Rp $absVal"
    }
}

fun formatWeight(kg: Double): String {
    return if (kg >= 1000.0) {
        "${String.format(IndonesianLocale, "%.2f", kg / 1000.0)} ton"
    } else {
        val formatted = if (kg % 1.0 == 0.0) kg.toLong().toString()
        else String.format(IndonesianLocale, "%.1f", kg)
        "$formatted kg"
    }
}

fun formatDecimal(value: Double, decimals: Int = 1): String =
    String.format(IndonesianLocale, "%.${decimals}f", value)

fun currentMonthKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
    return sdf.format(Date())
}

fun monthKeyFromMillis(millis: Long): String {
    val safeMillis = if (millis > 0L) millis else System.currentTimeMillis()
    return SimpleDateFormat("yyyy-MM", Locale.US).format(Date(safeMillis))
}

fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    val parts = monthKey.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
    val month = (parts.getOrNull(1)?.toIntOrNull() ?: 12) - 1
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
}

fun formatMonthKeyIndonesian(monthKey: String): String {
    val parts = monthKey.split("-")
    if (parts.size != 2) return monthKey
    val monthName = when (parts[1]) {
        "01" -> "Januari"
        "02" -> "Februari"
        "03" -> "Maret"
        "04" -> "April"
        "05" -> "Mei"
        "06" -> "Juni"
        "07" -> "Juli"
        "08" -> "Agustus"
        "09" -> "September"
        "10" -> "Oktober"
        "11" -> "November"
        "12" -> "Desember"
        else -> parts[1]
    }
    return "$monthName ${parts[0]}"
}

fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM yyyy", IndonesianLocale).format(Date(millis))
}

fun formatShortDayMonth(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("dd MMM", IndonesianLocale).format(Date(millis))
}

fun formatTimeHHmm(millis: Long): String {
    if (millis <= 0L) return "-"
    return SimpleDateFormat("HH:mm", IndonesianLocale).format(Date(millis))
}
