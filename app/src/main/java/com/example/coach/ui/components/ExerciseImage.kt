package com.example.coach.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
    val gifModel = remember(info) {
        MediaResolver.resolveAssetPath(info?.gifUrl)
    }
    val imageModel = remember(info) {
        MediaResolver.resolveAssetPath(info?.imageUrl)
    }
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

// MuscleIconsRow и EquipmentIcon можно оставить как есть, но они больше не нужны,
// если ты не используешь отдельные иконки мышц/инвентаря.
