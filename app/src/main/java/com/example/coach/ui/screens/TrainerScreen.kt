package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import java.util.Calendar

@Composable
fun TrainerScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val program by vm.program.collectAsStateWithLifecycle()
    val days by vm.currentDays.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val summary by vm.lastWorkoutSummary.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val todayCheckIn = remember(checkIns) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val today = cal.timeInMillis
        checkIns.firstOrNull { it.date == today }
    }

    // --- Шаги из Health Connect ---
    var todaySteps by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) {
        try {
            if (vm.isHealthConnectAvailable() && vm.hasHealthConnectPermissions()) {
                val steps = vm.readStepsFromHealthConnect()
                if (steps > 0) todaySteps = steps
            }
        } catch (_: Exception) {}
    }

    // --- Состояние таймера ---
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

    // --- Навигация ---
    var detailExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showEditProgram by remember { mutableStateOf(false) }

    if (showEditProgram) {
        BackHandler { showEditProgram = false }
        EditProgramScreen(vm = vm, onBack = { showEditProgram = false })
        return
    }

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
                OutlinedButton(onClick = { vm.saveProfile(profile, regenerate = true) }) {
                    Text("Сгенерировать заново")
                }
            }
        }
        return
    }

    // Ротация: считаем ВСЕ записи (включая пропущенные), чтобы skip сдвигал ротацию
    val idx = logs.size % days.size
    val today = days[idx]
    val exercises by vm.exercisesFor(today.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showLog by remember { mutableStateOf(false) }
    var showWarmup by remember { mutableStateOf(false) }
    var swapTarget by remember { mutableStateOf<ExerciseEntity?>(null) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (remaining > 0 || total > 0) {
                Spacer(Modifier.height(60.dp))
            }

            // ---- Карточка шагов ----
            val steps = todaySteps
            if (steps != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("👟 Шаги за сегодня", fontWeight = FontWeight.Medium)
                        Text(
                            "$steps",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // ---- Баннер чек-ина ----
            if (todayCheckIn != null) {
                val readiness = todayCheckIn.readiness
                val color = when {
                    readiness >= 75 -> MaterialTheme.colorScheme.primaryContainer
                    readiness >= 60 -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.errorContainer
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = color),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Готовность сегодня: $readiness / 100", fontWeight = FontWeight.Bold)
                        Text(
                            when {
                                readiness >= 75 -> "Отличное состояние — работай в полную силу"
                                readiness >= 60 -> "Хорошее состояние — следи за RPE"
                                else -> "⚠️ Низкая готовность — снизь вес на 10–15% или сократи подходы"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // ---- Заголовок с кнопкой «Редактировать» ----
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Сегодня: ${today.name}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = { showEditProgram = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Редактировать программу")
                }
            }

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
                            .forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                        Text("Заминка", fontWeight = FontWeight.Medium)
                        WarmupGenerator.cooldown.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

                       exercises.forEachIndexed { index, ex ->
                val nextEx = exercises.getOrNull(index + 1)
                val isInSuperset = ex.supersetGroup != null
                val isLastInSuperset = isInSuperset && (
                    nextEx == null || nextEx.supersetGroup != ex.supersetGroup
                )
                val prevEx = exercises.getOrNull(index - 1)
                val isFirstInSuperset = isInSuperset && (
                    prevEx == null || prevEx.supersetGroup != ex.supersetGroup
                )

                ExerciseCard(
                    ex = ex,
                    onStartTimer = {
                        // Если это НЕ последнее упражнение в суперсете — не запускаем таймер
                        if (!isInSuperset || isLastInSuperset) {
                            RestTimerService.start(context, ex.restSec)
                            remaining = ex.restSec
                            total = ex.restSec
                        }
                    },
                    onOpenDetail = { detailExercise = ex },
                    onSwap = { swapTarget = ex },
                    isInSuperset = isInSuperset,
                    isLastInSuperset = isLastInSuperset
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showLog = true },
                    modifier = Modifier.weight(1f)
                ) { Text("Отметить") }
                OutlinedButton(
                    onClick = { vm.skipWorkout(today.name) },
                    modifier = Modifier.weight(1f)
                ) { Text("Пропустить") }
            }

            Spacer(Modifier.height(24.dp))
        }

        // ---- Закреплённая плашка таймера ----
        if (remaining > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp)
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
        } else if (total > 0) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp)
            ) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "⏰ Время подхода!",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { remaining = 0; total = 0 }) { Text("Ок") }
                }
            }
        }
    }

    if (showLog) {
        LogDialog(
            dayName = today.name,
            exercises = exercises,
            useRir = profile.useRir,
            onDismiss = { showLog = false }
        ) { sets, completed, note ->
            vm.logWorkout(today.name, completed, exercises, sets, note)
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
    onSwap: () -> Unit,
    isInSuperset: Boolean = false,
    isLastInSuperset: Boolean = true
) {
    var showInfo by remember { mutableStateOf(false) }
    val info = remember(ex.name) { ExerciseLibrary.info(ex.name) }

        Card(
        Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
            .then(
                if (isInSuperset) Modifier.border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.tertiary,
                    shape = RoundedCornerShape(12.dp)
                ) else Modifier
            )
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isInSuperset) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "🔗 СУПЕРСЕТ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    if (!isLastInSuperset) {
                        Text(
                            "без отдыха →",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically)  {
                ExerciseImage(exerciseName = ex.name, size = 64)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        info?.nameRu ?: ex.name,
                        fontWeight = FontWeight.Medium
                    )
                                        Text(
                        if (ex.repsPerSet != null && ex.repsPerSet.isNotBlank()) {
                            "${ex.sets} × ${ex.repsPerSet} · отдых ${ex.restSec}с"
                        } else {
                            "${ex.sets} × ${ex.repsLow}-${ex.repsHigh} · отдых ${ex.restSec}с"
                        },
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
                    if (i.technique.isBlank()) {
                        Text(
                            "Описание техники отсутствует",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(i.technique, style = MaterialTheme.typography.bodySmall)
                    }
                    if (i.commonMistakes.isNotEmpty()) {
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
}

@Composable
fun SwapDialog(
    exercise: ExerciseEntity,
    originalName: String?,
    onDismiss: () -> Unit,
    onSwap: (String) -> Unit
) {
    val alts = remember(exercise.name) {
        ExerciseLibrary.alternatives(exercise.name).filter { it != exercise.name }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Заменить: ${ExerciseLibrary.info(exercise.name)?.nameRu ?: exercise.name}"
            )
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (originalName != null && originalName != exercise.name) {
                    Text(
                        "Исходное упражнение: $originalName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = { onSwap(originalName) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("↩ Вернуть исходное") }
                }

                if (alts.isEmpty()) {
                    Text("Нет альтернатив в библиотеке для этого упражнения.")
                } else {
                    Text("Выбери замену на сегодня:", style = MaterialTheme.typography.bodySmall)
                    alts.forEach { alt ->
                        OutlinedButton(
                            onClick = { onSwap(alt) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(ExerciseLibrary.info(alt)?.nameRu ?: alt)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun LogDialog(
    dayName: String,
    exercises: List<ExerciseEntity>,
    useRir: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (List<SetLogEntity>, Boolean, String) -> Unit
) {
    class ApproachState(
        val weight: MutableState<String>,
        val reps: MutableState<String>,
        val repsLeft: MutableState<String>,
        val repsRight: MutableState<String>,
        val done: MutableState<Boolean>
    )
    class ExerciseState(
        val ex: ExerciseEntity,
        val isTime: Boolean,
        val approaches: List<ApproachState>,
        val rpe: MutableState<Float>,
        val done: MutableState<Boolean>
    )

        val states = remember(dayName) {
        exercises.map { ex ->
            val isTime = ExerciseLibrary.isTimeBased(ex.name)
            val initW = ex.currentWeightKg.toString()

            // Схема повторов по подходам
            val schemeList: List<Int>? = ex.repsPerSet
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.takeIf { it.isNotEmpty() && it.size == ex.sets }

            val approaches = List(ex.sets) { idx ->
                val initR = if (isTime) "60"
                else schemeList?.getOrNull(idx)?.toString()
                    ?: ((ex.repsLow + ex.repsHigh) / 2).toString()
                ApproachState(
                    weight = mutableStateOf(initW),
                    reps = mutableStateOf(initR),
                    repsLeft = mutableStateOf(initR),
                    repsRight = mutableStateOf(initR),
                    done = mutableStateOf(true)
                )
            }

            ExerciseState(
                ex = ex,
                isTime = isTime,
                approaches = approaches,
                rpe = mutableStateOf(if (useRir) 2f else 7f),
                done = mutableStateOf(true)
            )
        }
    }
    var completedAll by remember { mutableStateOf(true) }
    var noteText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Тренировка: $dayName") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                states.forEach { state ->
                    Card {
                        Column(
                            Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                                                        if (state.ex.supersetGroup != null) {
                                Text(
                                    "🔗 В суперсете",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = state.done.value,
                                    onCheckedChange = { state.done.value = it }
                                )
                                Text(
                                    ExerciseLibrary.info(state.ex.name)?.nameRu ?: state.ex.name,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                                                        Text(
                                buildString {
                                    append("Цель: ")
                                    if (state.ex.repsPerSet != null && state.ex.repsPerSet.isNotBlank()) {
                                        append(state.ex.sets)
                                        append(" × ")
                                        append(state.ex.repsPerSet)
                                        append(" повт.")
                                    } else if (state.isTime) {
                                        append("${state.ex.sets} × ${state.ex.repsLow}-${state.ex.repsHigh} сек")
                                    } else {
                                        append("${state.ex.sets} × ${state.ex.repsLow}-${state.ex.repsHigh} повт.")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            state.approaches.forEachIndexed { i, a ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Checkbox(
                                        checked = a.done.value,
                                        onCheckedChange = { a.done.value = it }
                                    )
                                    Text(
                                        "${i + 1}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.width(20.dp)
                                    )
                                    if (!state.isTime) {
                                        SmallField("кг", a.weight.value, Modifier.weight(1f)) {
                                            a.weight.value = it.filter { c -> c.isDigit() || c == '.' }
                                        }
                                        Text("×", style = MaterialTheme.typography.bodySmall)
                                    }
                                    val unilateral = state.ex.isUnilateral && !state.isTime
                                    if (unilateral) {
                                        SmallField("Л", a.repsLeft.value, Modifier.weight(1f)) {
                                            a.repsLeft.value = it.filter { c -> c.isDigit() }
                                        }
                                        SmallField("П", a.repsRight.value, Modifier.weight(1f)) {
                                            a.repsRight.value = it.filter { c -> c.isDigit() }
                                        }
                                    } else {
                                        SmallField(
                                            if (state.isTime) "сек" else "повт",
                                            a.reps.value,
                                            Modifier.weight(1f)
                                        ) {
                                            a.reps.value = it.filter { c -> c.isDigit() }
                                        }
                                    }
                                }
                            }
                            if (useRir) {
                                val rir = (10 - state.rpe.value).coerceIn(0f, 5f)
                                Text(
                                    "RIR: ${rir.toInt()} (${rirHint(rir.toInt())})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = rir,
                                    onValueChange = { state.rpe.value = 10f - it.coerceIn(0f, 5f) },
                                    valueRange = 0f..5f,
                                    steps = 4
                                )
                            } else {
                                Text(
                                    "RPE: ${state.rpe.value.toInt()}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Slider(
                                    value = state.rpe.value,
                                    onValueChange = { state.rpe.value = it },
                                    valueRange = 1f..10f,
                                    steps = 8
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(completedAll, { completedAll = it })
                    Text("Выполнено полностью")
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Заметка (необязательно)") },
                    placeholder = { Text("как прошло? что болело? что легко?") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val setLogs = mutableListOf<SetLogEntity>()
                states.forEach { state ->
                    if (!state.done.value) return@forEach
                    val rpe = state.rpe.value.toInt()
                    val unilateral = state.ex.isUnilateral && !state.isTime
                    state.approaches.forEach { a ->
                        if (a.done.value) {
                            val w = a.weight.value.toDoubleOrNull() ?: 0.0
                            val rL = a.repsLeft.value.toIntOrNull() ?: 0
                            val rR = a.repsRight.value.toIntOrNull() ?: 0
                            val r = a.reps.value.toIntOrNull() ?: 0
                            val finalReps = if (unilateral) ((rL + rR) / 2) else r
                            setLogs += SetLogEntity(
                                entryId = 0,
                                exerciseName = state.ex.name,
                                sets = 1,
                                reps = finalReps,
                                weightKg = w,
                                rpe = rpe,
                                repsLeft = if (unilateral) rL else null,
                                repsRight = if (unilateral) rR else null
                            )
                        }
                    }
                }
                onConfirm(setLogs, completedAll, noteText)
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

private fun rirHint(rir: Int): String = when (rir) {
    0 -> "до отказа"
    1 -> "ещё 1 повтор"
    2 -> "ещё 2 повтора"
    3 -> "ещё 3 повтора"
    4 -> "ещё 4 повтора"
    5 -> "много в запасе"
    else -> ""
}
