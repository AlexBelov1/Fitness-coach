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
fun HealthConnectScreen(vm: CoachViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile by vm.profile.collectAsStateWithLifecycle()

    var available by remember { mutableStateOf<Boolean?>(null) }
    var hasPermissions by remember { mutableStateOf<Boolean?>(null) }
    var lastSteps by remember { mutableStateOf<Int?>(null) }
    var lastSleep by remember { mutableStateOf<Double?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        scope.launch {
            hasPermissions = try {
                vm.hasHealthConnectPermissions()
            } catch (_: Exception) {
                false
            }
        }
    }

    LaunchedEffect(Unit) {
        available = try {
            vm.isHealthConnectAvailable()
        } catch (_: Exception) {
            false
        }
        if (available == true) {
            hasPermissions = try {
                vm.hasHealthConnectPermissions()
            } catch (_: Exception) {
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
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Health Connect недоступен", fontWeight = FontWeight.Medium)
                        Text(
                            "На этом устройстве нет Health Connect. Установите приложение " +
                                "Health Connect из Play Store (для Android 13 и ниже) " +
                                "или обновите Android до 14+.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            true -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                                            Toast.makeText(
                                                context,
                                                "Health Connect недоступен",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Ошибка: ${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Запросить разрешения")
                            }
                        }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Вес", fontWeight = FontWeight.Medium)
                        Text(
                            "Текущий в профиле: ${"%.1f".format(profile?.weightKg ?: 0.0)} кг",
                            style = MaterialTheme.typography.bodySmall
                        )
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
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Ошибка: ${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📥 Загрузить вес")
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        vm.writeWeightToHealthConnect()
                                        Toast.makeText(
                                            context,
                                            "✅ Записано",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Ошибка: ${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📤 Записать вес")
                        }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Шаги за сегодня", fontWeight = FontWeight.Medium)
                        Text(
                            lastSteps?.let { "$it шагов" } ?: "Нажми, чтобы загрузить",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    lastSteps = try {
                                        vm.readStepsFromHealthConnect()
                                    } catch (_: Exception) {
                                        0
                                    }
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📥 Загрузить шаги")
                        }
                    }
                }

                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Сон за прошлую ночь", fontWeight = FontWeight.Medium)
                        Text(
                            lastSleep?.let { "${"%.1f".format(it)} ч" } ?: "Нажми, чтобы загрузить",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    lastSleep = try {
                                        vm.readSleepFromHealthConnect()
                                    } catch (_: Exception) {
                                        null
                                    }
                                }
                            },
                            enabled = hasPermissions == true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("📥 Загрузить сон")
                        }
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
        }
    }
}
