package com.example.coach.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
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
import androidx.glance.unit.ColorProvider
import androidx.glance.unit.dp
import com.example.coach.data.db.AppDatabase
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.WorkoutDayEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TrainerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = withContext(Dispatchers.IO) { loadState(context) }

        provideContent {
            GlanceTheme {
                Column(
                    modifier = androidx.glance.layout.fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Следующая тренировка",
                        style = TextStyle(
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface
                        )
                    )
                    Spacer(modifier = androidx.glance.layout.height(4.dp))
                    Text(
                        text = state.dayName ?: "Нет программы",
                        style = TextStyle(
                            fontWeight = FontWeight.Medium,
                            color = GlanceTheme.colors.primary
                        )
                    )
                    Spacer(modifier = androidx.glance.layout.height(4.dp))
                    Text(
                        text = state.exerciseHint,
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant)
                    )
                    Spacer(modifier = androidx.glance.layout.height(8.dp))
                    Row(modifier = androidx.glance.layout.fillMaxWidth()) {
                        Text(
                            text = "🔥 ${state.streak}",
                            style = TextStyle(
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onSurface
                            )
                        )
                    }
                }
            }
        }
    }

    private suspend fun loadState(context: Context): WidgetState {
        val db = AppDatabase.get(context)
        val profile = db.profile().get()
        val program = db.program().latest() ?: return WidgetState(null, "Создай программу", 0)
        val days = db.day().forProgram(program.id)
        if (days.isEmpty()) return WidgetState(null, "Программа пустая", profile?.streak ?: 0)

        val logs = db.log().all()
        val idx = logs.count { it.completed } % days.size
        val today = days[idx]
        val exercises = db.exercise().forDay(today.id)
        val first = exercises.firstOrNull()

        val hint = if (first != null) {
            if (first.currentWeightKg > 0.0)
                "${first.name}: ${"%.1f".format(first.currentWeightKg)} кг"
            else first.name
        } else "—"

        return WidgetState(
            dayName = today.name,
            exerciseHint = hint,
            streak = profile?.streak ?: 0
        )
    }
}

private data class WidgetState(
    val dayName: String?,
    val exerciseHint: String,
    val streak: Int
)
