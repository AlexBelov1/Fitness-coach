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
import androidx.compose.foundation.layout.width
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
import com.example.coach.ui.components.ExerciseImage
import com.example.coach.ui.components.MuscleIconsRow

@Composable
fun TrainerScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val program by vm.program.collectAsStateWithLifecycle()
    val days by vm.currentDays.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val summary by vm.lastWorkoutSummary.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var remaining by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener: (Int, Int, Boolean) -> Unit = { rem, tot, p ->
            remaining = rem; total = tot; paused = p
        }
        RestTimerService.observe(listener)
        onDispose { RestTimerService.unobserve(listener) }
    }

    var detailExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    val detail = detailExercise
    if (detail != null) {
        BackHandler { detailExercise = null }
        ExerciseDetailScreen(vm, detail) { detailExercise = null }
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
    var swapTarget by remember { mutableStateOf<ExerciseEntity?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
                        remaining = 0; total = 0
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
                Card(colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )) {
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
            ) { Text(if (showWarmup) "Скрыть разминку" else "Разминка") }
            OutlinedButton(
                onClick = { showLog = true },
                modifier = Modifier.weight(1f)
            ) { Text("Записать") }
        }

        if (showWarmup) {
            Card {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Разминка", fontWeight = FontWeight.Medium)
                    WarmupGenerator.warmupFor(exercises.firstOrNull()?.name ?: "")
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
                onOpenDetail = { detailExercise = ex },
                onSwap = { swapTarget = ex }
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

    val swap = swapTarget
    if (swap != null) {
        SwapDialog(
            exercise = swap,
            originalName = null,
            onDismiss = { swapTarget = null },
            onSwap = { newName ->
                vm.swapExercise(today.id, swap.name, newName)
                swapTarget = null
            }
        )
    }

    val s = summary
    if (s != null) {
        WorkoutSummaryDialog(summary = s, onDismiss = {
            vm.clearLastWorkoutSummary()
        })
    }
}

private fun formatTime(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60)

@Composable
fun ExerciseCard(
    ex: ExerciseEntity,
    onStartTimer: () -> Unit,
    onOpenDetail: () -> Unit,
    onSwap: () -> Unit
) {
    var showInfo by remember { mutableStateOf(false) }
    val info = remember(ex.name) { ExerciseLibrary.info(ex.name) }

    Card(Modifier.fillMaxWidth().clickable { onOpenDetail() }) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExerciseImage(exerciseName = ex.name, size = 64)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ex.name, fontWeight = FontWeight.Medium)
                    Text(
                        "${ex.sets} × ${ex.repsLow}-${ex.repsHigh} · отдых ${ex.restSec}с",
                        style = MaterialTheme.typography.bodySmall
                    )
                    info?.let {
                        MuscleIconsRow(muscles = it.primaryMuscles, iconSize = 20)
                    }
                }
                Text(
                    if (ex.currentWeightKg > 0) "${"%.1f".format(ex.currentWeightKg)} кг" else "—",
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onStartTimer) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text("Таймер")
                }
                TextButton(onClick = { showInfo = !showInfo }) {
                    Text(if (showInfo) "Скрыть" else "Техника")
                }
                TextButton(onClick = onSwap) {
                    Text("Заменить")
                }
            }
            if (showInfo) {
                info?.let { i ->
                    Text(
                        "Мышцы: ${i.primaryMuscles.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(i.technique, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Ошибки: ${i.commonMistakes.take(2).joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

// === Всё остальное из TrainerScreen (SwapDialog, LogDialog, SmallField) — БЕЗ ИЗМЕНЕНИЙ ===
