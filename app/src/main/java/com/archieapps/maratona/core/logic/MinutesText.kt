package com.archieapps.maratona.core.logic

object MinutesText {
    fun short(minutes: Int): String {
        if (minutes <= 0) {
            return "0 min"
        }

        val hours = minutes / 60
        val rest = minutes % 60

        return when {
            hours == 0 -> "$rest min"
            rest == 0 -> "${hours}h"
            else -> "${hours}h ${rest}min"
        }
    }

    fun long(minutes: Int): String {
        if (minutes <= 0) {
            return "nenhum minuto"
        }

        val hours = minutes / 60
        val rest = minutes % 60
        val parts = buildList {
            if (hours > 0) add(if (hours == 1) "1 hora" else "$hours horas")
            if (rest > 0) add(if (rest == 1) "1 minuto" else "$rest minutos")
        }

        return parts.joinToString(" e ")
    }
}
