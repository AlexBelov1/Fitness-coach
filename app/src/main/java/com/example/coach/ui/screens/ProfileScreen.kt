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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.example.coach.data.ExerciseLibrary
import com.example.coach.ui.CoachViewModel
import com.example.coach.ui.components.MuscleMap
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

    val p = profile ?: return
    val dateFmt = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }

    var showEditQuestionnaire by remember { mutableStateOf(false) }
    if (showEditQuestionnaire) {
        OnboardingScreen(
            vm = vm,
            existing = p,
            editMode = true,
            onDone = { showEditQuestionnaire = false }
        )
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

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Профиль", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        // --- Кнопка редактирования анкеты ---
        Button(
            onClick = { showEditQuestionnaire = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("📝 Редактировать анкету") }

        // --- Основные данные ---
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
                points = weights.map {
                    ChartPoint(it.weightKg.toFloat(), dateFmt.format(Date(it.date)))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                yFormatter = { "%.1f".format(it) }
            )
        }

        // --- Карта мышц за неделю ---
        if (weekLoad.isNotEmpty()) {
            Text("Нагрузка за неделю", style = MaterialTheme.typography.titleMedium)
            MuscleMap(loadByGroup = weekLoad)
        }

        // --- Личные рекорды ---
        if (prs.isNotEmpty()) {
            Text("Личные рекорды", style = MaterialTheme.typography.titleMedium)
            prs.entries.sortedByDescending { it.value }.forEach { (name, value) ->
                val isTime = ExerciseLibrary.isTimeBased(name)
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .padding(10.dp)
                            .fillMaxWidth(),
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
                        Text(dateFmt.format(Date(m.date)),
                            style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            m.chestCm?.let { Text("Грудь: $it", style = MaterialTheme.typography.bodySmall) }
                            m.waistCm?.let { Text("Талия: $it", style = MaterialTheme.typography.bodySmall) }
                            m.hipCm?.let { Text("Бёдра: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
