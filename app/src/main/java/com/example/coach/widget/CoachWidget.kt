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
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.coach.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
                            label = "Тренировка",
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
        val profile = db.profile().get()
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
        val dayEnd = todayStart + 24 * 3600 * 1000
        val food = db.foodDao().flowForDay(todayStart, dayEnd).let { flow ->
            // В виджете нельзя collect, поэтому читаем через suspend-запрос
            // Используем прямой запрос через DAO (добавим метод позже, если нужно)
            // Пока — 0, если нет прямого метода. Но у нас есть allEntries()
            db.foodDao().allEntries().filter { it.date in todayStart until dayEnd }
        }
        val calories = food.sumOf { it.calories }.toInt()

        // Шаги — из Health Connect (если разрешено)
        // Для простоты показываем 0, если нет доступа
        val steps = 0 // TODO: интеграция с Health Connect в фоне

        return WidgetState(
            workoutHint = workoutHint,
            steps = steps,
            waterMl = water,
            calories = calories
        )
    }

    private fun startOfDay(): Long {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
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
            style = TextStyle(
                fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp),
                color = GlanceTheme.colors.onSurfaceVariant
            )
        )
    }
}

private data class WidgetState(
    val workoutHint: String,
    val steps: Int,
    val waterMl: Int,
    val calories: Int
)
