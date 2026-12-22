package com.example.coach.domain

import com.example.coach.data.db.ProfileEntity
import java.util.Calendar

/**
 * Утилиты для работы с началом недели.
 * Учитывает настройку пользователя: weekStartsMonday (Пн/Вс).
 */
object WeekUtils {

    /**
     * Возвращает timestamp начала текущей недели (00:00 первого дня).
     * Если weekStartsMonday = true — с понедельника, иначе с воскресенья.
     */
    fun startOfWeek(weekStartsMonday: Boolean): Long {
        val cal = Calendar.getInstance()
        val targetDay = if (weekStartsMonday) Calendar.MONDAY else Calendar.SUNDAY
        cal.set(Calendar.DAY_OF_WEEK, targetDay)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Удобная перегрузка с ProfileEntity. */
    fun startOfWeek(profile: ProfileEntity): Long =
        startOfWeek(profile.weekStartsMonday)
}
