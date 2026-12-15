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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.LogEntity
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
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDay by remember { mutableStateOf<DayInfo?>(null) }
    var showSheet by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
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
            LegendItem(Color(0x3F3F51B5), "Тренировка")
            LegendItem(Color(0xFFFFEB3B), "Разгрузка")
            LegendItem(Color.Transparent, "Сегодня", outlined = true)
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("Итоги месяца", fontWeight = FontWeight.Medium)
                Text("Тренировок: ${monthLogs.size}")
                if (monthLogs.isNotEmpty()) {
                    Text("Средний RPE: ${"%.1f".format(monthLogs.map { it.rpe }.average())}")
                    Text("Суммарный объём: ${monthLogs.sumOf { it.volume }.toInt()} у.е.")
                } else {
                    Text(
                        "Нет тренировок в этом месяце",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // ---- Bottom sheet: действия по дню ----
    if (showSheet && selectedDay != null) {
        val day = selectedDay!!
        val key = "${day.year}-${day.month}-${day.day}"
        val dayLogs = logByDay[key] ?: emptyList()
        val log = dayLogs.firstOrNull { it.completed }
        val dateStr = SimpleDateFormat("d MMMM yyyy", Locale("ru")).format(day.dateMs)

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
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
                            Text(log.dayName, fontWeight = FontWeight.Medium)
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
                        }
                    }
                } else {
                    Text(
                        "Тренировки в этот день нет",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        showSheet = false
                        showWeightDialog = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("⚖️ Записать вес") }

                Text(
                    "Дневник питания (КБЖУ) и заметки к дню — в следующем обновлении",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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
