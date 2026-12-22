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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.domain.DietPlan
import com.example.coach.domain.DietPlans
import com.example.coach.ui.CoachViewModel
import kotlin.math.roundToInt

@Composable
fun DietPlansScreen(vm: CoachViewModel, onBack: () -> Unit) {
    BackHandler { onBack() }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val p = profile ?: return

    var showFastingDialog by remember { mutableStateOf(false) }
    var expandedPlan by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Планы питания",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Text(
            "Выбери диету — КБЖУ-цели в дневнике питания пересчитаются автоматически.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        DietPlans.all.forEach { plan ->
            val isSelected = p.selectedDiet == plan.code
            val isExpanded = expandedPlan == plan.code

            Card(
                Modifier.fillMaxWidth(),
                colors = if (isSelected) {
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                } else CardDefaults.cardColors()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(plan.icon, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(plan.name, fontWeight = FontWeight.Bold)
                                if (isSelected) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Выбрано",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                plan.shortDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isExpanded) {
                        Spacer(Modifier.height(4.dp))
                        Text(plan.description, style = MaterialTheme.typography.bodySmall)

                        Text(
                            "Правила:",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        plan.rules.forEach { rule ->
                            Text("• $rule", style = MaterialTheme.typography.bodySmall)
                        }

                        if (plan.hasFastingWindow) {
                            Spacer(Modifier.height(4.dp))
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(8.dp)) {
                                    Text(
                                        "Твоё окно питания: ${p.fastingStartHour}:00 – ${p.fastingEndHour}:00",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    OutlinedButton(
                                        onClick = { showFastingDialog = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Изменить окно") }
                                }
                            }
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                expandedPlan = if (isExpanded) null else plan.code
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isExpanded) "Свернуть" else "Подробнее")
                        }
                        if (!isSelected) {
                            Button(
                                onClick = {
                                    vm.selectDiet(plan.code)
                                    if (plan.hasFastingWindow) {
                                        showFastingDialog = true
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Выбрать") }
                        }
                    }
                }
            }
        }

        // Показываем текущие цели под выбранную диету
        val plan = DietPlans.byCode(p.selectedDiet)
        val tdee = vm.estimateTdee(p)
        val targetCal = vm.targetKcal(tdee, p.goal)
        val macros = DietPlans.calculateMacros(plan, p.weightKg, targetCal)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Текущие цели", fontWeight = FontWeight.Medium)
                Text("Диета: ${plan.icon} ${plan.name}", style = MaterialTheme.typography.bodyMedium)
                Text("Калории: $targetCal ккал", style = MaterialTheme.typography.bodyMedium)
                Text("Белки: ${macros.proteinG} г", style = MaterialTheme.typography.bodyMedium)
                Text("Жиры: ${macros.fatG} г", style = MaterialTheme.typography.bodyMedium)
                Text("Углеводы: ${macros.carbG} г", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showFastingDialog) {
        FastingWindowDialog(
            startHour = p.fastingStartHour,
            endHour = p.fastingEndHour,
            onDismiss = { showFastingDialog = false },
            onSave = { start, end ->
                vm.updateFastingWindow(start, end)
                showFastingDialog = false
            }
        )
    }
}

@Composable
private fun FastingWindowDialog(
    startHour: Int,
    endHour: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    var start by remember { mutableIntStateOf(startHour) }
    var end by remember { mutableIntStateOf(endHour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Окно питания") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Начало окна: $start:00",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = start.toFloat(),
                    onValueChange = { start = it.roundToInt().coerceIn(0, 23) },
                    valueRange = 0f..23f,
                    steps = 22
                )

                Text(
                    "Конец окна: $end:00",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = end.toFloat(),
                    onValueChange = { end = it.roundToInt().coerceIn(0, 23) },
                    valueRange = 0f..23f,
                    steps = 22
                )

                Text(
                    "Голодание: ${if (end >= start) end - start else 24 - start + end} ч",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(start, end) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
