package com.example.coach.ui.screens

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.ThemePrefs
import com.example.coach.data.db.ProfileEntity
import com.example.coach.domain.AchievementEngine
import com.example.coach.service.ReminderScheduler
import com.example.coach.ui.CoachViewModel
import com.example.coach.ui.components.EquipmentIcon
import com.example.coach.widget.TrainerWidgetReceiver
import com.example.coach.ui.screens.ChallengesScreen
import com.example.coach.ui.screens.DietPlansScreen
import com.example.coach.ui.screens.GoalsScreen
import com.example.coach.ui.screens.BreathingScreen
import com.example.coach.util.ShareUtils
import com.example.coach.ui.screens.HeatmapScreen
import com.example.coach.ui.screens.StructuralBalanceScreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoreScreen(
    vm: CoachViewModel,
    profile: ProfileEntity,
    themeMode: String = ThemePrefs.MODE_SYSTEM,
    onThemeModeChange: (String) -> Unit = {}
) {
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val unlocked = remember(achievements) { achievements.map { it.code }.toSet() }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var hour by remember { mutableIntStateOf(profile.reminderHour) }
    var barbell by remember { mutableStateOf(profile.hasBarbell) }
    var dumbbells by remember { mutableStateOf(profile.hasDumbbells) }
    var kettlebell by remember { mutableStateOf(profile.hasKettlebell) }
    var weightPlates by remember { mutableStateOf(profile.hasWeightPlates) }
    var ezBar by remember { mutableStateOf(profile.hasEzBar) }
    var bench by remember { mutableStateOf(profile.hasBench) }
    var squatRack by remember { mutableStateOf(profile.hasSquatRack) }
    var pullupBar by remember { mutableStateOf(profile.hasPullupBar) }
    var dipBar by remember { mutableStateOf(profile.hasDipBar) }
    var cableMachine by remember { mutableStateOf(profile.hasCableMachine) }
    var latPulldown by remember { mutableStateOf(profile.hasLatPulldown) }
    var legPress by remember { mutableStateOf(profile.hasLegPress) }
    var smithMachine by remember { mutableStateOf(profile.hasSmithMachine) }
    var hackSquat by remember { mutableStateOf(profile.hasHackSquat) }
    var cardioMachine by remember { mutableStateOf(profile.hasCardioMachine) }
    var bands by remember { mutableStateOf(profile.hasResistanceBands) }
    var mat by remember { mutableStateOf(profile.hasMat) }
    var foamRoller by remember { mutableStateOf(profile.hasFoamRoller) }
    var medBall by remember { mutableStateOf(profile.hasMedicineBall) }
    var battleRopes by remember { mutableStateOf(profile.hasBattleRopes) }
    var plyoBox by remember { mutableStateOf(profile.hasPlyoBox) }
    var weightVest by remember { mutableStateOf(profile.hasWeightVest) }
    var trx by remember { mutableStateOf(profile.hasTrx) }
    var knee by remember { mutableStateOf(profile.injuryKnee) }
    var shoulder by remember { mutableStateOf(profile.injuryShoulder) }
    var back by remember { mutableStateOf(profile.injuryBack) }
    var elbow by remember { mutableStateOf(profile.injuryElbow) }
    var showWidgetHelp by remember { mutableStateOf(false) }
    var showHealthConnect by remember { mutableStateOf(false) }
    var showChallenges by remember { mutableStateOf(false) }
    var showDietPlans by remember { mutableStateOf(false) }
    var showGoals by remember { mutableStateOf(false) }
    var showBreathing by remember { mutableStateOf(false) }
    var showHeatmap by remember { mutableStateOf(false) }
    var showStructuralBalance by remember { mutableStateOf(false) }
    var smartWater by remember { mutableStateOf(profile.smartWaterEnabled) }
    var smartWeighin by remember { mutableStateOf(profile.smartWeighinEnabled) }
    var smartCheckIn by remember { mutableStateOf(profile.smartCheckInEnabled) }
    var smartWorkout by remember { mutableStateOf(profile.smartWorkoutEnabled) }
    var smartDeload by remember { mutableStateOf(profile.smartDeloadEnabled) }
    var smartProtein by remember { mutableStateOf(profile.smartProteinEnabled) }
    var smartStreak by remember { mutableStateOf(profile.smartStreakEnabled) }
    var smartMissed by remember { mutableStateOf(profile.smartMissedEnabled) }
    var smartStagnation by remember { mutableStateOf(profile.smartStagnationEnabled) }
    var smartGoal by remember { mutableStateOf(profile.smartGoalEnabled) }
    var useRir by remember { mutableStateOf(profile.useRir) }
    var weekStartsMonday by remember { mutableStateOf(profile.weekStartsMonday) }
    var showImportConfirm by remember { mutableStateOf<String?>(null) }

    // --- Экспорт ---
    val createFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = vm.exportAllData()
                    ctx.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray())
                    }
                    Toast.makeText(ctx, "✅ Данные сохранены", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // --- Импорт ---
    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = ctx.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.readText()
                    if (json.isNullOrBlank()) {
                        Toast.makeText(ctx, "Файл пустой", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    showImportConfirm = json
                } catch (e: Exception) {
                    Toast.makeText(ctx, "Ошибка чтения: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    fun buildUpdated(): ProfileEntity = profile.copy(
        hasBarbell = barbell, hasDumbbells = dumbbells, hasKettlebell = kettlebell,
        hasWeightPlates = weightPlates, hasEzBar = ezBar, hasBench = bench,
        hasSquatRack = squatRack, hasPullupBar = pullupBar, hasDipBar = dipBar,
        hasCableMachine = cableMachine, hasLatPulldown = latPulldown,
        hasLegPress = legPress, hasSmithMachine = smithMachine,
        hasHackSquat = hackSquat, hasCardioMachine = cardioMachine,
        hasResistanceBands = bands, hasMat = mat, hasFoamRoller = foamRoller,
        hasMedicineBall = medBall, hasBattleRopes = battleRopes,
        hasPlyoBox = plyoBox, hasWeightVest = weightVest, hasTrx = trx,
        injuryKnee = knee, injuryShoulder = shoulder,
        injuryBack = back, injuryElbow = elbow,
        smartWaterEnabled = smartWater,
        smartWeighinEnabled = smartWeighin,
        smartCheckInEnabled = smartCheckIn,
        smartWorkoutEnabled = smartWorkout,
        smartDeloadEnabled = smartDeload,
        smartProteinEnabled = smartProtein,
        smartStreakEnabled = smartStreak,
        smartMissedEnabled = smartMissed,
        smartStagnationEnabled = smartStagnation,
        smartGoalEnabled = smartGoal,
        useRir = useRir,
        weekStartsMonday = weekStartsMonday
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showStructuralBalance) {
            StructuralBalanceScreen(vm = vm, onBack = { showStructuralBalance = false })
            return
        }
        if (showHeatmap) {
            HeatmapScreen(vm = vm, onBack = { showHeatmap = false })
            return
        }
        if (showBreathing) {
            BreathingScreen(onBack = { showBreathing = false })
            return
        }
        if (showGoals) {
            GoalsScreen(vm = vm, onBack = { showGoals = false })
            return
        }
        if (showDietPlans) {
            DietPlansScreen(vm = vm, onBack = { showDietPlans = false })
            return
        }
        if (showChallenges) {
            ChallengesScreen(vm = vm, onBack = { showChallenges = false })
            return
        }
        if (showHealthConnect) {
            HealthConnectScreen(vm = vm, onBack = { showHealthConnect = false })
            return
        }
                Text("Структурный баланс", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Соотношение мышц-антагонистов: H:Q, жимы/тяги, бицепс/трицепс. " +
                "Помогает выявить дисбалансы и предотвратить травмы.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showStructuralBalance = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("⚖️ Анализ структурного баланса") }

        Spacer(Modifier.height(20.dp))
                Text("Активность", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Тепловая карта за год — как в GitHub. Видно, где были тренировки, а где «дыры».",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showHeatmap = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("🗓️ Тепловая карта за год") }

        Spacer(Modifier.height(20.dp))
                Text("Дыхательные практики", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Box breathing, 4-7-8, резонансное дыхание — 5 минут в день для снижения стресса и улучшения сна.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showBreathing = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("🌬️ Открыть дыхательные практики") }

        Spacer(Modifier.height(20.dp))
                Text("Цели", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Поставь цель и получи план достижения с прогнозом даты.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showGoals = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("🎯 Открыть цели и план") }

        Spacer(Modifier.height(20.dp))
                Text("Планы питания", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Кето, средиземноморская, интервальное голодание и другие — с пересчётом КБЖУ.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showDietPlans = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("🍽 Открыть планы питания") }

        Spacer(Modifier.height(20.dp))
                Text("Челленджи", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Недельные вызовы: тренировки, вода, белок, взвешивание.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showChallenges = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("🏆 Открыть челленджи") }

        Spacer(Modifier.height(20.dp))
                Text("Health Connect", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Синхронизация веса, шагов и сна с системным сервисом Android.",
            style = MaterialTheme.typography.bodySmall
        )
        Button(
            onClick = { showHealthConnect = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("⚙️ Настроить Health Connect") }

        Spacer(Modifier.height(20.dp))
        // ============ ТЕМА ============
        Text("Тема", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = themeMode == ThemePrefs.MODE_SYSTEM,
                onClick = { onThemeModeChange(ThemePrefs.MODE_SYSTEM) },
                label = { Text("Системная") }
            )
            FilterChip(
                selected = themeMode == ThemePrefs.MODE_LIGHT,
                onClick = { onThemeModeChange(ThemePrefs.MODE_LIGHT) },
                label = { Text("Светлая") }
            )
            FilterChip(
                selected = themeMode == ThemePrefs.MODE_DARK,
                onClick = { onThemeModeChange(ThemePrefs.MODE_DARK) },
                label = { Text("Тёмная") }
            )
        }

        Spacer(Modifier.height(12.dp))

        // ============ ЭКСПОРТ / ИМПОРТ ============
        Text("Данные", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Резервная копия всего: профиль, программа, история, дневник питания. Файл JSON — можно хранить в облаке или перенести на другое устройство.",
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val name = "coach_backup_${System.currentTimeMillis()}.json"
                    createFileLauncher.launch(name)
                },
                modifier = Modifier.weight(1f)
            ) { Text("💾 Экспорт") }
            OutlinedButton(
                onClick = {
                    openFileLauncher.launch(arrayOf("application/json", "*/*"))
                },
                modifier = Modifier.weight(1f)
            ) { Text("📂 Импорт") }
        }

        Spacer(Modifier.height(12.dp))

        // ============ ВИДЖЕТ ============
        Text("Виджет", style = MaterialTheme.typography.headlineSmall)
        Text("Виджет показывает следующую тренировку и стрик прямо на главном экране.",
            style = MaterialTheme.typography.bodySmall)
        Button(
            onClick = {
                val mgr = AppWidgetManager.getInstance(ctx)
                if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
                    val provider = ComponentName(ctx, TrainerWidgetReceiver::class.java)
                    val success = PendingIntent.getBroadcast(
                        ctx, 0, Intent().setAction("WIDGET_PINNED"),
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
        OutlinedButton({ showWidgetHelp = true }, Modifier.fillMaxWidth()) { Text("Как добавить вручную") }

        Spacer(Modifier.height(20.dp))

        // ============ ДОСТИЖЕНИЯ ============
                Text("Достижения", style = MaterialTheme.typography.headlineSmall)
        AchievementEngine.all.forEach { a ->
            val isUnlocked = a.code in unlocked
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(12.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isUnlocked) "🏆" else "🔒", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.title, fontWeight = FontWeight.Medium)
                        Text(a.description, style = MaterialTheme.typography.bodySmall)
                        if (isUnlocked) {
                            achievements.firstOrNull { it.code == a.code }?.let {
                                Text(
                                    "Получено: ${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(it.unlockedAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (isUnlocked) {
                        IconButton(onClick = {
                            achievements.firstOrNull { it.code == a.code }?.let { ach ->
                                val text = ShareUtils.buildAchievementShareText(ach)
                                ShareUtils.shareText(ctx, text)
                            }
                        }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Поделиться"
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))

        // ============ ОБОРУДОВАНИЕ ============
        Text("Оборудование", style = MaterialTheme.typography.headlineSmall)
        Text("Если снять галочку — упражнения с этим инвентарём будут заменены.",
            style = MaterialTheme.typography.bodySmall)

        Text("Свободные веса", fontWeight = FontWeight.SemiBold)
        EquipmentToggle("Штанга", barbell, "barbell") { barbell = it }
        EquipmentToggle("Гантели", dumbbells, "dumbbells") { dumbbells = it }
        EquipmentToggle("Гиря", kettlebell, "kettlebell") { kettlebell = it }
        EquipmentToggle("Блины (диски)", weightPlates, "weightPlates") { weightPlates = it }
        EquipmentToggle("EZ-гриф", ezBar, "ezBar") { ezBar = it }
        EquipmentToggle("Скамья", bench, "bench") { bench = it }
        EquipmentToggle("Стойка для приседаний", squatRack, "squatRack") { squatRack = it }
        EquipmentToggle("Турник", pullupBar, "pullupBar") { pullupBar = it }
        EquipmentToggle("Брусья", dipBar, "dipBar") { dipBar = it }

        Text("Тренажёры и блоки", fontWeight = FontWeight.SemiBold)
        EquipmentToggle("Блочный тренажёр (кроссовер)", cableMachine, "cableMachine") { cableMachine = it }
        EquipmentToggle("Тяга верхнего блока", latPulldown, "latPulldown") { latPulldown = it }
        EquipmentToggle("Жим ногами", legPress, "legPress") { legPress = it }
        EquipmentToggle("Машина Смита", smithMachine, "smithMachine") { smithMachine = it }
        EquipmentToggle("Гакк-приседания", hackSquat, "hackSquat") { hackSquat = it }
        EquipmentToggle("Кардио-тренажёр", cardioMachine, "cardioMachine") { cardioMachine = it }

        Text("Функциональный инвентарь", fontWeight = FontWeight.SemiBold)
        EquipmentToggle("Резинки", bands, "resistanceBands") { bands = it }
        EquipmentToggle("Коврик", mat, "mat") { mat = it }
        EquipmentToggle("Массажный ролл", foamRoller, "foamRoller") { foamRoller = it }
        EquipmentToggle("Медбол", medBall, "medicineBall") { medBall = it }
        EquipmentToggle("Канаты (battle ropes)", battleRopes, "battleRopes") { battleRopes = it }
        EquipmentToggle("Плиометрический ящик", plyoBox, "plyoBox") { plyoBox = it }
        EquipmentToggle("Утяжелительный жилет", weightVest, "weightVest") { weightVest = it }
        EquipmentToggle("TRX-петли", trx, "trx") { trx = it }

        Spacer(Modifier.height(12.dp))

        // ============ ТРАВМЫ ============
        Text("Травмы и ограничения", style = MaterialTheme.typography.headlineSmall)
        EquipmentToggle("Колено", knee, null) { knee = it }
        EquipmentToggle("Плечо", shoulder, null) { shoulder = it }
        EquipmentToggle("Поясница", back, null) { back = it }
        EquipmentToggle("Локоть", elbow, null) { elbow = it }

        Button(
            onClick = { vm.saveProfile(buildUpdated(), regenerate = true) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Применить и перегенерировать") }

        Spacer(Modifier.height(20.dp))
        Text("Шкала усилия", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Выбери, что удобнее: RPE (1–10, общая тяжесть) или RIR " +
                "(0–5, сколько повторов осталось в запасе).",
            style = MaterialTheme.typography.bodySmall
        )
        EquipmentToggle("Использовать RIR вместо RPE", useRir, null) { useRir = it }

        Button(
            onClick = { vm.saveProfile(buildUpdated()) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сохранить шкалу усилия") }

        Spacer(Modifier.height(20.dp))
                Text("Начало недели", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Влияет на недельный отчёт, стрики и челленджи. " +
                "В России привычнее понедельник, в США — воскресенье.",
            style = MaterialTheme.typography.bodySmall
        )
        EquipmentToggle("Неделя начинается с понедельника", weekStartsMonday, null) {
            weekStartsMonday = it
        }

        Button(
            onClick = { vm.saveProfile(buildUpdated()) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сохранить начало недели") }

        Spacer(Modifier.height(20.dp))
        // ============ НАПОМИНАНИЯ ============
        Text("Умные напоминания", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Приложение само напоминает, когда нужно — с учётом твоих данных. " +
                "Проверка каждые 2 часа в течение дня (8:00–22:00).",
            style = MaterialTheme.typography.bodySmall
        )
                EquipmentToggle("💧 Вода (если выпито мало)", smartWater, null) { smartWater = it }
        EquipmentToggle("⚖️ Взвешивание (если >7 дней)", smartWeighin, null) { smartWeighin = it }
        EquipmentToggle("🔋 Чек-ин утром", smartCheckIn, null) { smartCheckIn = it }
        EquipmentToggle("🏋️ Тренировка вечером", smartWorkout, null) { smartWorkout = it }
        EquipmentToggle("😴 Разгрузка (если RPE растёт)", smartDeload, null) { smartDeload = it }
        EquipmentToggle("🥩 Белок (если мало к вечеру)", smartProtein, null) { smartProtein = it }
        EquipmentToggle("🔥 Стрик под угрозой", smartStreak, null) { smartStreak = it }
        EquipmentToggle("🏋️ Возвращайся (если 5+ дней)", smartMissed, null) { smartMissed = it }
        EquipmentToggle("📊 Стагнация веса (3 недели)", smartStagnation, null) { smartStagnation = it }
        EquipmentToggle("🎯 Цель близко (85–99%)", smartGoal, null) { smartGoal = it }

        Button(
            onClick = { vm.saveProfile(buildUpdated()) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сохранить настройки напоминаний") }

        Spacer(Modifier.height(20.dp))
        Text("Напоминания", style = MaterialTheme.typography.headlineSmall)
        Text("Тренировка в $hour:00 (вес — 8:00, итоги недели — Пн 10:00)",
            style = MaterialTheme.typography.bodySmall)
        Slider(hour.toFloat(), { hour = it.toInt() }, valueRange = 5f..23f, steps = 17)
        Button(
            onClick = {
                vm.saveProfile(profile.copy(reminderHour = hour))
                ReminderScheduler.scheduleAll(ctx, hour)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Применить") }

        Spacer(Modifier.height(20.dp))

        // ============ ПРОГРАММА ============
        Text("Программа", style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(
            onClick = { vm.saveProfile(buildUpdated(), regenerate = true) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Сгенерировать заново") }

        Spacer(Modifier.height(20.dp))

        // ============ О ПРИЛОЖЕНИИ ============
        Text("О приложении", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Не заменяет врача. При боли, травмах или хронических заболеваниях — " +
                "консультация специалиста обязательна. Приложение не собирает " +
                "данные наружу, всё хранится локально.",
            style = MaterialTheme.typography.bodySmall
        )
       Text(
    "Exercise media © Gym visual — https://gymvisual.com/",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.primary
)
    }

    // ---- Диалог подтверждения импорта ----
    val importJson = showImportConfirm
    if (importJson != null) {
        AlertDialog(
            onDismissRequest = { showImportConfirm = null },
            title = { Text("⚠️ Импорт данных") },
            text = {
                Text(
                    "Все текущие данные будут заменены данными из файла. " +
                        "Это действие нельзя отменить. Продолжить?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showImportConfirm = null
                    scope.launch {
                        val ok = vm.importAllData(importJson)
                        Toast.makeText(
                            ctx,
                            if (ok) "✅ Импорт завершён" else "❌ Ошибка импорта",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }) { Text("Импортировать") }
            },
            dismissButton = {
                TextButton({ showImportConfirm = null }) { Text("Отмена") }
            }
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
                }
            },
            confirmButton = { TextButton({ showWidgetHelp = false }) { Text("Понятно") } }
        )
    }
}

@Composable
private fun EquipmentToggle(
    label: String,
    checked: Boolean,
    flagName: String?,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Иконка или пустой placeholder — чтобы чекбоксы стояли на одной вертикали
        if (flagName != null) {
            EquipmentIcon(flagName = flagName, size = 24)
        } else {
            Spacer(Modifier.width(24.dp))
        }
        Spacer(Modifier.width(8.dp))
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

