package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.LogEntity
import com.example.coach.ui.CoachViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HeatmapScreen(vm: CoachViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }

    val logs by vm.logs.collectAsStateWithLifecycle()
    val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy", Locale("ru")) }
    val shortFmt = remember { SimpleDateFormat("dd.MM", Locale("ru")) }

    // Группируем completed-логи по дням
    val volumeByDay = remember(logs) {
        logs.filter { it.completed }
            .groupBy { dayStartOf(it.date) }
            .mapValues { (_, list) -> list.sumOf { it.volume } }
    }

    var selectedDay by remember { mutableStateOf<Pair<Long, Double>?>(null) }

    // Максимальный объём для нормализации
    val maxVolume = remember(volumeByDay) {
        volumeByDay.values.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
    }

    // Строим 53 недели (начиная с самой ранней)
    val today = remember { dayStartOf(System.currentTimeMillis()) }
    val oneDayMs = 24 * 3600 * 1000L

    // Начало: 365 дней назад, выровненное на понедельник
    val startCal = remember(today) {
        Calendar.getInstance().apply {
            timeInMillis = today - 364 * oneDayMs
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val startMs = startCal.timeInMillis

    // Сетка: список недель, каждая — 7 дней (Пн..Вс)
    val weeks: List<List<Long>> = remember(startMs, today) {
        val result = mutableListOf<List<Long>>()
        var current = startMs
        while (current <= today) {
            val week = mutableListOf<Long>()
            for (i in 0..6) {
                week += current
                current += oneDayMs
            }
            result += week
        }
        result
    }

    // Статистика
    val activeDays = volumeByDay.size
    val totalVolume = volumeByDay.values.sum()
    val mostActiveDay = volumeByDay.maxByOrNull { it.value }
    val currentStreak = computeStreak(volumeByDay, today)
    val bestStreak = computeBestStreak(volumeByDay)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Активность за год",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // --- Статистика ---
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard("Дней с трен.", "$activeDays / 365", Modifier.weight(1f))
                    StatCard("Объём", "${totalVolume.toInt()} у.е.", Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatCard("🔥 Текущий стрик", "$currentStreak дн.", Modifier.weight(1f))
                    StatCard("🏆 Лучший стрик", "$bestStreak дн.", Modifier.weight(1f))
                }
                if (mostActiveDay != null) {
                    Text(
                        "📅 Самый активный день: ${dateFmt.format(java.util.Date(mostActiveDay.key))} " +
                            "(${mostActiveDay.value.toInt()} у.е.)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Тепловая карта ---
        Text(
            "Активность по дням",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            "Каждый столбец — неделя, каждая клетка — день. Чем темнее — тем больше объём.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(12.dp).horizontalScroll(rememberScrollState())
            ) {
                // Дни недели (Пн..Вс) слева — метки
                Row(
                    Modifier.height(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "",
                        modifier = Modifier.width(24.dp),
                        style = MaterialTheme.typography.labelSmall
                    )
                    // 53 недели
                    weeks.forEachIndexed { weekIndex, _ ->
                        if (weekIndex % 4 == 0) {
                            // Подпись месяца — примерно каждый 4-й столбец
                            val month = Calendar.getInstance().apply {
                                timeInMillis = weeks[weekIndex][0]
                            }.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale("ru"))
                            Text(
                                text = month?.take(3) ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.width(13.dp)
                            )
                        } else {
                            Spacer(Modifier.width(13.dp))
                        }
                    }
                }

                // Строки по дням недели (Пн..Вс)
                val dayNames = listOf("Пн", "", "Ср", "", "Пт", "", "Вс")
                for (dayIndex in 0..6) {
                    Row(
                        Modifier.padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dayNames[dayIndex],
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.width(24.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        weeks.forEach { week ->
                            val dateMs = week[dayIndex]
                            val isFuture = dateMs > today
                            val volume = volumeByDay[dateMs] ?: 0.0
                            val color = if (isFuture) Color.Transparent
                            else if (volume == 0.0) MaterialTheme.colorScheme.surfaceVariant
                            else heatColor((volume / maxVolume).toFloat())

                            Box(
                                Modifier
                                    .padding(1.dp)
                                    .size(11.dp)
                                    .background(color, RoundedCornerShape(2.dp))
                                    .clickable(enabled = !isFuture && volume > 0) {
                                        selectedDay = dateMs to volume
                                    }
                            )
                        }
                    }
                }
            }
        }

        // --- Легенда ---
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("меньше", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.width(4.dp))
            for (i in 0..4) {
                Box(
                    Modifier
                        .size(11.dp)
                        .padding(1.dp)
                        .background(
                            if (i == 0) MaterialTheme.colorScheme.surfaceVariant
                            else heatColor(i / 4f),
                            RoundedCornerShape(2.dp)
                        )
                )
            }
            Spacer(Modifier.width(4.dp))
            Text("больше", style = MaterialTheme.typography.labelSmall)
        }

        Spacer(Modifier.height(24.dp))
    }

    // --- Диалог при клике на день ---
    selectedDay?.let { (dateMs, volume) ->
        val dayLogs = logs.filter {
            it.completed && dayStartOf(it.date) == dateMs
        }
        AlertDialog(
            onDismissRequest = { selectedDay = null },
            title = { Text(dateFmt.format(java.util.Date(dateMs))) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Объём: ${volume.toInt()} у.е.", fontWeight = FontWeight.Medium)
                    dayLogs.forEach { log ->
                        Text(
                            "• ${log.dayName} (RPE ${log.rpe})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDay = null }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Цвет ячейки по нормализованному объёму (0..1). */
@Composable
private fun heatColor(fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return when {
        f < 0.25f -> lerpColor(Color(0xFFC8E6C9), Color(0xFF81C784), f / 0.25f)
        f < 0.5f -> lerpColor(Color(0xFF81C784), Color(0xFF4CAF50), (f - 0.25f) / 0.25f)
        f < 0.75f -> lerpColor(Color(0xFF4CAF50), Color(0xFF2E7D32), (f - 0.5f) / 0.25f)
        else -> lerpColor(Color(0xFF2E7D32), Color(0xFF1B5E20), (f - 0.75f) / 0.25f)
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = 1f
    )
}

private fun dayStartOf(timestamp: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

/** Текущий стрик: считается до сегодня (или вчера). */
private fun computeStreak(volumeByDay: Map<Long, Double>, today: Long): Int {
    val oneDay = 24 * 3600 * 1000L
    var streak = 0
    var current = today
    // Если сегодня нет тренировки — начинаем со вчера
    if (current !in volumeByDay) current -= oneDay
    while (current in volumeByDay) {
        streak++
        current -= oneDay
    }
    return streak
}

/** Лучший стрик за год. */
private fun computeBestStreak(volumeByDay: Map<Long, Double>): Int {
    if (volumeByDay.isEmpty()) return 0
    val oneDay = 24 * 3600 * 1000L
    val sortedDays = volumeByDay.keys.sorted()
    var best = 0
    var current = 0
    var prev: Long? = null
    for (day in sortedDays) {
        if (prev == null || day - prev == oneDay) {
            current++
        } else {
            current = 1
        }
        if (current > best) best = current
        prev = day
    }
    return best
}
