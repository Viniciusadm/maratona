package com.archieapps.maratona.core.logic

import com.archieapps.maratona.core.model.HistoryEntry
import com.archieapps.maratona.core.model.ReadingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class WeekDay(val date: LocalDate, val read: Boolean)

data class WeekSummary(val days: List<WeekDay>, val pages: Int, val streak: Int) {
    val activeDays: Int
        get() = days.count { it.read }
}

object WeekStats {
    fun of(entries: List<HistoryEntry>, today: LocalDate = LocalDate.now()): WeekSummary {
        val progress = entries.filter { it.tipo != "avaliacao" && it.tipo != "pausa" }
        val dated = progress.mapNotNull { entry -> DateText.parse(entry.registradoAt)?.let { entry to it } }
        val readDays = dated.map { it.second }.toSet()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val days = (0L until 7L).map { monday.plusDays(it) }.map { WeekDay(it, it in readDays) }

        val pages = dated
            .groupBy { (entry, _) -> entry.userDesafioId ?: entry.userDesafio?.id ?: entry.edicaoId ?: entry.id }
            .values
            .sumOf { list ->
                list.sortedBy { it.first.registradoAt }
                    .zipWithNext()
                    .filter { (older, newer) ->
                        older.first.mode == ReadingMode.Pages && newer.first.mode == ReadingMode.Pages && !newer.second.isBefore(monday)
                    }
                    .sumOf { (older, newer) -> (newer.first.lidas - older.first.lidas).toLong().coerceAtLeast(0).toInt() }
            }

        var cursor = if (today in readDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in readDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return WeekSummary(days, pages, streak)
    }
}
