package com.archieapps.maratona.core.logic

import kotlin.math.ceil
import kotlin.math.floor

object ProgressMath {
    private const val EPSILON = 1e-6

    fun percentOf(read: Double, total: Int?): Int? {
        if (total == null || total <= 0) return null
        return floor(read / total * 100 + EPSILON).toInt().coerceIn(0, 100)
    }

    fun readOf(percent: Double, total: Int?): Int? {
        if (total == null || total <= 0) return null
        return ceil(percent.coerceIn(0.0, 100.0) / 100 * total - EPSILON).toInt()
    }
}
