package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

data class BreathingPattern(
    val code: String,
    val name: String,
    val description: String,
    val inhaleSec: Int,
    val holdAfterInhaleSec: Int,
    val exhaleSec: Int,
    val holdAfterExhaleSec: Int,
    val totalMinutes: Int,
    val benefits: String,
    val icon: String
)

object BreathingPatterns {
    val all = listOf(
        BreathingPattern(
            code = "BOX",
            name = "Квадратное (Box)",
            description = "4-4-4-4 — равные фазы для фокуса и спокойствия",
            inhaleSec = 4,
            holdAfterInhaleSec = 4,
            exhaleSec = 4,
            holdAfterExhaleSec = 4,
            totalMinutes = 5,
            benefits = "Снижает стресс, помогает сосредоточиться. Используется спецназом и пилотами перед ответственными задачами.",
            icon = "🔲"
        ),
        BreathingPattern(
            code = "478",
            name = "4-7-8 (для сна)",
            description = "Вдох 4 · задержка 7 · выдох 8",
            inhaleSec = 4,
            holdAfterInhaleSec = 7,
            exhaleSec = 8,
            holdAfterExhaleSec = 0,
            totalMinutes = 4,
            benefits = "Активирует парасимпатическую систему. Идеально перед сном — помогает заснуть быстрее.",
            icon = "😴"
        ),
        BreathingPattern(
            code = "RESONANT",
            name = "Резонансное 5-5",
            description = "Вдох 5 · выдох 5 — баланс нервной системы",
            inhaleSec = 5,
            holdAfterInhaleSec = 0,
            exhaleSec = 5,
            holdAfterExhaleSec = 0,
            totalMinutes = 5,
            benefits = "Стабилизирует сердечный ритм и HRV. Оптимально для ежедневной практики — утром или вечером.",
            icon = "🌊"
        ),
        BreathingPattern(
            code = "WH",
            name = "Wim Hof (энергия)",
            description = "Глубокий вдох 2 · выдох 2 — 30 циклов",
            inhaleSec = 2,
            holdAfterInhaleSec = 0,
            exhaleSec = 2,
            holdAfterExhaleSec = 0,
            totalMinutes = 2,
            benefits = "Бодрит, повышает энергию и устойчивость к холоду. НЕ делай в воде и за рулём — возможна потеря сознания.",
            icon = "⚡"
        )
    )
}

@Composable
fun BreathingScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    var selectedPattern by remember { mutableStateOf<BreathingPattern?>(null) }

    if (selectedPattern == null) {
        BreathingListScreen(onBack = onBack, onSelect = { selectedPattern = it })
    } else {
        BreathingSessionScreen(
            pattern = selectedPattern!!,
            onBack = { selectedPattern = null }
        )
    }
}

@Composable
private fun BreathingListScreen(
    onBack: () -> Unit,
    onSelect: (BreathingPattern) -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Дыхательные практики",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "5 минут в день снижают стресс, улучшают сон и помогают восстановиться после тренировки.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        BreathingPatterns.all.forEach { pattern ->
            Card(
                onClick = { onSelect(pattern) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(pattern.icon, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pattern.name, fontWeight = FontWeight.Bold)
                            Text(
                                pattern.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        "⏱ ${pattern.totalMinutes} мин · ${pattern.benefits}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BreathingSessionScreen(
    pattern: BreathingPattern,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var running by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf("Приготовься") }
    var phaseSecondsLeft by remember { mutableIntStateOf(0) }
    var cycleCount by remember { mutableIntStateOf(0) }
    var totalSecondsLeft by remember { mutableIntStateOf(pattern.totalMinutes * 60) }
    var scaleTarget by remember { mutableStateOf(0.6f) }

    // Анимация круга
    val circleScale by animateFloatAsState(
        targetValue = scaleTarget,
        animationSpec = tween(durationMillis = 800),
        label = "breath_scale"
    )

    // Основной цикл дыхания
    LaunchedEffect(running, pattern) {
        if (!running) return@LaunchedEffect
        while (totalSecondsLeft > 0) {
            // Вдох
            phase = "Вдох"
            scaleTarget = 1f
            for (s in pattern.inhaleSec downTo 1) {
                if (!running) return@LaunchedEffect
                phaseSecondsLeft = s
                delay(1000)
                totalSecondsLeft--
                if (totalSecondsLeft <= 0) break
            }
            if (totalSecondsLeft <= 0) break

            // Задержка после вдоха
            if (pattern.holdAfterInhaleSec > 0) {
                phase = "Задержка"
                scaleTarget = 1f
                for (s in pattern.holdAfterInhaleSec downTo 1) {
                    if (!running) return@LaunchedEffect
                    phaseSecondsLeft = s
                    delay(1000)
                    totalSecondsLeft--
                    if (totalSecondsLeft <= 0) break
                }
            }
            if (totalSecondsLeft <= 0) break

            // Выдох
            phase = "Выдох"
            scaleTarget = 0.6f
            for (s in pattern.exhaleSec downTo 1) {
                if (!running) return@LaunchedEffect
                phaseSecondsLeft = s
                delay(1000)
                totalSecondsLeft--
                if (totalSecondsLeft <= 0) break
            }
            if (totalSecondsLeft <= 0) break

            // Задержка после выдоха
            if (pattern.holdAfterExhaleSec > 0) {
                phase = "Задержка"
                scaleTarget = 0.6f
                for (s in pattern.holdAfterExhaleSec downTo 1) {
                    if (!running) return@LaunchedEffect
                    phaseSecondsLeft = s
                    delay(1000)
                    totalSecondsLeft--
                    if (totalSecondsLeft <= 0) break
                }
            }
            if (totalSecondsLeft <= 0) break

            cycleCount++
        }
        phase = "Готово"
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                pattern.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        // --- Круг с анимацией ---
        Box(
            Modifier
                .fillMaxWidth()
                .height(320.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(240.dp)
                    .scale(circleScale)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
            )
            Box(
                Modifier
                    .size(240.dp)
                    .scale(circleScale)
                    .alpha(0.5f)
                    .background(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )
            Box(
                Modifier
                    .size(240.dp)
                    .scale(circleScale)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        phase,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (phaseSecondsLeft > 0 && phase != "Готово") {
                        Text(
                            "$phaseSecondsLeft",
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Счётчики ---
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Циклов", style = MaterialTheme.typography.labelMedium)
                Text(
                    "$cycleCount",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Осталось", style = MaterialTheme.typography.labelMedium)
                Text(
                    "%d:%02d".format(totalSecondsLeft / 60, totalSecondsLeft % 60),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Кнопки управления ---
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { running = !running },
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.size(6.dp))
                Text(if (running) "Пауза" else "Продолжить")
            }
            OutlinedButton(
                onClick = {
                    running = false
                    phase = "Приготовься"
                    phaseSecondsLeft = 0
                    cycleCount = 0
                    totalSecondsLeft = pattern.totalMinutes * 60
                    scaleTarget = 0.6f
                    running = true
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Заново")
            }
        }

        if (totalSecondsLeft <= 0) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "🎉 Сессия завершена",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Циклов: $cycleCount · Время: ${pattern.totalMinutes} мин",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Готово") }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
