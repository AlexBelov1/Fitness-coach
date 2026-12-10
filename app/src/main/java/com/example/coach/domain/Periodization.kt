package com.example.coach.domain

import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.ProgramEntity

enum class Phase { ACCUMULATION, INTENSIFICATION, DELOAD }

object Periodization {
    private const val ACC_WEEKS = 3
    private const val INT_WEEKS = 2

    fun phaseFor(week: Int): Phase = when {
        week <= ACC_WEEKS -> Phase.ACCUMULATION
        week <= ACC_WEEKS + INT_WEEKS -> Phase.INTENSIFICATION
        else -> Phase.DELOAD
    }

    fun setsMultiplier(phase: Phase): Double = when (phase) {
        Phase.ACCUMULATION -> 1.0
        Phase.INTENSIFICATION -> 0.9
        Phase.DELOAD -> 0.5
    }

    fun repsAdjustment(phase: Phase, baseLow: Int, baseHigh: Int): Pair<Int, Int> =
        when (phase) {
            Phase.ACCUMULATION -> baseLow to baseHigh
            Phase.INTENSIFICATION -> (baseLow - 1).coerceAtLeast(3) to (baseHigh - 2).coerceAtLeast(5)
            Phase.DELOAD -> baseLow to baseHigh
        }

    fun shouldEarlyDeload(logs: List<LogEntity>, program: ProgramEntity): Boolean {
        if (program.phase == Phase.DELOAD.name) return false
        val recent = logs.filter { it.completed }.take(6)
        if (recent.size < 6) return false
        val first3 = recent.take(3).map { it.rpe }.average()
        val last3 = recent.takeLast(3).map { it.rpe }.average()
        return last3 > first3 + 0.8 && last3 >= 8.5
    }

    fun nextWeekState(current: ProgramEntity, logs: List<LogEntity>): Pair<Int, Phase> {
        val early = shouldEarlyDeload(logs, current)
        val nextWeek = current.mesocycleWeek + 1
        val phase = if (early) Phase.DELOAD else phaseFor(nextWeek)
        return nextWeek to phase
    }

    fun phaseLabel(p: Phase): String = when (p) {
        Phase.ACCUMULATION -> "Накопление (объём)"
        Phase.INTENSIFICATION -> "Интенсификация (сила)"
        Phase.DELOAD -> "Разгрузка (−40% объёма)"
    }
}
