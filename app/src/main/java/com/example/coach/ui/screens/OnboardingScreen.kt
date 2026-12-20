package com.example.coach.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.coach.data.db.ProfileEntity
import com.example.coach.service.ReminderScheduler
import com.example.coach.ui.CoachViewModel
import com.example.coach.ui.components.EquipmentIcon

@Composable
fun OnboardingScreen(
    vm: CoachViewModel,
    existing: ProfileEntity?,
    editMode: Boolean = false,
    onDone: (() -> Unit)? = null
) {
    var p by remember { mutableStateOf(existing ?: ProfileEntity()) }
    val ctx = LocalContext.current

    val wasCompleted = existing?.questionnaireCompleted == true
    var weightText by remember {
        mutableStateOf(if (wasCompleted) existing!!.weightKg.toString() else "")
    }
    var heightText by remember {
        mutableStateOf(if (wasCompleted) existing!!.heightCm.toString() else "")
    }
    var weightError by remember { mutableStateOf(false) }
    var heightError by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            if (editMode) "Редактирование анкеты" else "Настроим тренера",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            if (editMode) "Измени параметры и сохрани. Программа будет перегенерирована."
            else "Заполни параметры — и программа будет под тебя.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text("Пол", fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(p.gender == "MALE", { p = p.copy(gender = "MALE") }, { Text("Мужской") })
            FilterChip(p.gender == "FEMALE", { p = p.copy(gender = "FEMALE") }, { Text("Женский") })
        }

        Text("Возраст: ${p.age}")
        Slider(p.age.toFloat(), { p = p.copy(age = it.toInt()) }, valueRange = 14f..80f, steps = 65)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = weightText,
                onValueChange = { v ->
                    weightText = v.filter { c -> c.isDigit() || c == '.' }
                    weightError = false
                },
                label = { Text("Вес, кг *") },
                singleLine = true,
                isError = weightError,
                supportingText = if (weightError) ({ Text("Обязательное поле") }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = heightText,
                onValueChange = { v ->
                    heightText = v.filter { c -> c.isDigit() || c == '.' }
                    heightError = false
                },
                label = { Text("Рост, см *") },
                singleLine = true,
                isError = heightError,
                supportingText = if (heightError) ({ Text("Обязательное поле") }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Text("Активность в быту", fontWeight = FontWeight.Medium)
        listOf(
            "SEDENTARY" to "Сидячий",
            "LIGHT" to "Лёгкая",
            "MODERATE" to "Средняя",
            "HIGH" to "Высокая",
            "ATHLETE" to "Спортсмен"
        ).forEach { (k, label) ->
            FilterChip(
                selected = p.activity == k,
                onClick = { p = p.copy(activity = k) },
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Цель", fontWeight = FontWeight.Medium)
        listOf(
            "STRENGTH" to "Сила",
            "HYPERTROPHY" to "Масса",
            "FAT_LOSS" to "Жиросжигание"
        ).forEach { (k, label) ->
            FilterChip(
                selected = p.goal == k,
                onClick = { p = p.copy(goal = k) },
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Уровень", fontWeight = FontWeight.Medium)
        listOf(
            "BEGINNER" to "Новичок",
            "INTERMEDIATE" to "Средний",
            "ADVANCED" to "Продвинутый"
        ).forEach { (k, label) ->
            FilterChip(
                selected = p.level == k,
                onClick = { p = p.copy(level = k) },
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text("Тренировок в неделю: ${p.daysPerWeek}")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (2..6).forEach { d ->
                FilterChip(
                    selected = p.daysPerWeek == d,
                    onClick = { p = p.copy(daysPerWeek = d) },
                    label = { Text("$d") }
                )
            }
        }

        Text("Оборудование", fontWeight = FontWeight.Medium)
        Text("Отметь, что есть в зале или дома.", style = MaterialTheme.typography.bodySmall)

        Text("Свободные веса", fontWeight = FontWeight.SemiBold)
        EquipmentRow("Штанга", p.hasBarbell, "barbell") { p = p.copy(hasBarbell = it) }
        EquipmentRow("Гантели", p.hasDumbbells, "dumbbells") { p = p.copy(hasDumbbells = it) }
        EquipmentRow("Гиря", p.hasKettlebell, "kettlebell") { p = p.copy(hasKettlebell = it) }
        EquipmentRow("Блины (диски)", p.hasWeightPlates, "weightPlates") { p = p.copy(hasWeightPlates = it) }
        EquipmentRow("EZ-гриф", p.hasEzBar, "ezBar") { p = p.copy(hasEzBar = it) }
        EquipmentRow("Скамья", p.hasBench, "bench") { p = p.copy(hasBench = it) }
        EquipmentRow("Стойка для приседаний", p.hasSquatRack, "squatRack") { p = p.copy(hasSquatRack = it) }
        EquipmentRow("Турник", p.hasPullupBar, "pullupBar") { p = p.copy(hasPullupBar = it) }
        EquipmentRow("Брусья", p.hasDipBar, "dipBar") { p = p.copy(hasDipBar = it) }

        Text("Тренажёры и блоки", fontWeight = FontWeight.SemiBold)
        EquipmentRow("Блочный тренажёр (кроссовер)", p.hasCableMachine, "cableMachine") { p = p.copy(hasCableMachine = it) }
        EquipmentRow("Тяга верхнего блока", p.hasLatPulldown, "latPulldown") { p = p.copy(hasLatPulldown = it) }
        EquipmentRow("Жим ногами", p.hasLegPress, "legPress") { p = p.copy(hasLegPress = it) }
        EquipmentRow("Машина Смита", p.hasSmithMachine, "smithMachine") { p = p.copy(hasSmithMachine = it) }
        EquipmentRow("Гакк-приседания", p.hasHackSquat, "hackSquat") { p = p.copy(hasHackSquat = it) }
        EquipmentRow("Кардио-тренажёр", p.hasCardioMachine, "cardioMachine") { p = p.copy(hasCardioMachine = it) }

        Text("Функциональный инвентарь", fontWeight = FontWeight.SemiBold)
        EquipmentRow("Резинки", p.hasResistanceBands, "resistanceBands") { p = p.copy(hasResistanceBands = it) }
        EquipmentRow("Коврик", p.hasMat, "mat") { p = p.copy(hasMat = it) }
        EquipmentRow("Массажный ролл", p.hasFoamRoller, "foamRoller") { p = p.copy(hasFoamRoller = it) }
        EquipmentRow("Медбол", p.hasMedicineBall, "medicineBall") { p = p.copy(hasMedicineBall = it) }
        EquipmentRow("Канаты (battle ropes)", p.hasBattleRopes, "battleRopes") { p = p.copy(hasBattleRopes = it) }
        EquipmentRow("Плиометрический ящик", p.hasPlyoBox, "plyoBox") { p = p.copy(hasPlyoBox = it) }
        EquipmentRow("Утяжелительный жилет", p.hasWeightVest, "weightVest") { p = p.copy(hasWeightVest = it) }
        EquipmentRow("TRX-петли", p.hasTrx, "trx") { p = p.copy(hasTrx = it) }

        Text("Травмы и ограничения", fontWeight = FontWeight.Medium)
        Text("Отметь проблемные зоны — упражнения с нагрузкой на них будут заменены.", style = MaterialTheme.typography.bodySmall)
        EquipmentRow("Колено", p.injuryKnee, null) { p = p.copy(injuryKnee = it) }
        EquipmentRow("Плечо", p.injuryShoulder, null) { p = p.copy(injuryShoulder = it) }
        EquipmentRow("Поясница", p.injuryBack, null) { p = p.copy(injuryBack = it) }
        EquipmentRow("Локоть", p.injuryElbow, null) { p = p.copy(injuryElbow = it) }

        Text("Напоминание о тренировке: ${p.reminderHour}:00")
        Slider(p.reminderHour.toFloat(), { p = p.copy(reminderHour = it.toInt()) }, valueRange = 5f..23f, steps = 17)

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = {
                val w = weightText.toDoubleOrNull()
                val h = heightText.toDoubleOrNull()
                weightError = w == null || w <= 0.0
                heightError = h == null || h <= 0.0
                if (weightError || heightError) return@Button

                val done = p.copy(
                    weightKg = w!!, heightCm = h!!,
                    onboarded = true, questionnaireCompleted = true
                )
                vm.saveProfile(done, regenerate = true)
                ReminderScheduler.scheduleAll(ctx, done.reminderHour)
                onDone?.invoke()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (editMode) "Сохранить и перегенерировать" else "Создать программу")
        }

        if (editMode) {
            OutlinedButton(
                onClick = { onDone?.invoke() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Назад без сохранения") }
        }
    }
}

@Composable
fun EquipmentRow(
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
