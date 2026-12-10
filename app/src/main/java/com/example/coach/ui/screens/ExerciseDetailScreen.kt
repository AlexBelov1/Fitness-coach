package com.example.coach.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.domain.OneRepMax
import com.example.coach.ui.CoachViewModel

@Composable
fun ExerciseDetailScreen(
    vm: CoachViewModel,
    exercise: ExerciseEntity,
    onBack: () -> Unit
) {
    val history by vm.setHistoryFor(exercise.name)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    val recentSets = remember(history) { history.takeLast(3) }
    val oneRm = remember(recentSets) {
        OneRepMax.estimate(recentSets.map { it.weightKg to it.reps })
    }

    val prSet = remember(history) {
        history.maxByOrNull { OneRepMax.epley(it.weightKg, it.reps) }
    }
    val pr = remember(prSet) {
        prSet?.let { OneRepMax.epley(it.weightKg, it.reps) } ?: 0.0
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                exercise.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // ---- Ключевые показатели ----
        Card {
            Row(
                Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column {
                    Text("Рабочий вес", style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (exercise.currentWeightKg > 0)
                            "${"%.1f".format(exercise.currentWeightKg)} кг"
                        else "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column {
                    Text("1RM (расч.)", style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (oneRm > 0) "${"%.1f".format(oneRm)} кг" else "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column {
                    Text("PR", style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (pr > 0) "${"%.1f".format(pr)} кг" else "—",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ---- График веса ----
        Text("Прогресс веса", style = MaterialTheme.typography.titleMedium)
        LineChart(
            points = history.mapIndexed { i, s ->
                ChartPoint(s.weightKg.toFloat(), "${i + 1}")
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            yFormatter = { "%.1f".format(it) }
        )

        // ---- Лучший подход ----
        prSet?.let { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Лучший подход", fontWeight = FontWeight.Medium)
                    Text(
                        "${"%.1f".format(s.weightKg)} кг × ${s.reps} повт. (RPE ${s.rpe})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // ---- История подходов ----
        Text("Последние подходы", style = MaterialTheme.typography.titleMedium)

        if (history.isEmpty()) {
            Text(
                "Пока нет записей. Отметь тренировку — и здесь появится история.",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            history.takeLast(10).reversed().forEachIndexed { i, s ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .padding(10.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "№${history.size - i}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "${"%.1f".format(s.weightKg)} кг × ${s.reps} × ${s.sets}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "RPE ${s.rpe}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
