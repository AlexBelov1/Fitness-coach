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
        injuryBack = back, injuryElbow = elbow
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ... (секция виджета, достижений — без изменений) ...

        Text("Оборудование", style = MaterialTheme.typography.headlineSmall)
        Text("Если снять галочку — упражнения с этим инвентарём будут заменены.",
            style = MaterialTheme.typography.bodySmall)

        Text("Свободные веса", fontWeight = FontWeight.SemiBold)
        EquipmentToggle("Штанга", barbell) { barbell = it }
        EquipmentToggle("Гантели", dumbbells) { dumbbells = it }
        EquipmentToggle("Гиря", kettlebell) { kettlebell = it }
        EquipmentToggle("Блины (диски)", weightPlates) { weightPlates = it }
        EquipmentToggle("EZ-гриф", ezBar) { ezBar = it }
        EquipmentToggle("Скамья", bench) { bench = it }
        EquipmentToggle("Стойка для приседаний", squatRack) { squatRack = it }
        EquipmentToggle("Турник", pullupBar) { pullupBar = it }
        EquipmentToggle("Брусья", dipBar) { dipBar = it }

        Text("Тренажёры и блоки", fontWeight = FontWeight.SemiBold)
        EquipmentToggle("Блочный тренажёр (кроссовер)", cableMachine) { cableMachine = it }
        EquipmentToggle("Тяга верхнего блока", latPulldown) { latPulldown = it }
        EquipmentToggle("Жим ногами", legPress) { legPress = it }
        EquipmentToggle("Машина Смита", smithMachine) { smithMachine = it }
        EquipmentToggle("Гакк-приседания", hackSquat) { hackSquat = it }
        EquipmentToggle("Кардио-тренажёр", cardioMachine) { cardioMachine = it }

        Text("Функциональный инвентарь", fontWeight = FontWeight.SemiBold)
        EquipmentToggle("Резинки", bands) { bands = it }
        EquipmentToggle("Коврик", mat) { mat = it }
        EquipmentToggle("Массажный ролл", foamRoller) { foamRoller = it }
        EquipmentToggle("Медбол", medBall) { medBall = it }
        EquipmentToggle("Канаты (battle ropes)", battleRopes) { battleRopes = it }
        EquipmentToggle("Плиометрический ящик", plyoBox) { plyoBox = it }
        EquipmentToggle("Утяжелительный жилет", weightVest) { weightVest = it }
        EquipmentToggle("TRX-петли", trx) { trx = it }

        Text("Травмы и ограничения", style = MaterialTheme.typography.headlineSmall)
        EquipmentToggle("Колено", knee) { knee = it }
        EquipmentToggle("Плечо", shoulder) { shoulder = it }
        EquipmentToggle("Поясница", back) { back = it }
        EquipmentToggle("Локоть", elbow) { elbow = it }

        Button(
            onClick = { vm.saveProfile(buildUpdated(), regenerate = true) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Применить и перегенерировать") }

        // ... (секция напоминаний, программы, о приложении — без изменений) ...
    }
}

@Composable
private fun EquipmentToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label)
    }
}
Text(
    "Exercise data by RepDB (repdb.co)",
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.primary
)
