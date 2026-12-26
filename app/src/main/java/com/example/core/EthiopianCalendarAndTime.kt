package com.example.core

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class EthiopianDate(val year: Int, val month: Int, val day: Int) {
    fun format(lang: String): String {
        val monthName = if (lang == "am") {
            EthiopianCalendarAndTime.monthsAm.getOrElse(month - 1) { "" }
        } else {
            EthiopianCalendarAndTime.monthsEn.getOrElse(month - 1) { "" }
        }
        return if (lang == "am") {
            "$monthName $day, $year ዓ.ም"
        } else {
            "$monthName $day, $year EC"
        }
    }
}

object EthiopianCalendarAndTime {
    private const val ETHIOPIA_TZ_ID = "Africa/Addis_Ababa"
    private const val ET_EPOCH_JDN = 1723856

    val ethiopiaTimeZone: TimeZone = TimeZone.getTimeZone(ETHIOPIA_TZ_ID)

    val monthsAm = listOf(
        "መስከረም", "ጥቅምት", "ኅዳር", "ታኅሣሥ", "ጥር", "የካቲት",
        "መጋቢት", "ሚያዝያ", "ግንቦት", "ሰኔ", "ሐምሌ", "ነሐሴ", "ጳጉሜ"
    )
    val monthsEn = listOf(
        "Meskerem", "Tikimt", "Hidar", "Tahsas", "Tir", "Yekatit",
        "Megabit", "Miazia", "Ginbot", "Sene", "Hamle", "Nehase", "Pagume"
    )

    private val weekdaysAm = listOf("ሰኞ", "ማክሰኞ", "ረቡዕ", "ሐሙስ", "ዓርብ", "ቅዳሜ", "እሁድ")
    private val weekdaysEn = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    private val quotesAm = listOf(
        "ትንሽ ዕለታዊ እድገት ወደ ትልቅ ስኬት ይመራል።" to "የዕለቱ መርህ",
        "ዛሬ የምትጀምረው ነገር የነገህን ውጤት ይወስናል።" to "ትኩረት እና ትጋት",
        "ጊዜህን በጥሩ ሁኔታ መጠቀም ራስህን ማክበር ነው።" to "የጊዜ አስተዳደር",
        "አንድ ተግባር በአንድ ጊዜ፣ በጽናት ጨርስ።" to "ቀጣይነት",
        "ስኬት የዕለት ተዕለት መልካም ልማዶች ውጤት ነው።" to "መልካም ልማድ",
        "ትልቅ ህልም በትንሽ እርምጃ ይጀምራል።" to "ራዕይ",
        "የዛሬን ስራ ለነገ አታስተላልፍ፤ ዛሬውኑ ጀምር።" to "ውጤታማነት",
    )

    private val quotesEn = listOf(
        "Small daily progress leads to big results." to "Daily Principle",
        "What you start today shapes your tomorrow." to "Focus & Grit",
        "Using your time well is respecting your future." to "Time Mastery",
        "One task at a time, finished with consistency." to "Consistency",
        "Success is the sum of small habits repeated daily." to "Good Habits",
        "Every big dream begins with one small step." to "Vision",
        "Start today what matters most — momentum follows action." to "Productivity",
    )

    /** Returns a Calendar anchored in Ethiopia time (UTC+3) when [useEthiopiaTz] is true. */
    fun nowCalendar(useEthiopiaTz: Boolean, millis: Long = System.currentTimeMillis()): Calendar {
        return if (useEthiopiaTz) {
            Calendar.getInstance(ethiopiaTimeZone).apply { timeInMillis = millis }
        } else {
            Calendar.getInstance().apply { timeInMillis = millis }
        }
    }

    /** Returns the greeting translation key based on 24-hour clock in the selected Calendar. */
    fun greetingKey(cal: Calendar): String {
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when {
            hour in 5..11 -> "morning"
            hour in 12..17 -> "afternoon"
            else -> "evening"
        }
    }

    /** Converts Gregorian YYYY-MM-DD (or Calendar) to Ethiopian calendar date using exact JDN math. */
    fun toEthiopianDate(cal: Calendar): EthiopianDate {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return gregorianToEthiopian(y, m, d)
    }

    fun toEthiopianDate(dateStr: String): EthiopianDate? {
        val parts = dateStr.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return gregorianToEthiopian(y, m, d)
    }

    fun gregorianToEthiopian(year: Int, month: Int, day: Int): EthiopianDate {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        val jdn = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045

        val r = (jdn - ET_EPOCH_JDN) % 1461
        val n = (r % 365) + 365 * (r / 1460)
        val etYear = 4 * ((jdn - ET_EPOCH_JDN) / 1461) + (r / 365) - (r / 1460)
        val etMonth = (n / 30) + 1
        val etDay = (n % 30) + 1
        return EthiopianDate(etYear, etMonth, etDay)
    }

    fun formatLocalizedEthiopianDate(cal: Calendar, lang: String): String {
        val monIdx = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val wd = (if (lang == "am") weekdaysAm else weekdaysEn)[monIdx]
        val et = toEthiopianDate(cal)
        return if (lang == "am") "$wd፣ ${et.format("am")}" else "$wd, ${et.format("en")}"
    }

    /** Formats a live Calendar in authentic Ethiopian 12-hour clock (e.g., 9:23:15 ከሰዓት). */
    fun formatEthiopianClock(cal: Calendar, lang: String, includeSeconds: Boolean = true): String {
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        return formatHourMinuteEthiopian(h24, min, if (includeSeconds) sec else null, lang)
    }

    /** Formats an HH:mm task time string into Ethiopian clock (e.g. "15:23" -> "9:23 ከሰዓት"). */
    fun formatTimeStringEthiopian(hhmm: String, lang: String): String {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return hhmm
        val h24 = parts[0].toIntOrNull() ?: return hhmm
        val min = parts[1].toIntOrNull() ?: return hhmm
        return formatHourMinuteEthiopian(h24, min, null, lang)
    }

    private fun formatHourMinuteEthiopian(h24: Int, min: Int, sec: Int?, lang: String): String {
        val etHour = ((h24 + 6) % 12).let { if (it == 0) 12 else it }
        val period = if (lang == "am") {
            when (h24) {
                in 6..11 -> "ጠዋት"
                in 12..17 -> "ከሰዓት"
                in 18..21 -> "ምሽት"
                else -> "ሌሊት"
            }
        } else {
            when (h24) {
                in 6..11 -> "Morning (ET)"
                in 12..17 -> "Afternoon (ET)"
                in 18..21 -> "Evening (ET)"
                else -> "Night (ET)"
            }
        }
        return if (sec != null) {
            String.format(Locale.US, "%d:%02d:%02d %s", etHour, min, sec, period)
        } else {
            String.format(Locale.US, "%d:%02d %s", etHour, min, period)
        }
    }

    /** Formats an international clock string for the given Calendar. */
    fun formatStandardClock(cal: Calendar, showEatTag: Boolean, lang: String = "en"): String {
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return if (lang == "am") {
            val base = String.format(Locale.US, "%02d:%02d", h, m)
            if (showEatTag) "$base (ዓለም አቀፍ)" else base
        } else {
            val h12 = (h % 12).let { if (it == 0) 12 else it }
            val ampm = if (h < 12) "AM" else "PM"
            val base = String.format(Locale.US, "%d:%02d %s", h12, m, ampm)
            if (showEatTag) "$base EAT" else base
        }
    }

    /** Formats a task time based on language & Ethiopian clock setting. */
    fun displayTaskTime(hhmm: String, lang: String, useEthiopianClock: Boolean): String {
        return if (useEthiopianClock && lang == "am") {
            formatTimeStringEthiopian(hhmm, "am")
        } else {
            hhmm
        }
    }

    /** Deterministic daily bilingual motivational quote. */
    fun dailyQuote(cal: Calendar, lang: String): Pair<String, String> {
        val list = if (lang == "am") quotesAm else quotesEn
        val idx = (cal.get(Calendar.DAY_OF_YEAR) + cal.get(Calendar.YEAR)) % list.size
        return list[idx]
    }
}
