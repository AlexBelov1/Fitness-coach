package com.example.coach.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.coach.ui.CoachViewModel
import com.example.coach.ui.components.MuscleMap
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WeeklyReportScreen(vm: CoachViewModel, onBack: () -> Unit) {
    val logs by vm.logs.collectAsStateWithLifecycle()
    val setLogs by vm.setLogs.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val allFoodEntries by vm.allFoodEntries.collectAsStateWithLifecycle()
    val allWaterLogs by vm.allWaterLogs.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    val weekLoad by vm.weekMuscleLoad.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()

    val p = profile ?: return
    val dateFmt = remember { SimpleDateFormat("dd.MM", Locale("ru")) }

    val weekStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val weekEnd = weekStart + 7 * 24 * 3600 * 1000L

    val logsThisWeek = remember(logs, weekStart) {
        logs.filter { it.date in weekStart until weekEnd && it.completed }
    }
    val logIdsThisWeek = remember(logsThisWeek) { logsThisWeek.map { it.id }.toSet() }
    val setsThisWeek = remember(setLogs, logIdsThisWeek) {
        setLogs.filter { it.entryId in logIdsThisWeek }
    }
    val setsBeforeWeek = remember(setLogs, logIdsThisWeek) {
        setLogs.filter { it.entryId !in logIdsThisWeek }
    }

    val newPRs = remember(setsThisWeek, setsBeforeWeek) {
        val result = mutableListOf<Pair<String, Double>>()
        setsThisWeek.groupBy { it.exerciseName }.forEach { (name, sets) ->
            val bestThisWeek = sets.maxOfOrNull { it.weightKg } ?: 0.0
            val bestBefore = setsBeforeWeek.filter { it.exerciseName == name }
                .maxOfOrNull { it.weightKg } ?: 0.0
            if (bestThisWeek > bestBefore && bestThisWeek > 0) {
                result += name to bestThisWeek
            }
        }
        result.sortedByDescending { it.second }
    }

    val achievementsThisWeek = remember(achievements, weekStart) {
        achievements.filter { it.unlockedAt >= weekStart }
    }

    val weightsThisWeek = remember(weights, weekStart) {
        weights.filter { it.date >= weekStart }.sortedBy { it.date }
    }
    val weightChange = if (weightsThisWeek.size >= 2) {
        weightsThisWeek.last().weightKg - weightsThisWeek.first().weightKg
    } else null

    val totalVolume = logsThisWeek.sumOf { it.volume }
    val avgRpe = logsThisWeek.map { it.rpe }.takeIf { it.isNotEmpty() }?.average()

    val foodEntriesThisWeek = remember(allFoodEntries, weekStart) {
        allFoodEntries.filter { it.date in weekStart until weekEnd }
    }
    val waterThisWeek = remember(allWaterLogs, weekStart) {
        allWaterLogs.filter { it.date in weekStart until weekEnd }
    }
    val checkInsThisWeek = remember(checkIns, weekStart) {
        checkIns.filter { it.date >= weekStart }
    }
    val avgReadiness = checkInsThisWeek.takeIf { it.isNotEmpty() }?.map { it.readiness }?.average()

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
                "Недельный отчёт",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "${dateFmt.format(Date(weekStart))} – ${dateFmt.format(Date(weekEnd - 1))}",
            style = MaterialTheme.typography.bodySmall
        )

        // Workouts
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Тренировки", fontWeight = FontWeight.Medium)
                Text("Выполнено: ${logsThisWeek.size} / ${p.daysPerWeek}")
                if (totalVolume > 0) Text("Объём: ${totalVolume.toInt()} у.е.")
                avgRpe?.let { Text("Средний RPE: ${"%.1f".format(it)}") }
            }
        }

        // Weight
        if (weightChange != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Вес", fontWeight = FontWeight.Medium)
                    Text(
                        "Изменение: ${"%+.1f".format(weightChange)} кг",
                        color = if (weightChange >= 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
                    )
                    Text("Текущий: ${"%.1f".format(p.weightKg)} кг")
                }
            }
        }

        // Streak
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("🔥 Стрик", fontWeight = FontWeight.Medium)
                Text("${p.streak} (рекорд ${p.bestStreak})")
            }
        }

        // Readiness
        if (avgReadiness != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Готовность", fontWeight = FontWeight.Medium)
                    Text("Средняя за неделю: ${avgReadiness.toInt()} / 100")
                    Text("Чек-инов: ${checkInsThisWeek.size}")
                }
            }
        }

        // New PRs
        if (newPRs.isNotEmpty()) {
            Text("🏆 Новые рекорды", style = MaterialTheme.typography.titleMedium)
            newPRs.forEach { (name, value) ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text("${"%.1f".format(value)} кг", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Achievements
        if (achievementsThisWeek.isNotEmpty()) {
            Text("🎖 Достижения", style = MaterialTheme.typography.titleMedium)
            achievementsThisWeek.forEach { ach ->
                Card(Modifier.fillMaxWidth()) {
                    Text(ach.code, Modifier.padding(10.dp))
                }
            }
        }

        // Food
        if (foodEntriesThisWeek.isNotEmpty()) {
            val entriesByDay = foodEntriesThisWeek.groupBy {
                val c = Calendar.getInstance().apply { timeInMillis = it.date }
                c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
                c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
                c.timeInMillis
            }
            val avgCal = entriesByDay.values.map { it.sumOf { e -> e.calories } }.average()
            val avgProt = entriesByDay.values.map { it.sumOf { e -> e.proteins } }.average()

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("🍽 Питание", fontWeight = FontWeight.Medium)
                    Text("Дней с записями: ${entriesByDay.size}")
                    Text("Средние калории: ${avgCal.toInt()} ккал/день")
                    Text("Средние белки: ${avgProt.toInt()} г/день")
                }
            }
        }

        // Water
        if (waterThisWeek.isNotEmpty()) {
            val avgWater = waterThisWeek.map { it.totalMl }.average()
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("💧 Вода", fontWeight = FontWeight.Medium)
                    Text("Среднее: ${avgWater.toInt()} мл/день")
                }
            }
        }

        // Muscle map
        if (weekLoad.isNotEmpty()) {
            Text("Карта нагрузки", style = MaterialTheme.typography.titleMedium)
            MuscleMap(loadByGroup = weekLoad)
        }

        Spacer(Modifier.height(24.dp))
    }
}
