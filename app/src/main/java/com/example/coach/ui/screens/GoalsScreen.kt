package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.GoalEntity
import com.example.coach.domain.GoalEngine
import com.example.coach.domain.GoalProgress
import com.example.coach.ui.CoachViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun GoalsScreen(vm: CoachViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }

    val goals by vm.goals.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var expandedGoalId by remember { mutableStateOf<Long?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text("Цели и план", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Добавить цель")
            }
        }

        if (goals.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Целей пока нет", fontWeight = FontWeight.Medium)
                    Text(
                        "Поставь цель — силовую (присед 100 кг), по весу, по замеру или привычке. " +
                            "Приложение посчитает прогресс и составит план достижения.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("➕ Добавить первую цель") }
                }
            }
        }

        goals.forEach { goal ->
            val progress = remember(goal.id, vm.setLogs, vm.weights, vm.measurements, vm.logs) {
                vm.calculateGoalProgress(goal)
            }
            if (progress != null) {
                GoalCard(
                    progress = progress,
                    isExpanded = expandedGoalId == goal.id,
                    onToggleExpand = {
                        expandedGoalId = if (expandedGoalId == goal.id) null else goal.id
                    },
                    onArchive = {
                        vm.archiveGoal(goal.id)
                    },
                    onDelete = {
                        vm.deleteGoal(goal.id)
                    }
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showAddDialog) {
        AddGoalDialog(
            vm = vm,
            onDismiss = { showAddDialog = false },
            onSave = { type, title, exercise, measure, target, date ->
                vm.addGoal(type, title, exercise, measure, target, date)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun GoalCard(
    progress: GoalProgress,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val goal = progress.goal
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("ru")) }

    Card(
        Modifier.fillMaxWidth(),
        colors = if (progress.isAchieved) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else CardDefaults.cardColors()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (goal.type) {
                        "STRENGTH" -> "🏋️"
                        "WEIGHT" -> "⚖️"
                        "MEASURE" -> "📏"
                        "HABIT" -> "🎯"
                        else -> "🎯"
                    },
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(goal.title, fontWeight = FontWeight.Bold)
                    Text(
                        goalSubtitle(goal),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }

            // Прогресс
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${"%.1f".format(progress.currentValue)} → ${"%.1f".format(progress.targetValue)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "${(progress.percent * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (progress.isAchieved) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
            }

            LinearProgressIndicator(
                progress = { progress.percent },
                modifier = Modifier.fillMaxWidth()
            )

            // Прогноз
            if (!progress.isAchieved) {
                progress.forecastDate?.let { date ->
                    Text(
                        "📅 Прогноз: ${dateFmt.format(Date(date))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                progress.weeksRemaining?.let { w ->
                    Text(
                        "⏳ До дедлайна: $w нед." +
                            if (progress.requiredPerWeek != null) {
                                " (нужно ${"%+.2f".format(progress.requiredPerWeek)}/нед)"
                            } else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (progress.isRealistic) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.error
                    )
                }
            } else {
                Text(
                    "🎉 Цель достигнута!",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = onToggleExpand, modifier = Modifier.weight(1f)) {
                    Text(if (isExpanded) "Свернуть план" else "Показать план")
                }
                if (progress.isAchieved) {
                    OutlinedButton(onClick = onArchive, modifier = Modifier.weight(1f)) {
                        Text("В архив")
                    }
                }
            }

            if (isExpanded) {
                Card {
                    Column(
                        Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "План достижения",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        progress.plan.forEach { step ->
                            Text("• $step", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

private fun goalSubtitle(goal: GoalEntity): String {
    return when (goal.type) {
        "STRENGTH" -> {
            val info = ExerciseLibrary.info(goal.exerciseName ?: "")
            "1RM: ${info?.nameRu ?: goal.exerciseName ?: "—"}"
        }
        "WEIGHT" -> "Вес тела"
        "MEASURE" -> when (goal.measureField) {
            "waist" -> "Талия"
            "chest" -> "Грудь"
            "hip" -> "Бёдра (обхват)"
            "arm" -> "Бицепс"
            "thigh" -> "Бедро"
            else -> "Замер"
        }
        "HABIT" -> "Привычка"
        else -> ""
    }
}

@Composable
private fun AddGoalDialog(
    vm: CoachViewModel,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String?, Double, Long?) -> Unit
) {
    var type by remember { mutableStateOf("STRENGTH") }
    var targetValue by remember { mutableStateOf("") }
    var selectedExercise by remember { mutableStateOf(GoalEngine.availableStrengthExercises().firstOrNull() ?: "") }
    var selectedMeasure by remember { mutableStateOf("waist") }
    var title by remember { mutableStateOf("") }
    var targetDateMonths by remember { mutableStateOf("3") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новая цель") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Тип цели", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(type == "STRENGTH", { type = "STRENGTH" },
                        { Text("💪 Сила", style = MaterialTheme.typography.labelSmall) })
                    FilterChip(type == "WEIGHT", { type = "WEIGHT" },
                        { Text("⚖️ Вес", style = MaterialTheme.typography.labelSmall) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(type == "MEASURE", { type = "MEASURE" },
                        { Text("📏 Замер", style = MaterialTheme.typography.labelSmall) })
                    FilterChip(type == "HABIT", { type = "HABIT" },
                        { Text("🎯 Привычка", style = MaterialTheme.typography.labelSmall) })
                }

                // --- STRENGTH ---
                if (type == "STRENGTH") {
                    Text("Упражнение", fontWeight = FontWeight.Medium)
                    val exercises = remember { GoalEngine.availableStrengthExercises() }
                    if (exercises.isNotEmpty()) {
                        // Простой список — первые 10, с поиском
                        var search by remember { mutableStateOf("") }
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            label = { Text("Поиск упражнения") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val filtered = exercises.filter {
                            search.isBlank() || it.contains(search, ignoreCase = true) ||
                                (ExerciseLibrary.info(it)?.nameRu?.contains(search, ignoreCase = true) == true)
                        }.take(10)
                        filtered.forEach { ex ->
                            val display = ExerciseLibrary.info(ex)?.nameRu ?: ex
                            FilterChip(
                                selected = selectedExercise == ex,
                                onClick = { selectedExercise = ex },
                                label = { Text(display, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Целевой 1RM, кг") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // --- WEIGHT ---
                if (type == "WEIGHT") {
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Целевой вес, кг") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // --- MEASURE ---
                if (type == "MEASURE") {
                    Text("Параметр", fontWeight = FontWeight.Medium)
                    val fields = GoalEngine.availableMeasureFields()
                    fields.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedMeasure == code,
                            onClick = { selectedMeasure = code },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Целевое значение, см") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // --- HABIT ---
                if (type == "HABIT") {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Привычка (например, «4 тренировки в неделю»)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Целевое значение (число)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // --- Срок ---
                Text("Срок (в месяцах)", fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = targetDateMonths,
                    onValueChange = { targetDateMonths = it.filter { c -> c.isDigit() } },
                    label = { Text("Через сколько месяцев") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val target = targetValue.toDoubleOrNull() ?: return@TextButton
                val months = targetDateMonths.toIntOrNull() ?: 3
                val cal = Calendar.getInstance().apply {
                    add(Calendar.MONTH, months)
                }
                val targetDate = cal.timeInMillis

                val (autoTitle, exercise, measure) = when (type) {
                    "STRENGTH" -> {
                        val info = ExerciseLibrary.info(selectedExercise)
                        Triple(
                            "1RM ${info?.nameRu ?: selectedExercise}: $target кг",
                            selectedExercise,
                            null
                        )
                    }
                    "WEIGHT" -> Triple("Вес тела: $target кг", null, null)
                    "MEASURE" -> {
                        val label = GoalEngine.availableMeasureFields()
                            .firstOrNull { it.first == selectedMeasure }?.second ?: selectedMeasure
                        Triple("$label: $target см", null, selectedMeasure)
                    }
                    "HABIT" -> Triple(
                        title.ifBlank { "Привычка: $target" },
                        null, null
                    )
                    else -> Triple("Цель", null, null)
                }

                onSave(type, autoTitle, exercise, measure, target, targetDate)
            }) { Text("Создать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
