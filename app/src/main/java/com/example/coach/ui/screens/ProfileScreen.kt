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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.content.Intent
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import com.example.coach.util.ReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.coach.data.ExerciseLibrary
import com.example.coach.domain.CoachAdvisor
import com.example.coach.domain.OneRepMax
import com.example.coach.ui.CoachViewModel
import com.example.coach.ui.components.MuscleMap
import com.example.coach.ui.screens.PhotoCompareScreen
import com.example.coach.util.ShareUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileScreen(vm: CoachViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val weights by vm.weights.collectAsStateWithLifecycle()
    val measurements by vm.measurements.collectAsStateWithLifecycle()
    val setLogs by vm.setLogs.collectAsStateWithLifecycle()
    val weekLoad by vm.weekMuscleLoad.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    val allFoodEntries by vm.allFoodEntries.collectAsStateWithLifecycle()
    val allWaterLogs by vm.allWaterLogs.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()

    val p = profile ?: return
    val dateFmt = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var showEditQuestionnaire by remember { mutableStateOf(false) }
    var showPhotoCompare by remember { mutableStateOf(false) }
    var showWeeklyReport by remember { mutableStateOf(false) }
    var selectedLift by remember { mutableStateOf("Приседания со штангой") }

    if (showEditQuestionnaire) {
        OnboardingScreen(
            vm = vm, existing = p, editMode = true,
            onDone = { showEditQuestionnaire = false }
        )
        return
    }
    if (showWeeklyReport) {
        WeeklyReportScreen(vm = vm, onBack = { showWeeklyReport = false })
        return
    }
    if (showPhotoCompare) {
        PhotoCompareScreen(vm = vm, onBack = { showPhotoCompare = false })
        return
    }
    val prs = remember(setLogs) {
        val result = mutableMapOf<String, Double>()
        setLogs.groupBy { it.exerciseName }.forEach { (name, sets) ->
            val isTime = ExerciseLibrary.isTimeBased(name)
            val best = if (isTime) sets.maxOfOrNull { it.reps.toDouble() } ?: 0.0
            else sets.maxOfOrNull { it.weightKg } ?: 0.0
            if (best > 0.0) result[name] = best
        }
        result
    }

    val firstWeight = weights.firstOrNull()?.weightKg

    // --- Рекомендации коуча ---
    val advice = remember(logs, checkIns, allFoodEntries, allWaterLogs, weights, profile) {
        vm.getCoachAdvice()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Профиль", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Button({ showWeeklyReport = true }, Modifier.fillMaxWidth()) { Text("📊 Недельный отчёт") }
            OutlinedButton(
            onClick = {
                val text = ShareUtils.buildProgressShareText(
                    profile = p,
                    weights = weights,
                    setLogs = setLogs,
                    logs = logs
                )
                ShareUtils.shareText(context, text)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("📤 Поделиться прогрессом") }
        Button({ showPhotoCompare = true }, Modifier.fillMaxWidth()) { Text("📸 Сравнить фото") }
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        Button(
            onClick = {
                scope.launch {
                    try {
                        val generator = ReportGenerator(context)
                        val file = withContext(Dispatchers.IO) {
                            generator.generate(
                                profile = p,
                                logs = logs,
                                setLogs = setLogs,
                                weights = weights,
                                measurements = measurements,
                                foodEntries = allFoodEntries,
                                checkIns = checkIns,
                                goals = goals
                            )
                        }

                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )

                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Отчёт о прогрессе")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }

                        context.startActivity(
                            Intent.createChooser(intent, "Поделиться отчётом")
                        )
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            "Ошибка: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("📄 Скачать PDF-отчёт") }

        Button({ showEditQuestionnaire = true }, Modifier.fillMaxWidth()) { Text("📝 Редактировать анкету") }
        // --- Рекомендации коуча ---
        if (advice.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("💡 Рекомендации коуча", fontWeight = FontWeight.Medium)
                    advice.forEach { a ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(a.icon, modifier = Modifier.padding(end = 8.dp))
                            Text(
                                a.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = when (a.priority) {
                                    CoachAdvisor.Priority.HIGH -> MaterialTheme.colorScheme.error
                                    CoachAdvisor.Priority.MEDIUM -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        // --- Основные данные ---
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Основные данные", fontWeight = FontWeight.Medium)
                Text("Пол: ${if (p.gender == "MALE") "Мужской" else "Женский"}",
                    style = MaterialTheme.typography.bodyMedium)
                Text("Возраст: ${p.age}", style = MaterialTheme.typography.bodyMedium)
                Text("Рост: ${p.heightCm} см", style = MaterialTheme.typography.bodyMedium)
                Text("Текущий вес: ${"%.1f".format(p.weightKg)} кг",
                    style = MaterialTheme.typography.bodyMedium)
                firstWeight?.let {
                    Text("Стартовый вес: ${"%.1f".format(it)} кг",
                        style = MaterialTheme.typography.bodyMedium)
                    val diff = p.weightKg - it
                    if (kotlin.math.abs(diff) > 0.1) {
                        Text(
                            "Изменение: ${"%+.1f".format(diff)} кг",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (diff >= 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // --- График веса ---
        if (weights.isNotEmpty()) {
            Text("Вес", style = MaterialTheme.typography.titleMedium)
            LineChart(
                points = weights.map { ChartPoint(it.weightKg.toFloat(), dateFmt.format(Date(it.date))) },
                modifier = Modifier.fillMaxWidth().height(150.dp),
                yFormatter = { "%.1f".format(it) }
            )
        }

        // --- Прогноз веса ---
        val forecast = remember(weights) { vm.weightForecast() }
        if (forecast != null) {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("📈 Прогноз веса", fontWeight = FontWeight.Medium)
                    Text(
                        "Текущий: ${"%.1f".format(forecast.currentKg)} кг",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    when (forecast.trend) {
                        com.example.coach.ui.Trend.FLAT -> Text(
                            "Вес стабилен (±${"%.1f".format(kotlin.math.abs(forecast.kgPerWeek))} кг/нед)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        com.example.coach.ui.Trend.UP -> Text(
                            "Тренд: +${"%.1f".format(forecast.kgPerWeek)} кг/неделю",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        com.example.coach.ui.Trend.DOWN -> Text(
                            "Тренд: ${"%.1f".format(forecast.kgPerWeek)} кг/неделю",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Text(
                        "Через 4 недели: ${"%.1f".format(forecast.forecast4Weeks)} кг",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "На основе ${forecast.basedOnDays} дн. наблюдений",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // --- Тренд 1RM ---
        if (setLogs.isNotEmpty()) {
            Text("Тренд 1RM (расчётный максимум)", style = MaterialTheme.typography.titleMedium)
            Text(
                "Оценка по формуле Эпли. Показывает рост силы по ключевым упражнениям.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val keyLifts = remember(setLogs) {
                val candidates = listOf(
                    "Приседания со штангой", "Жим лёжа", "Становая тяга",
                    "Румынская тяга", "Жим стоя", "Тяга штанги в наклоне"
                )
                candidates.filter { name -> setLogs.any { it.exerciseName == name } }
            }

            if (keyLifts.isNotEmpty()) {
                if (selectedLift !in keyLifts) selectedLift = keyLifts.first()

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    keyLifts.take(3).forEach { name ->
                        FilterChip(
                            selected = selectedLift == name,
                            onClick = { selectedLift = name },
                            label = {
                                Text(
                                    name.take(12).let { if (name.length > 12) "$it…" else it },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                val rmPoints = remember(setLogs, selectedLift) {
                    setLogs.filter { it.exerciseName == selectedLift }
                        .groupBy { it.entryId }
                        .mapValues { (_, sets) ->
                            sets.maxOfOrNull { OneRepMax.epley(it.weightKg, it.reps) } ?: 0.0
                        }
                        .entries
                        .sortedBy { it.key }
                        .mapIndexed { idx, (_, rm) -> ChartPoint(rm.toFloat(), "Т${idx + 1}") }
                }

                if (rmPoints.isNotEmpty()) {
                    LineChart(
                        points = rmPoints,
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        lineColor = MaterialTheme.colorScheme.tertiary,
                        fillColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                        yFormatter = { "%.1f кг".format(it) }
                    )

                    val firstRm = rmPoints.first().value
                    val lastRm = rmPoints.last().value
                    val delta = lastRm - firstRm
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Текущий 1RM: ${"%.1f".format(lastRm)} кг", fontWeight = FontWeight.Medium)
                            if (rmPoints.size > 1 && kotlin.math.abs(delta) > 0.1) {
                                Text(
                                    "Прогресс: ${"%+.1f".format(delta)} кг (${"%+.1f".format(delta / firstRm * 100)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (delta >= 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error
                                )
                            }
                            Text(
                                "Замеров: ${rmPoints.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text("Пока нет данных по этому упражнению",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }

               // --- Прогресс по мышечным группам ---
        if (weekLoad.isNotEmpty()) {
            Text("Прогресс по мышечным группам", style = MaterialTheme.typography.titleMedium)
            Text(
                "Суммарный объём за последние 7 дней по каждой группе.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val totalLoad = weekLoad.values.sum()
            val maxLoad = weekLoad.values.maxOrNull() ?: 1f

            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    weekLoad.entries
                        .sortedByDescending { it.value }
                        .forEach { (group, load) ->
                            val percent = if (totalLoad > 0) (load / totalLoad * 100).toInt() else 0
                            val barFraction = (load / maxLoad).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        group.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        "${load.toInt()} у.е. · $percent%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { barFraction },
                                    modifier = Modifier.fillMaxWidth().height(6.dp)
                                )
                            }
                        }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Карта мышц", style = MaterialTheme.typography.titleMedium)
            MuscleMap(loadByGroup = weekLoad)
        } else {
            Text("Прогресс по мышечным группам", style = MaterialTheme.typography.titleMedium)
            Text(
                "На этой неделе ещё нет тренировок — здесь появится разбивка по группам мышц.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // --- PR ---
        if (prs.isNotEmpty()) {
            Text("Личные рекорды", style = MaterialTheme.typography.titleMedium)
            prs.entries.sortedByDescending { it.value }.forEach { (name, value) ->
                val isTime = ExerciseLibrary.isTimeBased(name)
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (isTime) "${value.toInt()} сек"
                            else "${"%.1f".format(value)} кг",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // --- Замеры ---
        if (measurements.isNotEmpty()) {
            Text("Последние замеры", style = MaterialTheme.typography.titleMedium)
            measurements.take(3).forEach { m ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text(dateFmt.format(Date(m.date)), style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            m.chestCm?.let { Text("Грудь: $it", style = MaterialTheme.typography.bodySmall) }
                            m.waistCm?.let { Text("Талия: $it", style = MaterialTheme.typography.bodySmall) }
                            m.hipCm?.let { Text("Бёдра: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }

            Text("Графики замеров", style = MaterialTheme.typography.titleMedium)
            MeasurementChart("Грудь, см", measurements.mapNotNull { m -> m.chestCm?.let { m.date to it } })
            MeasurementChart("Талия, см", measurements.mapNotNull { m -> m.waistCm?.let { m.date to it } })
            MeasurementChart("Бёдра (обхват), см", measurements.mapNotNull { m -> m.hipCm?.let { m.date to it } })
            MeasurementChart("Бицепс (среднее), см", measurements.mapNotNull { m ->
                val l = m.leftArmCm; val r = m.rightArmCm
                when {
                    l != null && r != null -> m.date to (l + r) / 2.0
                    l != null -> m.date to l
                    r != null -> m.date to r
                    else -> null
                }
            })
            MeasurementChart("Предплечье (среднее), см", measurements.mapNotNull { m ->
                val l = m.leftForearmCm; val r = m.rightForearmCm
                when {
                    l != null && r != null -> m.date to (l + r) / 2.0
                    l != null -> m.date to l
                    r != null -> m.date to r
                    else -> null
                }
            })
            MeasurementChart("Бедро (среднее), см", measurements.mapNotNull { m ->
                val l = m.leftThighCm; val r = m.rightThighCm
                when {
                    l != null && r != null -> m.date to (l + r) / 2.0
                    l != null -> m.date to l
                    r != null -> m.date to r
                    else -> null
                }
            })
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MeasurementChart(title: String, entries: List<Pair<Long, Double>>) {
    if (entries.isEmpty()) return
    val context = androidx.compose.ui.platform.LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd.MM", Locale.getDefault()) }
    Column {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        LineChart(
            points = entries.sortedBy { it.first }.map { (date, value) ->
                ChartPoint(value.toFloat(), dateFmt.format(Date(date)))
            },
            modifier = Modifier.fillMaxWidth().height(120.dp),
            yFormatter = { "%.1f".format(it) }
        )
    }
}
