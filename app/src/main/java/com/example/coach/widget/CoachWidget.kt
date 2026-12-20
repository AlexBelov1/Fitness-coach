package com.example.coach.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.coach.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

class CoachWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = withContext(Dispatchers.IO) { loadState(context) }

        provideContent {
            GlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Сегодня",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))

                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        WidgetMetric(
                            icon = "🏋️",
                            value = state.workoutHint,
                            label = "Трен.",
                            modifier = GlanceModifier.defaultWeight()
                        )
                        WidgetMetric(
                            icon = "👟",
                            value = if (state.steps > 0) "${state.steps}" else "—",
                            label = "Шаги",
                            modifier = GlanceModifier.defaultWeight()
                        )
                        WidgetMetric(
                            icon = "💧",
                            value = "${state.waterMl}",
                            label = "Вода",
                            modifier = GlanceModifier.defaultWeight()
                        )
                        WidgetMetric(
                            icon = "🍽",
                            value = "${state.calories}",
                            label = "Ккал",
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                }
            }
        }
    }

    private suspend fun loadState(context: Context): WidgetState {
        val db = AppDatabase.get(context)
        val program = db.program().latest()

        // Тренировка
        val days = program?.let { db.day().forProgram(it.id) } ?: emptyList()
        val logs = db.log().all()
        val workoutHint = if (days.isEmpty()) "—"
        else {
            val idx = logs.count { it.completed } % days.size
            days[idx].name.take(10)
        }

        // Вода
        val todayStart = startOfDay()
        val water = db.waterDao().getForDay(todayStart)?.totalMl ?: 0

        // Калории
        val dayEnd = todayStart + 24 * 3600 * 1000L
        val food = db.foodDao().allEntries().filter { it.date in todayStart until dayEnd }
        val calories = food.sumOf { it.calories }.toInt()

        // Шаги пока 0 (Health Connect из виджета не читаем — сложно)
        val steps = 0

        return WidgetState(
            workoutHint = workoutHint,
            steps = steps,
            waterMl = water,
            calories = calories
        )
    }

    private fun startOfDay(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

@androidx.glance.layout.Composable
private fun WidgetMetric(
    icon: String,
    value: String,
    label: String,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = androidx.glance.layout.Alignment.CenterHorizontally
    ) {
        Text(
            text = icon,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant)
        )
        Text(
            text = value,
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                color = GlanceTheme.colors.onSurface
            )
        )
        Text(
            text = label,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant)
        )
    }
}

private data class WidgetState(
    val workoutHint: String,
    val steps: Int,
    val waterMl: Int,
    val calories: Int
)
