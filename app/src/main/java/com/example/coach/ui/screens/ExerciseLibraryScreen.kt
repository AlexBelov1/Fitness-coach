package com.example.coach.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.coach.data.ExerciseInfo
import com.example.coach.data.ExerciseLibrary
import com.example.coach.ui.components.ExerciseImage
import com.example.coach.ui.components.MuscleIconsRow

@Composable
fun ExerciseLibraryScreen() {
    val all = ExerciseLibrary.all

    if (all.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Библиотека не загружена", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Файл exercises.json не найден в assets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf<String?>(null) }
    var selectedEquipment by remember { mutableStateOf<String?>(null) }
    var selectedType by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf("AZ") }
    var expanded by remember { mutableStateOf<String?>(null) }

    val allMuscles = remember(all) {
        all.values.flatMap { it.primaryMuscles }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val allEquipment = remember(all) {
        all.values.map { it.equipment }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    val list = remember(query, selectedMuscle, selectedEquipment, selectedType, sortMode, all) {
        all.values
            .filter { info ->
                query.isBlank() ||
                    info.name.contains(query, ignoreCase = true) ||
                    (info.nameRu?.contains(query, ignoreCase = true) == true)
            }
            .filter { info ->
                selectedMuscle == null || info.primaryMuscles.any {
                    it.equals(selectedMuscle, ignoreCase = true)
                }
            }
            .filter { info ->
                selectedEquipment == null ||
                    info.equipment.equals(selectedEquipment, ignoreCase = true)
            }
            .filter { info ->
                when (selectedType) {
                    "COMPOUND" -> info.compound
                    "ISOLATION" -> !info.compound
                    else -> true
                }
            }
            .let { filtered ->
                when (sortMode) {
                    "AZ" -> filtered.sortedBy { (it.nameRu ?: it.name).lowercase() }
                    "ZA" -> filtered.sortedByDescending { (it.nameRu ?: it.name).lowercase() }
                    else -> filtered.sortedBy { it.name.lowercase() }
                }
            }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Поиск упражнения") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(6.dp))

        // Счётчик + сброс
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Найдено: ${list.size} из ${all.size}",
                style = MaterialTheme.typography.bodySmall
            )
            if (query.isNotBlank() || selectedMuscle != null ||
                selectedEquipment != null || selectedType != "ALL"
            ) {
                TextButton(onClick = {
                    query = ""
                    selectedMuscle = null
                    selectedEquipment = null
                    selectedType = "ALL"
                }) { Text("Сбросить") }
            }
        }

        // Фильтр по мышцам
        if (allMuscles.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedMuscle == null,
                        onClick = { selectedMuscle = null },
                        label = { Text("Все мышцы", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                items(allMuscles) { muscle ->
                    FilterChip(
                        selected = selectedMuscle == muscle,
                        onClick = {
                            selectedMuscle = if (selectedMuscle == muscle) null else muscle
                        },
                        label = {
                            Text(muscleLabel(muscle), style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }
            }
        }

        // Фильтр по инвентарю
        if (allEquipment.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedEquipment == null,
                        onClick = { selectedEquipment = null },
                        label = { Text("Всё оборуд.", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                items(allEquipment) { eq ->
                    FilterChip(
                        selected = selectedEquipment == eq,
                        onClick = {
                            selectedEquipment = if (selectedEquipment == eq) null else eq
                        },
                        label = {
                            Text(equipmentLabel(eq), style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }
            }
        }

        // Фильтр по типу
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedType == "ALL",
                    onClick = { selectedType = "ALL" },
                    label = { Text("Все", style = MaterialTheme.typography.labelSmall) }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == "COMPOUND",
                    onClick = { selectedType = "COMPOUND" },
                    label = { Text("Базовые", style = MaterialTheme.typography.labelSmall) }
                )
            }
            item {
                FilterChip(
                    selected = selectedType == "ISOLATION",
                    onClick = { selectedType = "ISOLATION" },
                    label = { Text("Изоляция", style = MaterialTheme.typography.labelSmall) }
                )
            }
            item {
                FilterChip(
                    selected = sortMode == "AZ",
                    onClick = { sortMode = "AZ" },
                    label = { Text("А→Я", style = MaterialTheme.typography.labelSmall) }
                )
            }
            item {
                FilterChip(
                    selected = sortMode == "ZA",
                    onClick = { sortMode = "ZA" },
                    label = { Text("Я→А", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (list.isEmpty()) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Ничего не найдено. Попробуй изменить фильтры.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { info ->
                    ExerciseInfoCard(
                        info = info,
                        isExpanded = expanded == info.name
                    ) {
                        expanded = if (expanded == info.name) null else info.name
                    }
                }
            }
        }
    }
}

@Composable
fun ExerciseInfoCard(info: ExerciseInfo, isExpanded: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExerciseImage(exerciseName = info.name, size = 72)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        info.nameRu ?: info.name,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    MuscleIconsRow(muscles = info.primaryMuscles)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Мышцы: ${info.primaryMuscles.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (info.equipment.isNotBlank()) {
                        Text(
                            "Оборудование: ${equipmentLabel(info.equipment)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (isExpanded) {
                Text("Техника", fontWeight = FontWeight.Medium)
                if (info.technique.isBlank()) {
                    Text(
                        "Описание техники отсутствует",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(info.technique, style = MaterialTheme.typography.bodySmall)
                }
                if (info.commonMistakes.isNotEmpty()) {
                    Text("Типичные ошибки", fontWeight = FontWeight.Medium)
                    info.commonMistakes.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (info.alternatives.isNotEmpty()) {
                    Text(
                        "Альтернативы: ${info.alternatives.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun muscleLabel(english: String): String = when (english.lowercase()) {
    "chest" -> "Грудь"
    "back" -> "Спина"
    "lats" -> "Широчайшие"
    "shoulders" -> "Плечи"
    "biceps" -> "Бицепс"
    "triceps" -> "Трицепс"
    "quadriceps" -> "Квадрицепс"
    "hamstrings" -> "Бицепс бедра"
    "glutes" -> "Ягодицы"
    "calves" -> "Голень"
    "abs" -> "Пресс"
    "core" -> "Кор"
    "forearms" -> "Предплечье"
    "traps" -> "Трапеции"
    "trapezius" -> "Трапеции"
    "lower back" -> "Поясница"
    "upper back" -> "Верх спины"
    "neck" -> "Шея"
    "obliques" -> "Косые"
    "adductors" -> "Приводящие"
    "abductors" -> "Отводящие"
    "cardiovascular system" -> "Кардио"
    "serratus anterior" -> "Передняя зубчатая"
    "rotator cuff" -> "Вращающая манжета"
    else -> english.replaceFirstChar { it.uppercase() }
}

private fun equipmentLabel(english: String): String = when (english.lowercase()) {
    "barbell" -> "Штанга"
    "dumbbell" -> "Гантели"
    "body weight" -> "Своё тело"
    "cable" -> "Блок"
    "machine" -> "Тренажёр"
    "kettlebell" -> "Гиря"
    "band" -> "Резинка"
    "resistance band" -> "Резинка"
    "ez barbell" -> "EZ-гриф"
    "smith machine" -> "Смит"
    "sled machine" -> "Гакк"
    "stability ball" -> "Фитбол"
    "bosu ball" -> "Босу"
    "medicine ball" -> "Медбол"
    "battle rope" -> "Канаты"
    "trap bar" -> "Трап-гриф"
    "trx" -> "TRX"
    "suspension" -> "TRX"
    "weighted" -> "С отягощением"
    "assisted" -> "С поддержкой"
    "roller" -> "Роллер"
    "wheel roller" -> "Роллер"
    "upper body ergometer" -> "Ручной велотренажёр"
    "elliptical machine" -> "Орбитрек"
    "stepmill machine" -> "Степпер"
    "skierg machine" -> "SkiErg"
    "stationary bike" -> "Велотренажёр"
    "rowing machine" -> "Гребной тренажёр"
    "hammer" -> "Молот"
    "tire" -> "Шина"
    "body weight+band" -> "Тело + резинка"
    else -> english.replaceFirstChar { it.uppercase() }
}
