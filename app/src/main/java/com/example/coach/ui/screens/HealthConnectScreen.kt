package com.example.coach.ui.screens

import android.util.Log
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.ui.CoachViewModel
import kotlinx.coroutines.launch

private const val TAG = "HealthConnectScreen"

@Composable
fun HealthConnectScreen(vm: CoachViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by vm.profile.collectAsStateWithLifecycle()

    var available by remember { mutableStateOf<Boolean?>(null) }
    var hasPermissions by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        available = try {
            vm.isHealthConnectAvailable()
        } catch (t: Throwable) {
            Log.e(TAG, "isAvailable failed", t)
            false
        }
        if (available == true) {
            hasPermissions = try {
                vm.hasHealthConnectPermissions()
            } catch (t: Throwable) {
                Log.e(TAG, "hasAllPermissions failed", t)
                false
            }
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
            Text("Health Connect", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        when (available) {
            null -> Text("Проверка доступности…")

            false -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Health Connect недоступен", fontWeight = FontWeight.Medium)
                        Text(
                            "На этом устройстве нет Health Connect. На Android 13 и ниже его нужно " +
                                "установить из Play Store (поиск: «Health Connect»). " +
                                "На Android 14+ он встроен в систему.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Ты можешь продолжить пользоваться приложением без Health Connect — " +
                                "вес, шаги и сон вводятся вручную.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Продолжить без Health Connect") }
                    }
                }
            }

            true -> {
                // Лаунчер создаётся только когда HC реально доступен
                val permissionLauncher = rememberLauncherForActivityResult(
                    PermissionController.createRequestPermissionResultContract()
                ) {
                    scope.launch {
                        hasPermissions = try {
                            vm.hasHealthConnectPermissions()
                        } catch (t: Throwable) {
                            Log.e(TAG, "hasAllPermissions after request failed", t)
                            false
                        }
                    }
                }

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
                                    try {
                                        val perms = vm.healthConnectPermissions()
                                        if (perms.isNotEmpty()) {
                                            permissionLauncher.launch(perms)
                                        } else {
                                            Toast.makeText(context, "Health Connect недоступен", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (t: Throwable) {
                                        Log.e(TAG, "launch failed", t)
                                        Toast.makeText(context, "Ошибка: ${t.javaClass.simpleName}", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Запросить разрешения") }
                        }
                    }
                }

                HealthConnectDataCards(vm, profile?.weightKg ?: 0.0, hasPermissions == true)
            }
        }
    }
}

@Composable
private fun HealthConnectDataCards(
    vm: CoachViewModel,
    currentWeightKg: Double,
    permissionsGranted: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var lastSteps by remember { mutableStateOf<Int?>(null) }
    var lastSleep by remember { mutableStateOf<Double?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Вес", fontWeight = FontWeight.Medium)
            Text("Текущий в профиле: ${"%.1f".format(currentWeightKg)} кг", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val changed = vm.syncWeightFromHealthConnect()
                            Toast.makeText(
                                context,
                                if (changed) "✅ Вес обновлён" else "Нет новых данных",
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (t: Throwable) {
                            Toast.makeText(context, "Ошибка: ${t.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = permissionsGranted,
                modifier = Modifier.fillMaxWidth()
            ) { Text("📥 Загрузить вес") }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        try {
                            vm.writeWeightToHealthConnect()
                            Toast.makeText(context, "✅ Записано", Toast.LENGTH_SHORT).show()
                        } catch (t: Throwable) {
                            Toast.makeText(context, "Ошибка: ${t.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = permissionsGranted,
                modifier = Modifier.fillMaxWidth()
            ) { Text("📤 Записать вес") }
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Тренировки", fontWeight = FontWeight.Medium)
            Text(
                "Записать последнюю тренировку в Health Connect — она появится в Google Fit и других приложениях.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(
                onClick = {
                    scope.launch {
                        try {
                            val success = vm.writeLastWorkoutToHealthConnect()
                            Toast.makeText(
                                context,
                                if (success) "✅ Тренировка записана" else "Нет тренировок для записи",
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (t: Throwable) {
                            Toast.makeText(context, "Ошибка: ${t.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                enabled = permissionsGranted,
                modifier = Modifier.fillMaxWidth()
            ) { Text("📤 Записать последнюю тренировку") }
        }
    }
        var autoSync by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        autoSync = vm.profile.value?.autoSyncWorkoutsToHealthConnect ?: false
    }
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.material3.Checkbox(
                checked = autoSync,
                onCheckedChange = {
                    autoSync = it
                    vm.setAutoSyncWorkouts(it)
                }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Автоматически записывать каждую тренировку",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Шаги за сегодня", fontWeight = FontWeight.Medium)
            Text(lastSteps?.let { "$it шагов" } ?: "Нажми, чтобы загрузить", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    scope.launch {
                        lastSteps = try { vm.readStepsFromHealthConnect() } catch (t: Throwable) { 0 }
                    }
                },
                enabled = permissionsGranted,
                modifier = Modifier.fillMaxWidth()
            ) { Text("📥 Загрузить шаги") }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Сон за прошлую ночь", fontWeight = FontWeight.Medium)
            Text(lastSleep?.let { "${"%.1f".format(it)} ч" } ?: "Нажми, чтобы загрузить", style = MaterialTheme.typography.bodySmall)
            Button(
                onClick = {
                    scope.launch {
                        lastSleep = try { vm.readSleepFromHealthConnect() } catch (t: Throwable) { null }
                    }
                },
                enabled = permissionsGranted,
                modifier = Modifier.fillMaxWidth()
            ) { Text("📥 Загрузить сон") }
        }
    }

    Text(
        "Health Connect — системный сервис Android. Приложение читает вес, шаги и сон " +
            "для обновления профиля и рекомендаций. Данные никуда не отправляются.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(Modifier.height(24.dp))
}
