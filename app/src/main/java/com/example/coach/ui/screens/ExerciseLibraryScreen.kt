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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
    var query by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<String?>(null) }

    val list = remember(query) {
        ExerciseLibrary.all.values
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            .sortedBy { it.name }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Поиск упражнения") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(Modifier.height(8.dp))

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
                    Text(info.name, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    MuscleIconsRow(muscles = info.primaryMuscles)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Мышцы: ${info.primaryMuscles.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            if (isExpanded) {
                Text("Техника", fontWeight = FontWeight.Medium)
                Text(info.technique, style = MaterialTheme.typography.bodySmall)
                Text("Типичные ошибки", fontWeight = FontWeight.Medium)
                info.commonMistakes.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Альтернативы: ${info.alternatives.joinToString()}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
