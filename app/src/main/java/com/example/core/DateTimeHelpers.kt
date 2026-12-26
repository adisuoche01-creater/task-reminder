package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateTimeHelpers {
    private val dateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val timeRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        return sdf.format(Date())
    }

    fun todayDateStr(cal: Calendar = Calendar.getInstance()): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun timeStr(cal: Calendar = Calendar.getInstance()): String {
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun clockDisplay(cal: Calendar, lang: String): String {
        val pattern = if (lang == "am") "HH:mm:ss" else "hh:mm:ss a"
        return SimpleDateFormat(pattern, Locale.US).format(cal.time)
    }

    fun addMinutesTimeStr(minutes: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MINUTE, minutes)
        return timeStr(cal)
    }

    fun addMinutesDateStr(minutes: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MINUTE, minutes)
        return todayDateStr(cal)
    }

    fun isValidDate(dateStr: String): Boolean {
        if (!dateRegex.matches(dateStr.trim())) return false
        return parseDueMillis(dateStr.trim(), "00:00") != null
    }

    fun isValidTime(timeStr: String): Boolean = timeRegex.matches(timeStr.trim())

    fun parseDueMillis(dueDate: String, dueTime: String): Long? {
        if (!dateRegex.matches(dueDate.trim()) || !timeRegex.matches(dueTime.trim())) return null
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
                isLenient = false
            }
            sdf.parse("${dueDate.trim()} ${dueTime.trim()}")?.time
        } catch (_: Exception) {
            null
        }
    }

    fun parseIsoMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        return try {
            val clean = iso.trim().replace("Z", "")
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                isLenient = false
            }
            sdf.parse(clean.take(19))?.time
        } catch (_: Exception) {
            null
        }
    }

    fun millisToIso(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatTimestamp(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return iso.replace("T", " ").take(19)
    }

    fun formatTimestampCompact(iso: String?): String {
        val full = formatTimestamp(iso)
        return if (full.length >= 16) full.substring(5, 16) else full
    }

    fun nextRecurrenceDate(dueDate: String, recurrence: String): String? {
        if (recurrence == "none") return null
        val millis = parseDueMillis(dueDate, "12:00") ?: return null
        val cal = Calendar.getInstance().apply { timeInMillis = millis }

        when (recurrence) {
            "daily" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "weekdays" -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                    cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                ) {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            "weekly" -> cal.add(Calendar.DAY_OF_YEAR, 7)
            "monthly" -> {
                val origDay = cal.get(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, minOf(origDay, maxDay))
            }
            else -> return null
        }
        return todayDateStr(cal)
    }

    fun isWithinQuietHours(
        enabled: Boolean,
        startHhmm: String,
        endHhmm: String,
        nowCal: Calendar = Calendar.getInstance()
    ): Boolean {
        if (!enabled) return false
        if (!isValidTime(startHhmm) || !isValidTime(endHhmm)) return false
        val (sh, sm) = startHhmm.trim().split(":").map { it.toInt() }
        val (eh, em) = endHhmm.trim().split(":").map { it.toInt() }
        val cur = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val start = sh * 60 + sm
        val end = eh * 60 + em
        if (start == end) return false
        return if (start < end) {
            cur in start until end
        } else {
            cur >= start || cur < end
        }
    }

    /** Returns Monday..Sunday date strings for the week containing [reference]. */
    fun currentWeekDates(reference: Calendar = Calendar.getInstance()): List<String> {
        val cal = (reference.clone() as Calendar)
        val monOffset = -((cal.get(Calendar.DAY_OF_WEEK) + 5) % 7)
        cal.add(Calendar.DAY_OF_YEAR, monOffset)
        return (0 until 7).map { idx ->
            val d = todayDateStr(cal)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            d
        }
    }

    /** Returns weeks of day numbers (0 = padding) starting on Monday for the given year & 0-based month. */
    fun monthCalendarGrid(year: Int, monthZeroBased: Int): List<List<Int>> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val leadingEmpty = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val cells = MutableList(leadingEmpty) { 0 }
        for (d in 1..daysInMonth) cells.add(d)
        while (cells.size % 7 != 0) cells.add(0)
        return cells.chunked(7)
    }

    fun dateStringFor(year: Int, monthZeroBased: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)

    /** Counts consecutive days ending today (or yesterday if none completed yet today) with at least one completed task. */
    fun calculateStreakDays(completedDates: Set<String>, reference: Calendar = Calendar.getInstance()): Int {
        if (completedDates.isEmpty()) return 0
        val cal = (reference.clone() as Calendar)
        var streak = 0
        val today = todayDateStr(cal)
        if (!completedDates.contains(today)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        while (completedDates.contains(todayDateStr(cal))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }
}
