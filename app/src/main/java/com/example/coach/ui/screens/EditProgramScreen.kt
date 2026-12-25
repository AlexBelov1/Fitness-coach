package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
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
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.WorkoutDayEntity
import com.example.coach.ui.CoachViewModel

@Composable
fun EditProgramScreen(
    vm: CoachViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val days by vm.currentDays.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Редактирование программы",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (days.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Программа не создана")
            }
            return
        }

        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(days, key = { it.id }) { day ->
                DayEditCard(vm, day)
            }
        }
    }
}

@Composable
private fun DayEditCard(vm: CoachViewModel, day: WorkoutDayEntity) {
    val exercises by vm.exercisesFor(day.id)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var showAddDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showSupersetDialog by remember { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    day.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showRenameDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Переименовать")
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Добавить упражнение")
                }
                IconButton(onClick = { showSupersetDialog = true }) {
                    Icon(Icons.Default.Link, contentDescription = "Суперсеты")
                }
            }

            exercises.forEachIndexed { idx, ex ->
                ExerciseEditRow(
                    ex = ex,
                    isFirst = idx == 0,
                    isLast = idx == exercises.size - 1,
                    onMoveUp = { vm.moveExercise(day.id, ex, -1) },
                    onMoveDown = { vm.moveExercise(day.id, ex, 1) },
                    onDelete = { vm.deleteExercise(ex.id) },
                    onSetsChange = { vm.updateExerciseSets(ex.id, it) },
                    onRestChange = { vm.updateExerciseRest(ex.id, it) },
                    onRepsSchemeChange = { vm.setRepsPerSet(ex.id, it) }
                )
            }

            if (exercises.isEmpty()) {
                Text(
                    "Нет упражнений. Нажми + чтобы добавить.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showAddDialog) {
        AddExerciseDialog(
            existingNames = exercises.map { it.name }.toSet(),
            onDismiss = { showAddDialog = false },
            onPick = { name ->
                vm.addExerciseToDay(day.id, name)
                showAddDialog = false
            }
        )
    }

    if (showRenameDialog) {
        var name by remember { mutableStateOf(day.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Переименовать день") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.renameDay(day.id, name)
                    showRenameDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton({ showRenameDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showSupersetDialog) {
        SupersetDialog(
            exercises = exercises,
            onDismiss = { showSupersetDialog = false },
            onToggle = { ex1, ex2 ->
                vm.toggleSuperset(ex1, ex2)
                showSupersetDialog = false
            }
        )
    }
}

@Composable
private fun ExerciseEditRow(
    ex: ExerciseEntity,
    isFirst: Boolean,
    isLast: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onSetsChange: (Int) -> Unit,
    onRestChange: (Int) -> Unit,
    onRepsSchemeChange: (String?) -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ex.supersetGroup != null) {
                    Text(
                        "🔗 ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Text(
                    ExerciseLibrary.info(ex.name)?.nameRu ?: ex.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${ex.sets} × ${ex.repsLow}-${ex.repsHigh}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMoveUp, enabled = !isFirst) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Вверх")
                }
                IconButton(onClick = onMoveDown, enabled = !isLast) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "Вниз")
                }
                IconButton(onClick = { showSettings = !showSettings }) {
                    Icon(Icons.Default.Edit, contentDescription = "Настроить")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Удалить")
                }
            }

            if (showSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Подходов: ${ex.sets}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = ex.sets.toFloat(),
                        onValueChange = { onSetsChange(it.toInt()) },
                        valueRange = 1f..8f,
                        steps = 6
                    )

                    Text(
                        "Отдых: ${ex.restSec} сек",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = ex.restSec.toFloat(),
                        onValueChange = { onRestChange(it.toInt()) },
                        valueRange = 15f..300f,
                        steps = 18
                    )

                    RepsSchemeEditor(
                        currentScheme = ex.repsPerSet,
                        sets = ex.sets,
                        repsLow = ex.repsLow,
                        repsHigh = ex.repsHigh,
                        onSchemeChange = onRepsSchemeChange
                    )
                }
            }
        }
    }
}

@Composable
private fun AddExerciseDialog(
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val all = ExerciseLibrary.all

    val list = remember(query, existingNames) {
        all.values
            .filter {
                query.isBlank() || it.name.contains(query, ignoreCase = true) ||
                    (it.nameRu?.contains(query, ignoreCase = true) == true)
            }
            .filter { it.name !in existingNames }
            .sortedBy { it.nameRu ?: it.name }
            .take(50)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить упражнение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (list.isEmpty()) {
                    Text(
                        "Ничего не найдено",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(Modifier.height(300.dp)) {
                        items(list) { info ->
                            Card(
                                onClick = { onPick(info.name) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            ) {
                                Column(Modifier.padding(8.dp)) {
                                    Text(
                                        info.nameRu ?: info.name,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        info.primaryMuscles.joinToString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
private fun RepsSchemeEditor(
    currentScheme: String?,
    sets: Int,
    repsLow: Int,
    repsHigh: Int,
    onSchemeChange: (String?) -> Unit
) {
    var schemeText by remember(currentScheme) {
        mutableStateOf(currentScheme ?: "")
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Пирамида (схема повторов)",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
        Text(
            "Через запятую, по одному числу на подход. Например: 12,10,8,6. " +
                "Оставь пустым — используется диапазон $repsLow–$repsHigh.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = schemeText,
            onValueChange = { input ->
                schemeText = input.filter { it.isDigit() || it == ',' || it == ' ' }
            },
            label = { Text("Например: 12,10,8,6") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(
                onClick = {
                    val base = repsHigh.coerceAtLeast(sets)
                    val scheme = (0 until sets).map { i ->
                        (base - i * 2).coerceAtLeast(1)
                    }.joinToString(",")
                    schemeText = scheme
                    onSchemeChange(scheme)
                }
            ) { Text("↘ Пирамида", style = MaterialTheme.typography.labelSmall) }
            TextButton(
                onClick = {
                    val base = repsLow.coerceAtLeast(1)
                    val scheme = (0 until sets).map { i ->
                        (base + i * 2)
                    }.joinToString(",")
                    schemeText = scheme
                    onSchemeChange(scheme)
                }
            ) { Text("↗ Обратная", style = MaterialTheme.typography.labelSmall) }
            TextButton(
                onClick = {
                    schemeText = ""
                    onSchemeChange(null)
                }
            ) { Text("Сбросить", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun SupersetDialog(
    exercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onToggle: (ExerciseEntity, ExerciseEntity) -> Unit
) {
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Суперсет") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Выбери два упражнения, чтобы объединить их в суперсет " +
                        "(или разъединить, если уже в одном).",
                    style = MaterialTheme.typography.bodySmall
                )
                if (exercises.size < 2) {
                    Text(
                        "Нужно минимум 2 упражнения в дне.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(Modifier.height(300.dp)) {
                        items(exercises) { ex ->
                            val isSelected = ex.id in selected
                            val isInSuperset = ex.supersetGroup != null
                            Card(
                                onClick = {
                                    selected = if (isSelected) selected - ex.id
                                    else if (selected.size < 2) selected + ex.id
                                    else selected
                                },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            ) {
                                Row(
                                    Modifier.padding(8.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selected = if (checked) selected + ex.id
                                            else selected - ex.id
                                        }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            ExerciseLibrary.info(ex.name)?.nameRu ?: ex.name,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (isInSuperset) {
                                            Text(
                                                "🔗 уже в суперсете",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedExs = exercises.filter { it.id in selected }
                    if (selectedExs.size == 2) {
                        onToggle(selectedExs[0], selectedExs[1])
                    }
                },
                enabled = selected.size == 2
            ) { Text("Объединить / Разъединить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
