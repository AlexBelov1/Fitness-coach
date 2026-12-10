package com.example.coach.ui.screens

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.ProfileEntity
import com.example.coach.domain.AchievementEngine
import com.example.coach.service.ReminderScheduler
import com.example.coach.ui.CoachViewModel
import com.example.coach.widget.TrainerWidgetReceiver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreScreen(vm: CoachViewModel, profile: ProfileEntity) {
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val unlocked = remember(achievements) { achievements.map { it.code }.toSet() }
    val ctx = LocalContext.current

    var hour by remember { mutableIntStateOf(profile.reminderHour) }
    var barbell by remember { mutableStateOf(profile.hasBarbell) }
    var dumbbells by remember { mutableStateOf(profile.hasDumbbells) }
    var machines by remember { mutableStateOf(profile.hasMachines) }
    var pullupBar by remember { mutableStateOf(profile.hasPullupBar) }
    var knee by remember { mutableStateOf(profile.injuryKnee) }
    var shoulder by remember { mutableStateOf(profile.injuryShoulder) }
    var back by remember { mutableStateOf(profile.injuryBack) }
    var elbow by remember { mutableStateOf(profile.injuryElbow) }
    var showWidgetHelp by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Виджет", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Виджет показывает следующую тренировку и стрик прямо на главном экране телефона.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = {
                val mgr = AppWidgetManager.getInstance(ctx)
                if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
                    val provider = ComponentName(ctx, TrainerWidgetReceiver::class.java)
                    val success = PendingIntent.getBroadcast(
                        ctx, 0,
                        Intent().setAction("WIDGET_PINNED"),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    @Suppress("DEPRECATION")
                    mgr.requestPinAppWidget(provider, null, success)
                } else {
                    showWidgetHelp = true
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Добавить виджет на главный экран") }
        OutlinedButton(
            onClick = { showWidgetHelp = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Как добавить вручную") }

        Spacer(Modifier.height(20.dp))

        Text("Достижения", style = MaterialTheme.typography.headlineSmall)
        AchievementEngine.all.forEach { a ->
            val isUnlocked = a.code in unlocked
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp)) {
                    Text(
                        if (isUnlocked) "🏆" else "🔒",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(a.title, fontWeight = FontWeight.Medium)
                        Text(a.description, style = MaterialTheme.typography.bodySmall)
                        if (isUnlocked) {
                            achievements.firstOrNull { it.code == a.code }?.let {
                                Text(
                                    "Получено: ${
                                        SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
                                            .format(Date(it.unlockedAt))
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text("Оборудование", style = MaterialTheme.typography.headlineSmall)
        EquipmentToggle("Штанга и блины", barbell) { barbell = it }
        EquipmentToggle("Гантели", dumbbells) { dumbbells = it }
        EquipmentToggle("Тренажёры и блоки", machines) { machines = it }
        EquipmentToggle("Турник / брусья", pullupBar) { pullupBar = it }

        Text("Травмы и ограничения", style = MaterialTheme.typography.headlineSmall)
        EquipmentToggle("Колено", knee) { knee = it }
        EquipmentToggle("Плечо", shoulder) { shoulder = it }
        EquipmentToggle("Поясница", back) { back = it }
        EquipmentToggle("Локоть", elbow) { elbow = it }

        Button(
            onClick = {
                val updated = profile.copy(
                    hasBarbell = barbell, hasDumbbells = dumbbells,
                    hasMachines = machines, hasPullupBar = pullupBar,
                    injuryKnee = knee, injuryShoulder = shoulder,
                    injuryBack = back, injuryElbow = elbow
                )
                vm.saveProfile(updated, regenerate = true)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Применить и перегенерировать") }

        Spacer(Modifier.height(20.dp))

        Text("Напоминания", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Тренировка в $hour:00 (вес — 8:00, итоги недели — Пн 10:00)",
            style = MaterialTheme.typography.bodySmall
        )
        Slider(
            value = hour.toFloat(),
            onValueChange = { hour = it.toInt() },
            valueRange = 5f..23f, steps = 17
        )
        Button(
            onClick = {
                vm.saveProfile(profile.copy(reminderHour = hour))
                ReminderScheduler.scheduleAll(ctx, hour)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Применить") }

        Spacer(Modifier.height(20.dp))

        Text("Программа", style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(
            onClick = {
                vm.saveProfile(
                    profile.copy(
                        hasBarbell = barbell, hasDumbbells = dumbbells,
                        hasMachines = machines, hasPullupBar = pullupBar,
                        injuryKnee = knee, injuryShoulder = shoulder,
                        injuryBack = back, injuryElbow = elbow
                    ),
                    regenerate = true
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сгенерировать заново") }

        Spacer(Modifier.height(20.dp))

        Text("О приложении", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Не заменяет врача. При боли, травмах или хронических заболеваниях — " +
                "консультация специалиста обязательна. Приложение не собирает " +
                "данные наружу, всё хранится локально.",
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (showWidgetHelp) {
        AlertDialog(
            onDismissRequest = { showWidgetHelp = false },
            title = { Text("Как добавить виджет") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1. Сверни приложение и перейди на главный экран")
                    Text("2. Долгое нажатие на пустом месте экрана")
                    Text("3. Выбери «Виджеты» / «Widgets»")
                    Text("4. Найди «Тренер» в списке приложений")
                    Text("5. Перетащи «Следующая тренировка» на экран")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Виджет покажет текущий день, первое упражнение с весом и стрик. " +
                            "Обновляется раз в 30 мин и сразу после сохранения тренировки.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton({ showWidgetHelp = false }) { Text("Понятно") }
            }
        )
    }
}

@Composable
private fun EquipmentToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}
