package com.example.coach.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.coach.data.ExerciseLibrary
import com.example.coach.ui.WorkoutSummary
import com.example.coach.ui.components.MuscleMap

@Composable
fun WorkoutSummaryDialog(
    summary: WorkoutSummary,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎉 Тренировка завершена") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    summary.dayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                // Метрики
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryMetric("Объём", "${summary.volume.toInt()}", Modifier.weight(1f))
                    SummaryMetric("RPE", "${summary.rpe}", Modifier.weight(1f))
                    SummaryMetric("🔥 Стрик", "${summary.streak}", Modifier.weight(1f))
                }

                // Калории (MET)
                if (summary.caloriesBurned > 0) {
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🔥 Сожжено", fontWeight = FontWeight.Medium)
                            Text(
                                "${summary.caloriesBurned.toInt()} ккал",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }

                // Новые PR
                if (summary.newPRs.isNotEmpty()) {
                    Text(
                        "🏆 Новые рекорды",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    summary.newPRs.forEach { (name, value) ->
                        val isTime = ExerciseLibrary.isTimeBased(name)
                        Text(
                            if (isTime) "• $name: ${value.toInt()} сек"
                            else "• $name: ${"%.1f".format(value)} кг",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Карта мышц
                if (summary.muscleLoad.isNotEmpty()) {
                    MuscleMap(loadByGroup = summary.muscleLoad)
                } else {
                    Text(
                        "Силовые упражнения не выполнялись — карта мышц пустая.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Отлично!") }
        }
    )
}

@Composable
private fun SummaryMetric(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(
            Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
