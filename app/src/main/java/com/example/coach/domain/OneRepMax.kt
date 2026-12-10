package com.example.coach.domain

object OneRepMax {
    fun epley(weight: Double, reps: Int): Double =
        if (reps <= 1) weight else weight * (1 + reps / 30.0)

    fun estimate(setHistory: List<Pair<Double, Int>>): Double {
        if (setHistory.isEmpty()) return 0.0
        return setHistory.takeLast(3).map { (w, r) -> epley(w, r) }.average()
    }
}
