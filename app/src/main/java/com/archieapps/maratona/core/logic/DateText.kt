package com.archieapps.maratona.core.logic

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateText {
    private val BR = Locale("pt", "BR")
    private val numeric = DateTimeFormatter.ofPattern("dd/MM/yyyy", BR)
    private val dayMonth = DateTimeFormatter.ofPattern("d 'de' MMM", BR)
    private val dayMonthLong = DateTimeFormatter.ofPattern("d 'de' MMMM", BR)
    private val monthYear = DateTimeFormatter.ofPattern("MMM'/'yy", BR)

    fun parse(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) {
            return null
        }

        val text = raw.trim()
        if (text.length > 10 && text[10] == 'T' && !text.startsWith("T00:00:00", 10)) {
            runCatching { return Instant.parse(text).atZone(ZoneId.systemDefault()).toLocalDate() }
        }
        return runCatching { LocalDate.parse(text.take(10)) }.getOrNull()
    }

    fun clock(raw: String?): String? {
        val text = raw?.trim() ?: return null
        if (text.length <= 10 || text[10] != 'T' || text.startsWith("T00:00:00", 10)) return null
        val instant = runCatching { Instant.parse(text) }.getOrNull() ?: return null
        val time = instant.atZone(ZoneId.systemDefault()).toLocalTime()
        return "%02d:%02d".format(time.hour, time.minute)
    }

    fun ago(raw: String?, now: Instant = Instant.now()): String {
        val instant = raw?.let { runCatching { Instant.parse(it.trim()) }.getOrNull() } ?: return short(raw)
        val minutes = Duration.between(instant, now).toMinutes()
        return when {
            minutes < 1 -> "agora"
            minutes < 60 -> "há $minutes min"
            minutes < 24 * 60 -> "há ${minutes / 60} h"
            else -> short(raw)
        }
    }

    fun short(raw: String?, today: LocalDate = LocalDate.now()): String {
        val date = parse(raw) ?: return "—"

        return when (ChronoUnit.DAYS.between(date, today)) {
            0L -> "hoje"
            1L -> "ontem"
            in 2L..6L -> "há ${ChronoUnit.DAYS.between(date, today)} dias"
            else -> {
                val label = capitalize(date.format(dayMonth).replace(".", ""))
                if (date.year == today.year) label else "$label de ${date.year}"
            }
        }
    }

    fun long(raw: String?): String {
        val date = parse(raw) ?: return "—"

        return capitalize(date.format(dayMonthLong))
    }

    fun numeric(raw: String?): String = parse(raw)?.format(numeric) ?: "—"

    fun relativeOrNull(raw: String?, today: LocalDate = LocalDate.now()): String? {
        val date = parse(raw) ?: return null

        return when (val days = ChronoUnit.DAYS.between(date, today)) {
            0L -> "hoje"
            1L -> "ontem"
            in 2L..6L -> "há $days dias"
            else -> null
        }
    }

    fun range(from: String?, to: String?): String {
        val start = parse(from)
        val end = parse(to)

        if (start == null || end == null) {
            return "—"
        }

        val startLabel = capitalize(start.format(dayMonth).replace(".", ""))
        val endLabel = capitalize(end.format(dayMonth).replace(".", ""))

        return if (start.year == end.year) {
            "$startLabel – $endLabel de ${end.year}"
        } else {
            "$startLabel/${start.year} – $endLabel/${end.year}"
        }
    }

    fun bucket(raw: String, granularity: String? = null): String {
        val weekly = Regex("^(\\d{4})-(\\d{2})$").find(raw)
        if (weekly != null && (granularity == "week" || weekly.groupValues[2].toInt() > 12)) {
            return "Sem ${weekly.groupValues[2].toInt()}"
        }

        val monthly = Regex("^(\\d{4})-(\\d{2})$").find(raw)
        if (monthly != null) {
            val date = runCatching {
                LocalDate.of(monthly.groupValues[1].toInt(), monthly.groupValues[2].toInt(), 1)
            }.getOrNull() ?: return raw

            return capitalize(date.format(monthYear).replace(".", ""))
        }

        val daily = parse(raw)
        if (daily != null) {
            return daily.format(DateTimeFormatter.ofPattern("d/MM", BR))
        }

        return raw
    }

    fun isFuture(raw: String?, today: LocalDate = LocalDate.now()): Boolean {
        val date = parse(raw) ?: return false

        return date.isAfter(today)
    }

    fun dayNumber(raw: String?): String = parse(raw)?.dayOfMonth?.toString()?.padStart(2, '0') ?: "--"

    fun monthAbbrev(raw: String?): String {
        val date = parse(raw) ?: return ""

        return date.format(DateTimeFormatter.ofPattern("MMM", BR)).replace(".", "").uppercase(BR)
    }

    private fun capitalize(value: String): String =
        value.replaceFirstChar { if (it.isLowerCase()) it.titlecase(BR) else it.toString() }
}
