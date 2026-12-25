package com.example.coach.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.MediaResolver

@Composable
fun ExerciseImage(
    exerciseName: String,
    modifier: Modifier = Modifier,
    size: Int = 80
) {
    val info = remember(exerciseName) { ExerciseLibrary.info(exerciseName) }
    val gifModel = remember(info) { MediaResolver.resolveAssetPath(info?.gifUrl) }
    val imageModel = remember(info) { MediaResolver.resolveAssetPath(info?.imageUrl) }
    val model = gifModel ?: imageModel

    if (model != null) {
        SubcomposeAsyncImage(
            model = model,
            contentDescription = exerciseName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size.dp),
            loading = {
                Box(Modifier.size(size.dp), Alignment.Center) { Text("⏳") }
            },
            error = {
                Box(Modifier.size(size.dp), Alignment.Center) {
                    Text("🏋️", style = MaterialTheme.typography.headlineMedium)
                }
            }
        )
    } else {
        Box(Modifier.size(size.dp), Alignment.Center) {
            Text("🏋️", style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
fun MuscleIconsRow(
    muscles: List<String>,
    modifier: Modifier = Modifier,
    iconSize: Int = 22
) {
    if (muscles.isEmpty()) return
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        muscles.take(3).forEach { muscle ->
            Surface(shape = RoundedCornerShape(4.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    text = muscle.take(12),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun EquipmentIcon(
    flagName: String,
    modifier: Modifier = Modifier,
    size: Int = 24
) {
    val emoji = equipmentEmoji(flagName)
    Box(
        modifier = modifier.size(size.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, style = MaterialTheme.typography.titleMedium)
    }
}

private fun equipmentEmoji(flagName: String): String = when {
    flagName.startsWith("injury_") -> when (flagName.removePrefix("injury_")) {
        "knee" -> "🦵"
        "shoulder" -> "💪"
        "back" -> "🔙"
        "elbow" -> "💪"
        else -> "⚠️"
    }
    flagName == "barbell" -> "🏋️"
    flagName == "dumbbells" -> "💪"
    flagName == "kettlebell" -> "🔔"
    flagName == "weightPlates" -> "🟠"
    flagName == "ezBar" -> "〰️"
    flagName == "bench" -> "🛋️"
    flagName == "squatRack" -> "🏗️"
    flagName == "pullupBar" -> "🎯"
    flagName == "dipBar" -> "🤸"
    flagName == "cableMachine" -> "🪢"
    flagName == "latPulldown" -> "⬇️"
    flagName == "legPress" -> "🦵"
    flagName == "smithMachine" -> "🔧"
    flagName == "hackSquat" -> "🦿"
    flagName == "cardioMachine" -> "🏃"
    flagName == "resistanceBands" -> "🎗️"
    flagName == "mat" -> "🟩"
    flagName == "foamRoller" -> "📜"
    flagName == "medicineBall" -> "⚽"
    flagName == "battleRopes" -> "🪢"
    flagName == "plyoBox" -> "📦"
    flagName == "weightVest" -> "🦺"
    flagName == "trx" -> "🎪"
    else -> "🏋️"
}
