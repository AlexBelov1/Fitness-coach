package com.example.coach.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.domain.BalanceRatio
import com.example.coach.domain.BalanceStatus
import com.example.coach.domain.StructuralBalanceEngine
import com.example.coach.ui.CoachViewModel

@Composable
fun StructuralBalanceScreen(vm: CoachViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }

    val setLogs by vm.setLogs.collectAsStateWithLifecycle()
    val ratios = remember(setLogs) {
        StructuralBalanceEngine.analyze(setLogs, days = 30)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Структурный баланс",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "Анализ соотношения объёма мышц-антагонистов за последние 30 дней. " +
                "Помогает выявить дисбалансы и предотвратить травмы.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (ratios.isEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Недостаточно данных", fontWeight = FontWeight.Medium)
                    Text(
                        "Нужно хотя бы по одной тренировке на каждую из групп мышц " +
                            "(квадрицепс, бицепс бедра, грудь, спина, бицепс, трицепс). " +
                            "Продолжай тренироваться — анализ появится автоматически.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            return
        }

        ratios.forEach { ratio ->
            BalanceCard(ratio)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun BalanceCard(ratio: BalanceRatio) {
    val statusColor = when (ratio.status) {
        BalanceStatus.OK -> MaterialTheme.colorScheme.primary
        BalanceStatus.WARNING -> Color(0xFFFF9800)
        BalanceStatus.CRITICAL -> MaterialTheme.colorScheme.error
    }
    val statusLabel = when (ratio.status) {
        BalanceStatus.OK -> "✅ Норма"
        BalanceStatus.WARNING -> "⚠️ Внимание"
        BalanceStatus.CRITICAL -> "🚨 Критично"
    }

    Card(
        Modifier.fillMaxWidth(),
        colors = if (ratio.status == BalanceStatus.CRITICAL) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        } else CardDefaults.cardColors()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(ratio.name, fontWeight = FontWeight.Bold)
            Text(
                statusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
                fontWeight = FontWeight.Medium
            )

            // Объёмы
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${ratio.leftLabel}: ${ratio.leftValue.toInt()} у.е.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "${ratio.rightLabel}: ${ratio.rightValue.toInt()} у.е.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Соотношение
            val ratioText = if (ratio.rightValue > 0 && ratio.leftValue > 0) {
                "%.2f".format(ratio.actualRatio)
            } else "—"
            Text(
                "Фактическое соотношение: $ratioText (цель ${ratio.targetMin}–${ratio.targetMax})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )

            // Прогресс-бар (нормализованный)
            val fraction = (ratio.actualRatio / ratio.targetMax).toFloat().coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = statusColor
            )

            // Совет
            Text(
                ratio.advice,
                style = MaterialTheme.typography.bodySmall,
                color = if (ratio.status == BalanceStatus.CRITICAL)
                    MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
