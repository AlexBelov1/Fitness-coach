package com.example.coach.domain

import com.example.coach.data.db.WeightLogEntity
import kotlin.math.abs

object TdeeEngine {
    fun calibrate(
        weights: List<WeightLogEntity>,
        currentTdee: Double,
        goalAdjustmentKcal: Double
    ): Double? {
        if (weights.size < 4) return null
        val sorted = weights.sortedBy { it.date }
        val spanDays = (sorted.last().date - sorted.first().date) / (24 * 3600 * 1000.0)
        if (spanDays < 10) return null

        val firstAvg = sorted.take(3).map { it.weightKg }.average()
        val lastAvg = sorted.takeLast(3).map { it.weightKg }.average()
        val deltaKg = lastAvg - firstAvg

        val expected = -(goalAdjustmentKcal) * spanDays / 7700.0

        val diff = deltaKg - expected
        return when {
            abs(diff) < 0.3 -> null
            diff > 0.3 -> currentTdee - 100.0
            else -> currentTdee + 100.0
        }
    }
}
