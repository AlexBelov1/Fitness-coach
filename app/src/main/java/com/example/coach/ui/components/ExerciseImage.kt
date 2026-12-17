package com.example.coach.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import com.example.coach.data.AssetMaps

/** Картинка упражнения из assets (start-кадр). */
@Composable
fun ExerciseImage(
    exerciseName: String,
    modifier: Modifier = Modifier,
    size: Int = 80
) {
    val context = LocalContext.current
    val imagePath = remember(exerciseName) {
        AssetMaps.findExerciseImagePath(context, exerciseName)
    }

    if (imagePath != null) {
        SubcomposeAsyncImage(
            model = imagePath,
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

/** Ряд иконок мышц (маленькие иконки для карточки упражнения). */
@Composable
fun MuscleIconsRow(
    muscles: List<String>,
    modifier: Modifier = Modifier,
    iconSize: Int = 22
) {
    val context = LocalContext.current
    val paths = remember(muscles) {
        muscles.mapNotNull { AssetMaps.findMuscleIconPath(context, it) }
    }
    if (paths.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        paths.forEach { path ->
            SubcomposeAsyncImage(
                model = path,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(iconSize.dp),
                error = { }
            )
        }
    }
}

/** Иконка инвентаря для строки в списке оборудования. */
@Composable
fun EquipmentIcon(
    flagName: String,
    modifier: Modifier = Modifier,
    size: Int = 24
) {
    val context = LocalContext.current
    val path = remember(flagName) {
        AssetMaps.findEquipmentIconPath(context, flagName)
    }
    if (path != null) {
        SubcomposeAsyncImage(
            model = path,
            contentDescription = flagName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size.dp),
            error = { }
        )
    }
}
