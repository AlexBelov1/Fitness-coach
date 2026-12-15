package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.domain.Periodization
import com.example.coach.domain.Phase
import com.example.coach.domain.WarmupGenerator
import com.example.coach.service.RestTimerService
import com.example.coach.ui.CoachViewModel

@Composable
fun TrainerScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val program by vm.program.collectAsStateWithLifecycle()
    val days by vm.currentDays.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()

    val context = LocalContext.current

    // Состояние таймера (глобальный observable RestTimerService)
    var remaining by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener: (Int, Int, Boolean) -> Unit = { rem, tot, p ->
            remaining = rem
            total = tot
            paused = p
        }
        RestTimerService.observe(listener)
        onDispose { RestTimerService.unobserve(listener) }
    }

    // ---- Детальный экран упражнения ----
    var detailExercise by remember { mutableStateOf<ExerciseEntity?>(null) }

    val detail = detailExercise
    if (detail != null) {
        BackHandler { detailExercise = null }
        ExerciseDetailScreen(
            vm = vm,
            exercise = detail,
            onBack = { detailExercise = null }
        )
        return
    }

    if (days.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Программа генерируется…")
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    vm.saveProfile(profile, regenerate = true)
                }) { Text("Сгенерировать заново") }
            }
        }
        return
    }

    val idx = logs.count { it.completed } % days.size
    val today = days[idx]
    val exercises by vm.exercisesFor(today.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showLog by remember { mutableStateOf(false) }
    var showWarmup by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ---- Плашка таймера (только когда активен) ----
        if (remaining > 0 || total > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "⏱ Отдых: ${formatTime(remaining)}${if (paused) " (пауза)" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = {
                        RestTimerService.cancel(context)
                        remaining = 0
                        total = 0
                    }) { Text("Стоп") }
                }
            }
        }

        Text(
            "Сегодня: ${today.name}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        program?.let { p ->
            val phase = runCatching { Phase.valueOf(p.phase) }
                .getOrDefault(Phase.ACCUMULATION)
            Text(
                "Неделя ${p.mesocycleWeek} · ${Periodization.phaseLabel(phase)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (phase == Phase.DELOAD) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Text(
                        "⚠️ Неделя разгрузки: −40% объёма. Не гонись за весом, дай телу восстановиться.",
                        Modifier.padding(12.dp)
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showWarmup = !showWarmup },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (showWarmup) "Скрыть разминку" else "Разминка")
            }
            OutlinedButton(
                onClick = { showLog = true },
                modifier = Modifier.weight(1f)
            ) {
                Text("Записать")
            }
        }

        if (showWarmup) {
            Card {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Разминка", fontWeight = FontWeight.Medium)
                    WarmupGenerator
                        .warmupFor(exercises.firstOrNull()?.name ?: "")
                        .forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    Text("Заминка", fontWeight = FontWeight.Medium)
                    WarmupGenerator.cooldown.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        exercises.forEach { ex ->
            ExerciseCard(
                ex = ex,
                onStartTimer = {
                    RestTimerService.start(context, ex.restSec)
                    remaining = ex.restSec
                    total = ex.restSec
                },
                onOpenDetail = { detailExercise = ex }
            )
        }

        Spacer(Modifier.height(8.dp))
        Button(onClick = { showLog = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Отметить тренировку")
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showLog) {
        LogDialog(
            dayName = today.name,
            exercises = exercises,
            onDismiss = { showLog = false }
        ) { sets, completed ->
            vm.logWorkout(today.name, completed, exercises, sets)
            showLog = false
        }
    }
}

private fun formatTime(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

@Composable
fun ExerciseCard(
    ex: ExerciseEntity,
    onStartTimer: () -> Unit,
    onOpenDetail: () -> Unit
) {
    var showInfo by remember { mutableStateOf(false) }
    Card(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(ex.name, fontWeight = FontWeight.Medium)
                    Text(
                        "${ex.sets} × ${ex.repsLow}-${ex.repsHigh} · отдых ${ex.restSec}с",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    if (ex.currentWeightKg > 0) "${"%.1f".format(ex.currentWeightKg)} кг" else "—",
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onStartTimer) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text("Таймер")
                }
                TextButton(onClick = { showInfo = !showInfo }) {
                    Text(if (showInfo) "Скрыть" else "Техника")
                }
            }
            if (showInfo) {
                ExerciseLibrary.info(ex.name)?.let { info ->
                    Text(
                        "Мышцы: ${info.primaryMuscles.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(info.technique, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Ошибки: ${info.commonMistakes.take(2).joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun LogDialog(
    dayName: String,
    exercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onConfirm: (List<SetLogEntity>, Boolean) -> Unit
) {
    class Row(
        val name: String,
        val weight: MutableState<String>,
        val sets: MutableState<String>,
        val reps: MutableState<String>,
        val rpe: MutableState<Float>,
        val done: MutableState<Boolean>
    )

    val rows = remember(dayName) {
        exercises.map { ex ->
            Row(
                name = ex.name,
                weight = mutableStateOf(ex.currentWeightKg.toString()),
                sets = mutableStateOf(ex.sets.toString()),
                reps = mutableStateOf(((ex.repsLow + ex.repsHigh) / 2).toString()),
                rpe = mutableStateOf(7f),
                done = mutableStateOf(true)
            )
        }
    }
    var completedAll by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Тренировка: $dayName") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEach { r ->
                    Card {
                        Column(
                            Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = r.done.value,
                                    onCheckedChange = { r.done.value = it }
                                )
                                Text(
                                    r.name,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SmallField("кг", r.weight.value, Modifier.weight(1f)) {
                                    r.weight.value = it
                                }
                                SmallField("подх.", r.sets.value, Modifier.weight(1f)) {
                                    r.sets.value = it.filter { c -> c.isDigit() }
                                }
                                SmallField("повт.", r.reps.value, Modifier.weight(1f)) {
                                    r.reps.value = it.filter { c -> c.isDigit() }
                                }
                            }
                            Text(
                                "RPE: ${r.rpe.value.toInt()}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Slider(
                                value = r.rpe.value,
                                onValueChange = { r.rpe.value = it },
                                valueRange = 1f..10f,
                                steps = 8
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = completedAll,
                        onCheckedChange = { completedAll = it }
                    )
                    Text("Выполнено полностью")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val sets = rows.filter { it.done.value }.map { r ->
                    SetLogEntity(
                        entryId = 0,
                        exerciseName = r.name,
                        sets = r.sets.value.toIntOrNull() ?: 3,
                        reps = r.reps.value.toIntOrNull() ?: 8,
                        weightKg = r.weight.value.toDoubleOrNull() ?: 0.0,
                        rpe = r.rpe.value.toInt()
                    )
                }
                onConfirm(sets, completedAll)
            }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
fun SmallField(
    label: String,
    value: String,
    modifier: Modifier,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
