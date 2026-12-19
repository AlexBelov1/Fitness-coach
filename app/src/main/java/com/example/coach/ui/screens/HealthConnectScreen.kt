package com.example.coach.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.ui.CoachViewModel
import kotlinx.coroutines.launch

@Composable
fun HealthConnectScreen(
    vm: CoachViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by vm.profile.collectAsStateWithLifecycle()

    var available by remember { mutableStateOf<Boolean?>(null) }
    var hasPermissions by remember { mutableStateOf<Boolean?>(null) }
    var lastSteps by remember { mutableStateOf<Int?>(null) }
    var lastSleep by remember { mutableStateOf<Double?>(null) }

    // Лаунчер для запроса разрешений Health Connect
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        scope.launch {
            hasPermissions = vm.hasHealthConnectPermissions()
            if (granted.isNotEmpty()) {
                Toast.makeText(context, "Разрешения получены", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        available = vm.isHealthConnectAvailable()
        if (available == true) {
            hasPermissions = vm.hasHealthConnectPermissions()
        }
    }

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
                "Health Connect",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        when (available) {
            null -> Text("Проверка доступности…")
            false -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Health Connect недоступен", fontWeight = FontWeight.Medium)
                        Text(
                            "На этом устройстве нет Health Connect или он не установлен. " +
                                "Установите приложение Health Connect из Play Store (для Android 13 и ниже).",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            true -> {
                // --- Статус разрешений ---
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Разрешения", fontWeight = FontWeight.Medium)
                        Text(
                            when (hasPermissions) {
                                true -> "✅ Все разрешения получены"
                                false -> "⚠️ Разрешения не выданы"
                                null -> "Проверка…"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (hasPermissions != true) {
                            Button(
                                onClick = {
                                    permissionLauncher.launch(vm.healthConnectPermissions())
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Запросить разрешения") }
                        }
                    }
                }

                // --- Синхронизация веса ---
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Вес", fontWeight = FontWeight.Medium)
                        Text(
                            "Текущий в профиле: ${"%.1f".format(profile?.weightKg ?: 0.0)} кг",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val changed = vm.syncWeightFromHealthConnect()
                                    if (changed) {
                                        Toast.makeText(
                                            context, "✅ Вес обновлён из Health Connect",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context, "Нет новых данных о весе",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📥 Загрузить вес из Health Connect") }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    vm.writeWeightToHealthConnect()
                                    Toast.makeText(
                                        context, "✅ Вес записан в Health Connect",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📤 Записать вес в Health Connect") }
                    }
                }

                // --- Шаги ---
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Шаги за сегодня", fontWeight = FontWeight.Medium)
                        Text(
                            lastSteps?.let { "$it шагов" } ?: "Нажми, чтобы загрузить",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    lastSteps = vm.readStepsFromHealthConnect()
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📥 Загрузить шаги") }
                    }
                }

                // --- Сон ---
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Сон за прошлую ночь", fontWeight = FontWeight.Medium)
                        Text(
                            lastSleep?.let { "${"%.1f".format(it)} ч" } ?: "Нажми, чтобы загрузить",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    lastSleep = vm.readSleepFromHealthConnect()
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("📥 Загрузить сон") }
                    }
                }

                // --- Пояснение ---
                Text(
                    "Health Connect — это системный сервис Android, который хранит данные о здоровье. " +
                        "Приложение читает вес, шаги и сон, чтобы автоматически обновлять профиль и давать " +
                        "более точные рекомендации. Данные никуда не отправляются, всё остаётся на устройстве.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
