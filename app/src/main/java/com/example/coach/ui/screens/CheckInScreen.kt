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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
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
import kotlin.math.roundToInt

@Composable
fun CheckInScreen(
    onDone: () -> Unit,
    onSave: (sleepHours: Double, sleepQuality: Int, wellbeing: Int,
             soreness: Int, stress: Int) -> Unit,
    existingReadiness: Int? = null
) {
    var sleepHoursText by remember { mutableStateOf("7.0") }
    var sleepQuality by remember { mutableStateOf(3) }
    var wellbeing by remember { mutableStateOf(3) }
    var soreness by remember { mutableStateOf(3) }
    var stress by remember { mutableStateOf(3) }

    val sleepHours = sleepHoursText.toDoubleOrNull() ?: 0.0

    // Предпросмотр readiness (приблизительно, как в ViewModel)
    val sleepScore = when {
        sleepHours < 4 -> 20.0
        sleepHours < 5 -> 40.0
        sleepHours < 6 -> 60.0
        sleepHours < 7 -> 80.0
        sleepHours <= 9 -> 100.0
        else -> 85.0
    }
    val previewReadiness = (
        0.35 * sleepScore +
            0.15 * ((sleepQuality - 1) * 25.0) +
            0.20 * ((wellbeing - 1) * 25.0) +
            0.15 * ((soreness - 1) * 25.0) +
            0.15 * ((stress - 1) * 25.0)
        ).roundToInt().coerceIn(0, 100)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Как ты сегодня?",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Ответь на 5 вопросов — тренер оценит готовность и подстроит нагрузку.",
            style = MaterialTheme.typography.bodyMedium
        )

        // Сон
        Text("Сон, часов", fontWeight = FontWeight.Medium)
        OutlinedTextField(
            value = sleepHoursText,
            onValueChange = { sleepHoursText = it.filter { c -> c.isDigit() || c == '.' } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        RatingSlider("Качество сна", sleepQuality, { sleepQuality = it },
            labels = listOf("Плохо", "", "Средне", "", "Отлично"))

        RatingSlider("Самочувствие", wellbeing, { wellbeing = it },
            labels = listOf("Разбит", "", "Норм", "", "Бодр"))

        RatingSlider("Мышцы (боль)", soreness, { soreness = it },
            labels = listOf("Сильно болят", "", "Средне", "", "Не болят"))

        RatingSlider("Стресс", stress, { stress = it },
            labels = listOf("Очень", "", "Средне", "", "Спокоен"))

        Spacer(Modifier.height(8.dp))

        // Предпросмотр
        val color = when {
            previewReadiness >= 75 -> MaterialTheme.colorScheme.primaryContainer
            previewReadiness >= 60 -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.errorContainer
        }
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = color)
        ) {
            Column(
                Modifier.padding(12.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Готовность", style = MaterialTheme.typography.labelMedium)
                Text(
                    "$previewReadiness / 100",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    when {
                        previewReadiness >= 75 -> "Отличное состояние — тренируйся в полную силу"
                        previewReadiness >= 60 -> "Хорошее — можно тренироваться, но следи за RPE"
                        else -> "Низкая — рекомендуем облегчённую тренировку"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                onSave(sleepHours, sleepQuality, wellbeing, soreness, stress)
                onDone()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сохранить") }

        if (existingReadiness != null) {
            Text(
                "Сегодня уже был чек-ин (готовность $existingReadiness). Новое значение заменит старое.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RatingSlider(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    labels: List<String>
) {
    Column {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontWeight = FontWeight.Medium)
            Text("$value / 5", style = MaterialTheme.typography.bodySmall)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(1, 5)) },
            valueRange = 1f..5f,
            steps = 3
        )
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { t ->
                Text(t, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
