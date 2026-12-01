package com.example.domain

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object Formatters {
    val cairoTimeZone: TimeZone = TimeZone.getTimeZone("Africa/Cairo")
    private val arabicEgyptLocale = Locale.Builder().setLanguage("ar").setRegion("EG").build()

    fun cairoCalendar(millis: Long = System.currentTimeMillis()): Calendar {
        return Calendar.getInstance(cairoTimeZone).apply {
            timeInMillis = millis
        }
    }

    fun combineDateAndTime(
        dateMillis: Long,
        hourOfDay: Int,
        minute: Int
    ): Long {
        val dateCal = cairoCalendar(dateMillis)
        return Calendar.getInstance(cairoTimeZone).apply {
            set(Calendar.YEAR, dateCal.get(Calendar.YEAR))
            set(Calendar.MONTH, dateCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, dateCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun updateDateKeepingTime(currentMillis: Long, pickedDateMillis: Long): Long {
        val currentCal = cairoCalendar(currentMillis)
        val pickedCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = pickedDateMillis
        }
        return Calendar.getInstance(cairoTimeZone).apply {
            set(Calendar.YEAR, pickedCal.get(Calendar.YEAR))
            set(Calendar.MONTH, pickedCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, pickedCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, currentCal.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, currentCal.get(Calendar.MINUTE))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun updateTimeKeepingDate(currentMillis: Long, hourOfDay: Int, minute: Int): Long {
        return combineDateAndTime(currentMillis, hourOfDay, minute)
    }

    fun formatEgp(amount: Double, includeCurrency: Boolean = true): String {
        val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = numberFormat.format(amount)
        return if (includeCurrency) "$formatted ج.م" else formatted
    }

    fun formatPercent(ratio: Float): String {
        val pct = (ratio * 100f).roundToInt()
        return "$pct%"
    }

    fun formatDate(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy", arabicEgyptLocale).apply {
            timeZone = cairoTimeZone
        }
        return sdf.format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", arabicEgyptLocale).apply {
            timeZone = cairoTimeZone
        }
        return sdf.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM yyyy • hh:mm a", arabicEgyptLocale).apply {
            timeZone = cairoTimeZone
        }
        return sdf.format(Date(millis))
    }

    fun formatDateShort(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply {
            timeZone = cairoTimeZone
        }
        return sdf.format(Date(millis))
    }

    fun formatDateTimeShort(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).apply {
            timeZone = cairoTimeZone
        }
        return sdf.format(Date(millis))
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0].toIntOrNull() ?: return monthKey
        val month = (parts[1].toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance(cairoTimeZone).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val sdf = SimpleDateFormat("MMMM yyyy", arabicEgyptLocale).apply {
            timeZone = cairoTimeZone
        }
        return sdf.format(cal.time)
    }

    fun monthKeyFromMillis(millis: Long): String {
        val cal = cairoCalendar(millis)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun yearFromMonthKey(monthKey: String): String =
        monthKey.substringBefore("-").ifBlank { currentYear() }

    fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String =
        monthKeyFromMillis(nowMillis)

    fun currentYear(nowMillis: Long = System.currentTimeMillis()): String {
        return cairoCalendar(nowMillis).get(Calendar.YEAR).toString()
    }

    fun monthBounds(monthKey: String): Pair<Long, Long> {
        val parts = monthKey.split("-")
        val cal = Calendar.getInstance(cairoTimeZone)
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(year, month, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val end = cal.timeInMillis
        return start to end
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val parts = monthKey.split("-")
        val cal = Calendar.getInstance(cairoTimeZone)
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(year, month, 1, 12, 0, 0)
        cal.add(Calendar.MONTH, deltaMonths)
        return monthKeyFromMillis(cal.timeInMillis)
    }

    fun elapsedAndTotalDaysInMonth(monthKey: String, nowMillis: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val parts = monthKey.split("-")
        val cal = Calendar.getInstance(cairoTimeZone)
        val year = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(year, month, 1)
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val currentKey = currentMonthKey(nowMillis)
        val elapsed = when {
            monthKey == currentKey -> cairoCalendar(nowMillis).get(Calendar.DAY_OF_MONTH).coerceIn(1, maxDays)
            monthKey < currentKey -> maxDays
            else -> 1
        }
        return elapsed to maxDays
    }

    fun periodBounds(period: ReportPeriod, monthKey: String, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = cairoCalendar(nowMillis)
        return when (period) {
            ReportPeriod.DAILY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val start = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                start to cal.timeInMillis
            }
            ReportPeriod.WEEKLY -> {
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                val end = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis to end
            }
            ReportPeriod.MONTHLY, ReportPeriod.CUSTOM -> monthBounds(monthKey)
        }
    }
}
