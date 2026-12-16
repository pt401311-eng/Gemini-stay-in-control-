package com.example.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

enum class TaskTimeBlock(val label: String, val hour: Int, val minute: Int) {
    MORNING("Morning", 8, 0),
    AFTERNOON("Afternoon", 14, 0),
    EVENING("Evening", 19, 0)
}

data class ParsedTaskInput(
    val cleanTitle: String,
    val detectedDate: LocalDate? = null,
    val detectedHour: Int? = null,
    val detectedMinute: Int? = null,
    val detectedTimeLabel: String? = null,
    val detectedNote: String? = null
) {
    val hasAnyDetection: Boolean
        get() = detectedDate != null || detectedHour != null || !detectedNote.isNullOrBlank()
}

/**
 * Lightweight offline natural-language task parser.
 * Example: "Draft sitrep tomorrow at 08:30 - include border & convoy notes"
 *   -> title: "Draft sitrep", date: tomorrow, time: 08:30, note: "include border & convoy notes"
 */
object TaskSmartParser {
    private val noteSeparatorRegex = Regex("""\s+(?:-|\|)\s+(.+)$""")
    private val time24Regex = Regex("""(?i)\b(?:at\s+)?([01]?\d|2[0-3]):([0-5]\d)\b""")
    private val time12Regex = Regex("""(?i)\b(?:at\s+)?(1[0-2]|0?[1-9])(?::([0-5]\d))?\s*(am|pm)\b""")
    private val monthDayRegex = Regex(
        """(?i)\b(?:on\s+)?(jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\s+(\d{1,2})\b"""
    )
    private val dayMonthRegex = Regex(
        """(?i)\b(?:on\s+)?(\d{1,2})\s+(jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\b"""
    )
    private val weekdayRegex = Regex(
        """(?i)\b(?:on\s+)?(monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thur|thu|friday|fri|saturday|sat|sunday|sun)\b"""
    )
    private val relativeDayRegex = Regex("""(?i)\b(today|tomorrow|tmr|tonight|next\s+week)\b""")
    private val blockRegex = Regex("""(?i)\b(?:in\s+the\s+|this\s+)?(morning|afternoon|evening|night)\b""")

    private val shortDateFmt = DateTimeFormatter.ofPattern("EEE, MMM d")
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a")

    fun parse(raw: String, today: LocalDate = LocalDate.now()): ParsedTaskInput {
        if (raw.isBlank()) return ParsedTaskInput("")

        var working = raw.trim()
        var note: String? = null
        var date: LocalDate? = null
        var hour: Int? = null
        var minute: Int? = null
        var timeLabel: String? = null

        // 1. Extract trailing note after " - " or " | "
        noteSeparatorRegex.find(working)?.let { match ->
            val extracted = match.groupValues[1].trim()
            if (extracted.isNotEmpty()) {
                note = extracted
                working = working.removeRange(match.range).trim()
            }
        }

        // 2. Extract 12-hour time first (e.g., "4pm", "8:30 am")
        time12Regex.find(working)?.let { match ->
            val rawHour = match.groupValues[1].toIntOrNull() ?: return@let
            val rawMin = match.groupValues[2].toIntOrNull() ?: 0
            val amPm = match.groupValues[3].lowercase()
            val h24 = when {
                amPm == "am" && rawHour == 12 -> 0
                amPm == "pm" && rawHour != 12 -> rawHour + 12
                else -> rawHour
            }
            if (h24 in 0..23 && rawMin in 0..59) {
                hour = h24
                minute = rawMin
                timeLabel = LocalTime.of(h24, rawMin).format(timeFmt)
                working = working.removeRange(match.range)
            }
        }

        // 3. Extract 24-hour time if not yet found (e.g., "08:30", "at 16:45")
        if (hour == null) {
            time24Regex.find(working)?.let { match ->
                val h24 = match.groupValues[1].toIntOrNull() ?: return@let
                val min = match.groupValues[2].toIntOrNull() ?: 0
                if (h24 in 0..23 && min in 0..59) {
                    hour = h24
                    minute = min
                    timeLabel = LocalTime.of(h24, min).format(timeFmt)
                    working = working.removeRange(match.range)
                }
            }
        }

        // 4. Extract time block ("morning", "afternoon", "evening", "night")
        if (hour == null) {
            blockRegex.find(working)?.let { match ->
                when (match.groupValues[1].lowercase()) {
                    "morning" -> {
                        hour = TaskTimeBlock.MORNING.hour
                        minute = TaskTimeBlock.MORNING.minute
                        timeLabel = TaskTimeBlock.MORNING.label
                    }
                    "afternoon" -> {
                        hour = TaskTimeBlock.AFTERNOON.hour
                        minute = TaskTimeBlock.AFTERNOON.minute
                        timeLabel = TaskTimeBlock.AFTERNOON.label
                    }
                    "evening" -> {
                        hour = TaskTimeBlock.EVENING.hour
                        minute = TaskTimeBlock.EVENING.minute
                        timeLabel = TaskTimeBlock.EVENING.label
                    }
                    "night" -> {
                        hour = 21
                        minute = 0
                        timeLabel = "Night"
                    }
                }
                working = working.removeRange(match.range)
            }
        }

        // 5. Extract relative day ("today", "tomorrow", "tonight", "next week")
        relativeDayRegex.find(working)?.let { match ->
            val token = match.groupValues[1].lowercase().replace(Regex("\\s+"), " ")
            when (token) {
                "today" -> date = today
                "tonight" -> {
                    date = today
                    if (hour == null) {
                        hour = 20
                        minute = 0
                        timeLabel = "Evening"
                    }
                }
                "tomorrow", "tmr" -> date = today.plusDays(1)
                "next week" -> date = today.plusDays(7)
            }
            working = working.removeRange(match.range)
        }

        // 6. Extract weekday name if no date yet (e.g., "Friday")
        if (date == null) {
            weekdayRegex.find(working)?.let { match ->
                val dow = parseDayOfWeek(match.groupValues[1])
                if (dow != null) {
                    date = today.with(TemporalAdjusters.next(dow))
                    working = working.removeRange(match.range)
                }
            }
        }

        // 7. Extract explicit month-day ("Dec 20" or "20 Dec")
        if (date == null) {
            monthDayRegex.find(working)?.let { match ->
                val month = parseMonth(match.groupValues[1])
                val day = match.groupValues[2].toIntOrNull()
                if (month != null && day != null && day in 1..31) {
                    date = safeUpcomingDate(today, month, day)
                    working = working.removeRange(match.range)
                }
            }
        }
        if (date == null) {
            dayMonthRegex.find(working)?.let { match ->
                val day = match.groupValues[1].toIntOrNull()
                val month = parseMonth(match.groupValues[2])
                if (month != null && day != null && day in 1..31) {
                    date = safeUpcomingDate(today, month, day)
                    working = working.removeRange(match.range)
                }
            }
        }

        // Tidy up dangling whitespace/punctuation
        val cleaned = working
            .replace(Regex("""\s{2,}"""), " ")
            .replace(Regex("""\s+(?:at|on)$""", RegexOption.IGNORE_CASE), "")
            .trim(' ', ',', ';', '-')
            .ifEmpty { raw.trim() }

        return ParsedTaskInput(
            cleanTitle = cleaned,
            detectedDate = date,
            detectedHour = hour,
            detectedMinute = minute,
            detectedTimeLabel = timeLabel,
            detectedNote = note
        )
    }

    fun formatDateChip(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(shortDateFmt)
    }

    fun formatTimeChip(hour: Int, minute: Int): String =
        LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)).format(timeFmt)

    private fun parseDayOfWeek(token: String): DayOfWeek? = when (token.lowercase()) {
        "monday", "mon" -> DayOfWeek.MONDAY
        "tuesday", "tues", "tue" -> DayOfWeek.TUESDAY
        "wednesday", "wed" -> DayOfWeek.WEDNESDAY
        "thursday", "thur", "thu" -> DayOfWeek.THURSDAY
        "friday", "fri" -> DayOfWeek.FRIDAY
        "saturday", "sat" -> DayOfWeek.SATURDAY
        "sunday", "sun" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseMonth(token: String): Month? = when (token.lowercase().take(3)) {
        "jan" -> Month.JANUARY
        "feb" -> Month.FEBRUARY
        "mar" -> Month.MARCH
        "apr" -> Month.APRIL
        "may" -> Month.MAY
        "jun" -> Month.JUNE
        "jul" -> Month.JULY
        "aug" -> Month.AUGUST
        "sep" -> Month.SEPTEMBER
        "oct" -> Month.OCTOBER
        "nov" -> Month.NOVEMBER
        "dec" -> Month.DECEMBER
        else -> null
    }

    private fun safeUpcomingDate(today: LocalDate, month: Month, day: Int): LocalDate? {
        val candidateYear = today.year
        val safeDay = day.coerceAtMost(month.length(today.isLeapYear))
        val thisYear = runCatching { LocalDate.of(candidateYear, month, safeDay) }.getOrNull() ?: return null
        return if (thisYear.isBefore(today)) {
            runCatching { LocalDate.of(candidateYear + 1, month, safeDay) }.getOrNull()
        } else {
            thisYear
        }
    }
}
