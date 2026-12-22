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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.SetLogEntity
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

    var currentWeight by remember(exercise.id) { mutableStateOf(exercise.currentWeightKg) }
    var showEditWeight by remember { mutableStateOf(false) }

    val isTime = ExerciseLibrary.isTimeBased(exercise.name)

    val grouped: List<Pair<Long, List<SetLogEntity>>> = remember(history) {
        history.groupBy { it.entryId }.toList().sortedBy { it.first }
    }

    val chartPoints = remember(grouped, isTime) {
        grouped.mapIndexed { i, (_, sets) ->
            val value = if (isTime) {
                sets.maxOfOrNull { it.reps.toFloat() } ?: 0f
            } else {
                sets.maxOfOrNull { it.weightKg.toFloat() } ?: 0f
            }
            ChartPoint(value, "Т${i + 1}")
        }
    }

    val oneRm = remember(grouped, isTime) {
        if (isTime) 0.0
        else {
            val bests = grouped.takeLast(3).mapNotNull { (_, sets) ->
                sets.maxByOrNull { OneRepMax.epley(it.weightKg, it.reps) }
            }
            OneRepMax.estimate(bests.map { it.weightKg to it.reps })
        }
    }

    val prSet = remember(history, isTime) {
        if (isTime) history.maxByOrNull { it.reps }
        else history.maxByOrNull { OneRepMax.epley(it.weightKg, it.reps) }
    }
    val prValue = remember(prSet, isTime) {
        prSet?.let {
            if (isTime) it.reps.toDouble()
            else OneRepMax.epley(it.weightKg, it.reps)
        } ?: 0.0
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

        Card {
            Row(
                Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!isTime) {
                    Column {
                        Text("Рабочий вес", style = MaterialTheme.typography.labelSmall)
                        Text(
                            if (currentWeight > 0) "${"%.1f".format(currentWeight)} кг" else "—",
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
                            if (prValue > 0) "${"%.1f".format(prValue)} кг" else "—",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Column {
                        Text("Макс. время", style = MaterialTheme.typography.labelSmall)
                        Text(
                            if (prValue > 0) "${prValue.toInt()} сек" else "—",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (!isTime) {
            OutlinedButton(
                onClick = { showEditWeight = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("✏️ Изменить рабочий вес вручную") }
        }

        Text(
            if (isTime) "Прогресс: максимум секунд" else "Прогресс веса",
            style = MaterialTheme.typography.titleMedium
        )
        LineChart(
            points = chartPoints,
            modifier = Modifier.fillMaxWidth().height(160.dp),
            yFormatter = { if (isTime) "%.0fс".format(it) else "%.1f".format(it) }
        )

        prSet?.let { s ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Лучший подход", fontWeight = FontWeight.Medium)
                    Text(
                        if (isTime) "${s.reps} сек (RPE ${s.rpe})"
                        else "${"%.1f".format(s.weightKg)} кг × ${s.reps} повт. (RPE ${s.rpe})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Text("Последние тренировки", style = MaterialTheme.typography.titleMedium)

        if (grouped.isEmpty()) {
            Text(
                "Пока нет записей. Отметь тренировку — и здесь появится история.",
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            grouped.takeLast(5).reversed().forEachIndexed { idx, (entryId, sets) ->
                val trainingNumber = grouped.size - idx
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Тренировка #$trainingNumber",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodySmall
                        )
                        sets.forEachIndexed { i, s ->
                            val repsText = if (s.repsLeft != null && s.repsRight != null) {
                                "Л ${s.repsLeft} / П ${s.repsRight}"
                            } else {
                                "${s.reps}"
                            }
                            Text(
                                if (isTime) "Подход ${i + 1}: ${s.reps} сек (RPE ${s.rpe})"
                                else "Подход ${i + 1}: ${"%.1f".format(s.weightKg)} кг × $repsText (RPE ${s.rpe})",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditWeight) {
        var txt by remember { mutableStateOf(currentWeight.toString()) }
        AlertDialog(
            onDismissRequest = { showEditWeight = false },
            title = { Text("Изменить рабочий вес") },
            text = {
                Column {
                    Text(
                        "Новое значение заменит текущий вес. Авто-прогрессия продолжит работать от него.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    OutlinedTextField(
                        value = txt,
                        onValueChange = { txt = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("кг") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    txt.toDoubleOrNull()?.let { newKg ->
                        vm.setExerciseWeight(exercise.name, newKg)
                        currentWeight = newKg
                    }
                    showEditWeight = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showEditWeight = false }) { Text("Отмена") }
            }
        )
    }
}
