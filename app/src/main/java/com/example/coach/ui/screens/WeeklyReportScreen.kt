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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.domain.LifeScoreEngine
import com.example.coach.ui.CoachViewModel
import com.example.coach.ui.components.MuscleMap
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import com.example.coach.util.ShareUtils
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
    val context = LocalContext.current
    val weekStart = remember(p.weekStartsMonday) {
        com.example.coach.domain.WeekUtils.startOfWeek(p.weekStartsMonday)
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
 // --- Сравнение с прошлой неделей ---
        val prevWeekStart = weekStart - 7L * 24 * 3600 * 1000
        val prevWeekEnd = weekStart
        val prevLogs = logs.filter { it.date in prevWeekStart until prevWeekEnd && it.completed }
        val prevLogIds = prevLogs.map { it.id }.toSet()
        val prevSets = setLogs.filter { it.entryId in prevLogIds }

        val prevVolume = prevLogs.sumOf { it.volume }
        val prevAvgRpe = prevLogs.map { it.rpe }.takeIf { it.isNotEmpty() }?.average()
        val prevWorkouts = prevLogs.size
        val prevWeights = weights.filter { it.date in prevWeekStart until prevWeekEnd }
            .sortedBy { it.date }
        val prevWeightChange = if (prevWeights.size >= 2) {
            prevWeights.last().weightKg - prevWeights.first().weightKg
        } else null

    // --- Life Score ---
    val lifeScore = remember(p, allFoodEntries, allWaterLogs, logs, checkIns, weights) {
        LifeScoreEngine.compute(
            profile = p,
            foodEntries = allFoodEntries,
            waterLogs = allWaterLogs,
            logs = logs,
            checkIns = checkIns,
            weightLogs = weights
        )
    }
            OutlinedButton(
            onClick = {
                val text = ShareUtils.buildWeeklyReportShareText(
                    profile = p,
                    logsThisWeek = logsThisWeek,
                    prevLogs = prevLogs,
                    totalVolume = totalVolume,
                    avgRpe = avgRpe,
                    weightChange = weightChange,
                    newPRs = newPRs
                )
                ShareUtils.shareText(context, text)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("📤 Поделиться отчётом") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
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

        // --- Life Score ---
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    lifeScore.total >= 75 -> MaterialTheme.colorScheme.primaryContainer
                    lifeScore.total >= 50 -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.errorContainer
                }
            )
        ) {
            Column(
                Modifier.padding(16.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Life Score", style = MaterialTheme.typography.labelLarge)
                Text(
                    "${lifeScore.total} / 100",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(lifeScore.label, style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { lifeScore.total / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    lifeScore.advice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ScoreComponent("Питание", lifeScore.nutritionScore)
                    ScoreComponent("Движение", lifeScore.movementScore)
                    ScoreComponent("Сон", lifeScore.sleepScore)
                    ScoreComponent("Взвеш.", lifeScore.weighInScore)
                }
            }
        }
       
        if (prevLogs.isNotEmpty() || logsThisWeek.isNotEmpty()) {
            Text("📊 Эта неделя vs прошлая", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ComparisonRow(
                        "Тренировок",
                        prevWorkouts.toString(),
                        logsThisWeek.size.toString(),
                        logsThisWeek.size - prevWorkouts
                    )
                    ComparisonRow(
                        "Объём",
                        prevVolume.toInt().toString(),
                        totalVolume.toInt().toString(),
                        (totalVolume - prevVolume).toInt()
                    )
                    if (prevAvgRpe != null && avgRpe != null) {
                        ComparisonRow(
                            "Средний RPE",
                            "%.1f".format(prevAvgRpe),
                            "%.1f".format(avgRpe),
                            delta = ((avgRpe - prevAvgRpe) * 10).toInt(),
                            isDecimal = true
                        )
                    }
                    if (prevWeightChange != null && weightChange != null) {
                        ComparisonRow(
                            "Вес",
                            "%+.1f".format(prevWeightChange),
                            "%+.1f".format(weightChange),
                            delta = 0,
                            skipDelta = true
                        )
                    }
                }
            }
        }
        // --- Workouts ---
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Тренировки", fontWeight = FontWeight.Medium)
                Text("Выполнено: ${logsThisWeek.size} / ${p.daysPerWeek}")
                if (totalVolume > 0) Text("Объём: ${totalVolume.toInt()} у.е.")
                avgRpe?.let { Text("Средний RPE: ${"%.1f".format(it)}") }
            }
        }

        // --- Weight ---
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

        // --- Streak ---
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text("🔥 Стрик", fontWeight = FontWeight.Medium)
                Text("${p.streak} (рекорд ${p.bestStreak})")
            }
        }

        // --- Readiness ---
        if (avgReadiness != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Готовность", fontWeight = FontWeight.Medium)
                    Text("Средняя за неделю: ${avgReadiness.toInt()} / 100")
                    Text("Чек-инов: ${checkInsThisWeek.size}")
                }
            }
        }

        // --- New PRs ---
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
        // --- Заметки к тренировкам ---
        val notesThisWeek = logsThisWeek.filter { it.note.isNotBlank() }
        if (notesThisWeek.isNotEmpty()) {
            Text("📝 Заметки за неделю", style = MaterialTheme.typography.titleMedium)
            notesThisWeek.forEach { log ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(log.dayName, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodySmall)
                        Text(log.note, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        // --- Achievements ---
        if (achievementsThisWeek.isNotEmpty()) {
            Text("🎖 Достижения", style = MaterialTheme.typography.titleMedium)
            achievementsThisWeek.forEach { ach ->
                Card(Modifier.fillMaxWidth()) {
                    Text(ach.code, Modifier.padding(10.dp))
                }
            }
        }

        // --- Food ---
        if (foodEntriesThisWeek.isNotEmpty()) {
            val entriesByDay = foodEntriesThisWeek.groupBy {
                val c = Calendar.getInstance().apply {
                    timeInMillis = it.date
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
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

        // --- Water ---
        if (waterThisWeek.isNotEmpty()) {
            val avgWater = waterThisWeek.map { it.totalMl }.average()
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("💧 Вода", fontWeight = FontWeight.Medium)
                    Text("Среднее: ${avgWater.toInt()} мл/день")
                }
            }
        }

        // --- Muscle map ---
        if (weekLoad.isNotEmpty()) {
            Text("Карта нагрузки", style = MaterialTheme.typography.titleMedium)
            MuscleMap(loadByGroup = weekLoad)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ScoreComponent(label: String, score: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        Text(
            "$score",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}
@Composable
private fun ComparisonRow(
    label: String,
    prevValue: String,
    currentValue: String,
    delta: Int,
    isDecimal: Boolean = false,
    skipDelta: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                prevValue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("→", style = MaterialTheme.typography.bodySmall)
            Text(
                currentValue,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
            if (!skipDelta) {
                val sign = if (delta >= 0) "+" else ""
                val color = when {
                    delta > 0 -> MaterialTheme.colorScheme.primary
                    delta < 0 -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    if (isDecimal) "$sign${"%.1f".format(delta / 10.0)}"
                    else "$sign$delta",
                    style = MaterialTheme.typography.bodySmall,
                    color = color
                )
            }
        }
    }
}
