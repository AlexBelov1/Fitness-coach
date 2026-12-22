package com.example.coach.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.FoodEntryEntity
import com.example.coach.ui.CoachViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DayInfo(
    val year: Int,
    val month: Int,
    val day: Int,
    val dateMs: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(vm: CoachViewModel) {
    val logs by vm.logs.collectAsStateWithLifecycle()
    val allFoodEntries by vm.allFoodEntries.collectAsStateWithLifecycle()

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDay by remember { mutableStateOf<DayInfo?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showPastWorkoutDialog by remember { mutableStateOf(false) }
    var showAddFoodDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    val cal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthName = remember(monthOffset) {
        SimpleDateFormat("LLLL yyyy", Locale("ru")).format(cal.time)
    }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstWeekday = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

    val logByDay = remember(logs) {
        logs.groupBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.date }
            "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH)}-${c.get(Calendar.DAY_OF_MONTH)}"
        }
    }
    val foodByDay = remember(allFoodEntries) {
        allFoodEntries.groupBy {
            val c = Calendar.getInstance().apply { timeInMillis = it.date }
            "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH)}-${c.get(Calendar.DAY_OF_MONTH)}"
        }
    }

    val todayCal = Calendar.getInstance()
    val todayKey = "${todayCal.get(Calendar.YEAR)}-${todayCal.get(Calendar.MONTH)}-${todayCal.get(Calendar.DAY_OF_MONTH)}"

    val monthLogs = remember(logs, monthOffset) {
        val (y, m) = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        logs.filter { log ->
            val c = Calendar.getInstance().apply { timeInMillis = log.date }
            c.get(Calendar.YEAR) == y && c.get(Calendar.MONTH) == m && log.completed
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { monthOffset-- }) { Text("←") }
            Text(
                monthName,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge
            )
            TextButton(onClick = { if (monthOffset < 0) monthOffset++ }) { Text("→") }
        }

        Row(Modifier.fillMaxWidth()) {
            listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach {
                Text(
                    it, Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            repeat(firstWeekday) {
                item { Box(Modifier.aspectRatio(1f)) }
            }
            items((1..daysInMonth).toList()) { day ->
                val year = cal.get(Calendar.YEAR)
                val month = cal.get(Calendar.MONTH)
                val key = "$year-$month-$day"
                val dayLogs = logByDay[key] ?: emptyList()
                val hasLog = dayLogs.any { it.completed }
                val deload = dayLogs.any { it.isDeload }
                val hasFood = (foodByDay[key] ?: emptyList()).isNotEmpty()
                val isToday = key == todayKey

                Box(
                    Modifier
                        .aspectRatio(1f)
                        .padding(2.dp)
                        .then(
                            if (isToday) Modifier.border(
                                2.dp, MaterialTheme.colorScheme.primary, CircleShape
                            ) else Modifier
                        )
                        .clickable {
                            val c = Calendar.getInstance().apply {
                                set(Calendar.YEAR, year)
                                set(Calendar.MONTH, month)
                                set(Calendar.DAY_OF_MONTH, day)
                                set(Calendar.HOUR_OF_DAY, 12)
                            }
                            selectedDay = DayInfo(year, month, day, c.timeInMillis)
                            showSheet = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .background(
                                when {
                                    deload -> Color(0xFFFFEB3B)
                                    hasLog -> MaterialTheme.colorScheme.primary
                                    hasFood -> Color(0xFF81C784)
                                    else -> Color.Transparent
                                },
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$day",
                            color = if (hasLog) Color.White
                            else if (deload) Color.Black
                            else if (hasFood) Color.White
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendItem(Color(0x3F3F51B5), "Трен.")
            LegendItem(Color(0xFFFFEB3B), "Разгр.")
            LegendItem(Color(0xFF81C784), "Питание")
            LegendItem(Color.Transparent, "Сегодня", outlined = true)
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Итоги месяца", fontWeight = FontWeight.Medium)
                Text("Тренировок: ${monthLogs.size}")
                if (monthLogs.isNotEmpty()) {
                    Text("Средний RPE: ${"%.1f".format(monthLogs.map { it.rpe }.average())}")
                    Text("Суммарный объём: ${monthLogs.sumOf { it.volume }.toInt()} у.е.")
                }
            }
        }
    }

    // ---- Bottom sheet ----
    if (showSheet && selectedDay != null) {
        val day = selectedDay!!
        val dayStart = remember(day) {
            Calendar.getInstance().apply {
                set(Calendar.YEAR, day.year)
                set(Calendar.MONTH, day.month)
                set(Calendar.DAY_OF_MONTH, day.day)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val dayEnd = dayStart + 24 * 3600 * 1000L
        val dayLogs = logByDay["${day.year}-${day.month}-${day.day}"] ?: emptyList()
        val log = dayLogs.firstOrNull { it.completed }
        val dayFood = allFoodEntries.filter { it.date in dayStart..dayEnd }
        val dateStr = SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(day.dateMs)

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    dateStr,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                                if (log != null) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("🏋️ ${log.dayName}", fontWeight = FontWeight.Medium)
                            Text("RPE: ${log.rpe}")
                            Text("Объём: ${log.volume.toInt()} у.е.")
                            if (log.isDeload) {
                                Text(
                                    "Неделя разгрузки",
                                    color = Color(0xFFF57F17),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                "Время: ${
                                    SimpleDateFormat("HH:mm", Locale.getDefault())
                                        .format(java.util.Date(log.date))
                                }",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (log.note.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "📝 ${log.note}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        "Тренировки в этот день нет",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // ---- Питание ----
                if (dayFood.isNotEmpty()) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("🍽 Питание", fontWeight = FontWeight.Medium)
                            dayFood.forEach { entry ->
                                Text(
                                    "${mealName(entry.mealType)}: ${entry.productName} — ${entry.calories.toInt()} ккал",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            val totalCal = dayFood.sumOf { it.calories }
                            val totalProt = dayFood.sumOf { it.proteins }
                            val totalFat = dayFood.sumOf { it.fats }
                            val totalCarb = dayFood.sumOf { it.carbs }
                            Text(
                                "Итого: ${totalCal.toInt()} ккал (Б ${totalProt.toInt()} Ж ${totalFat.toInt()} У ${totalCarb.toInt()})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        showSheet = false
                        showPastWorkoutDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("📝 Записать тренировку") }

                OutlinedButton(
                    onClick = {
                        showSheet = false
                        showWeightDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("⚖️ Записать вес") }

                OutlinedButton(
                    onClick = {
                        showSheet = false
                        showAddFoodDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🍽 Добавить приём пищи") }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // ---- Диалог веса ----
    if (showWeightDialog) {
        var txt by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Записать вес") },
            text = {
                OutlinedTextField(
                    value = txt,
                    onValueChange = { txt = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("кг") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    txt.toDoubleOrNull()?.let { vm.addWeight(it) }
                    showWeightDialog = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) { Text("Отмена") }
            }
        )
    }

    // ---- Диалог тренировки ----
    if (showPastWorkoutDialog && selectedDay != null) {
        val day = selectedDay!!
        val dayDateMs = day.dateMs
        // Берём первый день программы
        val program by vm.program.collectAsStateWithLifecycle()
        val days by vm.currentDays.collectAsStateWithLifecycle()
        val todayWorkoutDay = days.firstOrNull()

        if (todayWorkoutDay != null) {
            var weight by remember { mutableStateOf("") }
            var reps by remember { mutableStateOf("8") }
            var sets by remember { mutableStateOf("3") }
            var rpe by remember { mutableIntStateOf(7) }

            AlertDialog(
                onDismissRequest = { showPastWorkoutDialog = false },
                title = {
                    Text("Записать тренировку на ${SimpleDateFormat("d MMM", Locale("ru")).format(dayDateMs)}")
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("День: ${todayWorkoutDay.name}", fontWeight = FontWeight.Medium)
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Вес, кг") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = sets,
                            onValueChange = { sets = it.filter { c -> c.isDigit() } },
                            label = { Text("Подходы") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = reps,
                            onValueChange = { reps = it.filter { c -> c.isDigit() } },
                            label = { Text("Повторы") },
                            singleLine = true
                        )
                        Text("RPE: $rpe")
                        androidx.compose.material3.Slider(
                            value = rpe.toFloat(),
                            onValueChange = { rpe = it.toInt() },
                            valueRange = 1f..10f,
                            steps = 8
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val w = weight.toDoubleOrNull() ?: 0.0
                        val r = reps.toIntOrNull() ?: 8
                        val s = sets.toIntOrNull() ?: 3
                        val setLogs = listOf(
                            com.example.coach.data.db.SetLogEntity(
                                entryId = 0,
                                exerciseName = todayWorkoutDay.name,
                                sets = s,
                                reps = r,
                                weightKg = w,
                                rpe = rpe
                            )
                        )
                        vm.logWorkoutPast(
                            dateMs = dayDateMs,
                            dayName = todayWorkoutDay.name,
                            completed = true,
                            exercises = emptyList(),
                            setLogs = setLogs
                        )
                        showPastWorkoutDialog = false
                    }) { Text("Сохранить") }
                },
                dismissButton = {
                    TextButton(onClick = { showPastWorkoutDialog = false }) { Text("Отмена") }
                }
            )
        }
    }

    // ---- Диалог добавления еды ----
    if (showAddFoodDialog && selectedDay != null) {
        val day = selectedDay!!
        CalendarFoodDialog(
            onDismiss = { showAddFoodDialog = false },
            onSave = { mealType, name, grams, calPer100, protPer100, fatPer100, carbPer100 ->
                val factor = grams / 100.0
                val entry = FoodEntryEntity(
                    date = day.dateMs,
                    mealType = mealType,
                    productName = name,
                    grams = grams,
                    calories = calPer100 * factor,
                    proteins = protPer100 * factor,
                    fats = fatPer100 * factor,
                    carbs = carbPer100 * factor,
                    barcode = null
                )
                vm.addFoodEntry(entry)
                showAddFoodDialog = false
            }
        )
    }
}

private fun mealName(mealType: String): String = when (mealType) {
    "breakfast" -> "Завтрак"
    "lunch" -> "Обед"
    "dinner" -> "Ужин"
    "snack" -> "Перекус"
    else -> mealType
}

@Composable
private fun LegendItem(color: Color, label: String, outlined: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(12.dp)
                .then(
                    if (outlined)
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    else Modifier.background(color, CircleShape)
                )
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
fun CalendarFoodDialog(
    onDismiss: () -> Unit,
    onSave: (mealType: String, name: String, grams: Double,
             calPer100: Double, protPer100: Double, fatPer100: Double, carbPer100: Double) -> Unit
) {
    var mealType by remember { mutableStateOf("lunch") }
    var name by remember { mutableStateOf("") }
    var cal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var carb by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить приём пищи") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Приём пищи", fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "breakfast" to "Завтр",
                        "lunch" to "Обед",
                        "dinner" to "Ужин",
                        "snack" to "Перекус"
                    ).forEach { (k, label) ->
                        FilterChip(
                            selected = mealType == k,
                            onClick = { mealType = k },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Название") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Ккал / 100 г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = prot, onValueChange = { prot = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Б/100г", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Ж/100г", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = carb, onValueChange = { carb = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("У/100г", style = MaterialTheme.typography.labelSmall) },
                        singleLine = true, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                OutlinedTextField(
                    value = grams, onValueChange = { grams = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Порция, г") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = name.trim()
                val g = grams.toDoubleOrNull() ?: 100.0
                if (n.isNotEmpty() && g > 0) {
                    onSave(
                        mealType, n, g,
                        cal.toDoubleOrNull() ?: 0.0,
                        prot.toDoubleOrNull() ?: 0.0,
                        fat.toDoubleOrNull() ?: 0.0,
                        carb.toDoubleOrNull() ?: 0.0
                    )
                }
            }) { Text("Добавить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
