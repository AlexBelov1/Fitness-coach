package com.example.coach.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.CheckInEntity
import com.example.coach.data.db.FoodEntryEntity
import com.example.coach.data.db.GoalEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.data.db.WeightLogEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ReportGenerator(private val context: Context) {

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 40f
    private val contentWidth = pageWidth - margin * 2

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 20f
        typeface = Typeface.DEFAULT_BOLD
    }

    private val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 14f
        typeface = Typeface.DEFAULT_BOLD
    }

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 11f
        typeface = Typeface.DEFAULT
    }

    private val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GRAY
        textSize = 10f
        typeface = Typeface.DEFAULT
    }

    private val headerCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        textSize = 10f
        typeface = Typeface.DEFAULT_BOLD
    }

    private val dividerPaint = Paint().apply {
        color = Color.LTGRAY
        strokeWidth = 0.5f
    }

    private var pageNumber = 1
    private lateinit var document: PdfDocument
    private lateinit var page: PdfDocument.Page
    private lateinit var canvas: android.graphics.Canvas
    private var y = margin

    /**
     * Генерирует PDF-отчёт и сохраняет в filesDir/reports/.
     */
    fun generate(
        profile: ProfileEntity,
        logs: List<LogEntity>,
        setLogs: List<SetLogEntity>,
        weights: List<WeightLogEntity>,
        measurements: List<MeasurementEntity>,
        foodEntries: List<FoodEntryEntity>,
        checkIns: List<CheckInEntity>,
        goals: List<GoalEntity>
    ): File {
        document = PdfDocument()
        pageNumber = 1
        newPage()

        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale("ru"))
        val now = Date()

        // --- Заголовок ---
        drawText("Отчёт о прогрессе", titlePaint)
        drawText("Дата: ${dateFmt.format(now)}", smallPaint, spacing = 20f)

        // --- Профиль ---
        drawSection("Профиль")
        drawText("Пол: ${if (profile.gender == "MALE") "Мужской" else "Женский"}", bodyPaint)
        drawText("Возраст: ${profile.age}", bodyPaint)
        drawText("Рост: ${profile.heightCm} см", bodyPaint)
        drawText("Текущий вес: ${"%.1f".format(profile.weightKg)} кг", bodyPaint)
        drawText("Стрик: ${profile.streak} / рекорд: ${profile.bestStreak}", bodyPaint)
        drawText("Цель: ${goalLabel(profile.goal)}", bodyPaint)
        spacing(20f)

        // --- Тренировки за 30 дней ---
        val thirtyDaysAgo = now.time - 30L * 24 * 3600 * 1000
        val recentLogs = logs.filter { it.date >= thirtyDaysAgo && it.completed }
            .sortedBy { it.date }

        drawSection("Тренировки за 30 дней (${recentLogs.size})")

        if (recentLogs.isEmpty()) {
            drawText("Нет тренировок за последние 30 дней", smallPaint)
        } else {
            drawTable(
                headers = listOf("Дата", "День", "Объём", "RPE"),
                columnX = listOf(0f, 90f, 330f, 420f),
                rows = recentLogs.take(30).map { log ->
                    listOf(
                        dateFmt.format(Date(log.date)),
                        log.dayName.take(16),
                        log.volume.toInt().toString(),
                        log.rpe.toString()
                    )
                }
            )
        }
        spacing(20f)

        // --- Прогресс по ключевым упражнениям (1RM) ---
        val prs = computePRs(setLogs)
        if (prs.isNotEmpty()) {
            drawSection("Личные рекорды (1RM / лучший подход)")
            prs.entries.sortedByDescending { it.value }.take(15).forEach { (name, value) ->
                val info = ExerciseLibrary.info(name)
                val displayName = info?.nameRu ?: name
                val isTime = ExerciseLibrary.isTimeBased(name)
                drawText(
                    "• $displayName: ${if (isTime) "${value.toInt()} сек" else "${"%.1f".format(value)} кг"}",
                    bodyPaint
                )
            }
            spacing(20f)
        }

        // --- Замеры ---
        if (measurements.isNotEmpty()) {
            drawSection("Замеры тела (последние)")
            measurements.take(3).forEach { m ->
                val parts = mutableListOf<String>()
                parts += dateFmt.format(Date(m.date))
                m.chestCm?.let { parts += "Грудь: ${"%.1f".format(it)}" }
                m.waistCm?.let { parts += "Талия: ${"%.1f".format(it)}" }
                m.hipCm?.let { parts += "Бёдра: ${"%.1f".format(it)}" }
                m.leftArmCm?.let { parts += "Бицепс Л: ${"%.1f".format(it)}" }
                m.rightArmCm?.let { parts += "П: ${"%.1f".format(it)}" }
                m.leftThighCm?.let { parts += "Бедро Л: ${"%.1f".format(it)}" }
                m.rightThighCm?.let { parts += "П: ${"%.1f".format(it)}" }
                drawText(parts.joinToString(" · "), bodyPaint)
            }
            spacing(20f)
        }

        // --- Питание (30 дней) ---
        val foodLast30 = foodEntries.filter { it.date >= thirtyDaysAgo }
        if (foodLast30.isNotEmpty()) {
            drawSection("Питание (средние за 30 дней)")
            val uniqueDays = foodLast30.groupBy {
                Calendar.getInstance().apply {
                    timeInMillis = it.date
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }.keys.size.coerceAtLeast(1)

            val avgCal = foodLast30.sumOf { it.calories } / uniqueDays
            val avgProt = foodLast30.sumOf { it.proteins } / uniqueDays
            val avgFat = foodLast30.sumOf { it.fats } / uniqueDays
            val avgCarb = foodLast30.sumOf { it.carbs } / uniqueDays

            drawText("Дней с записями: $uniqueDays", bodyPaint)
            drawText("Средние за день: ${avgCal.toInt()} ккал", bodyPaint)
            drawText(
                "Белки: ${avgProt.toInt()} г · Жиры: ${avgFat.toInt()} г · Углеводы: ${avgCarb.toInt()} г",
                bodyPaint
            )
            spacing(20f)
        }

        // --- Готовность (чек-ины) ---
        val recentCheckIns = checkIns.filter { it.date >= thirtyDaysAgo }
        if (recentCheckIns.isNotEmpty()) {
            drawSection("Готовность (средняя за 30 дней)")
            val avgReadiness = recentCheckIns.map { it.readiness }.average()
            val avgSleep = recentCheckIns.map { it.sleepHours }.average()
            drawText("Средняя готовность: ${avgReadiness.toInt()} / 100", bodyPaint)
            drawText("Средний сон: ${"%.1f".format(avgSleep)} ч", bodyPaint)
            spacing(20f)
        }

        // --- Цели ---
        if (goals.isNotEmpty()) {
            drawSection("Цели")
            goals.forEach { g ->
                val targetDate = g.targetDate?.let { dateFmt.format(Date(it)) } ?: "без срока"
                drawText("• ${g.title} (до $targetDate)", bodyPaint)
            }
            spacing(20f)
        }

        // --- Футер ---
        if (y > pageHeight - margin - 30) newPage()
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 10f
        drawText("Сгенерировано приложением «Тренер». Не заменяет консультацию врача.", smallPaint)

        document.finishPage(page)

        // --- Сохраняем в файл ---
        val reportsDir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, "report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()

        return file
    }

    // ============================ ВСПОМОГАТЕЛЬНОЕ ============================

    private fun newPage() {
        if (::page.isInitialized) document.finishPage(page)
        page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        canvas = page.canvas
        y = margin
        pageNumber++
    }

    private fun ensureSpace(needed: Float) {
        if (y + needed > pageHeight - margin) newPage()
    }

    private fun drawText(text: String, paint: Paint, spacing: Float = 14f) {
        ensureSpace(spacing)
        canvas.drawText(text, margin, y, paint)
        y += spacing
    }

    private fun drawSection(title: String) {
        ensureSpace(28f)
        canvas.drawText(title, margin, y, h2Paint)
        y += 6f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f
    }

    private fun spacing(pts: Float) {
        y += pts
    }

    private fun drawTable(
        headers: List<String>,
        columnX: List<Float>,
        rows: List<List<String>>
    ) {
        // Заголовок таблицы
        ensureSpace(20f)
        headers.forEachIndexed { i, h ->
            canvas.drawText(h, margin + columnX[i], y, headerCellPaint)
        }
        y += 4f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 12f

        // Строки
        rows.forEach { row ->
            ensureSpace(14f)
            row.forEachIndexed { i, cell ->
                canvas.drawText(cell, margin + columnX[i], y, bodyPaint)
            }
            y += 14f
        }
    }

    private fun computePRs(setLogs: List<SetLogEntity>): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        setLogs.groupBy { it.exerciseName }.forEach { (name, sets) ->
            val isTime = ExerciseLibrary.isTimeBased(name)
            val best = if (isTime) sets.maxOfOrNull { it.reps.toDouble() } ?: 0.0
            else sets.maxOfOrNull { it.weightKg } ?: 0.0
            if (best > 0.0) result[name] = best
        }
        return result
    }

    private fun goalLabel(goal: String): String = when (goal) {
        "STRENGTH" -> "Сила"
        "HYPERTROPHY" -> "Масса"
        "FAT_LOSS" -> "Жиросжигание"
        else -> goal
    }
}
