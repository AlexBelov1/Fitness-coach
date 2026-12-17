package com.example.coach.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.coach.data.ExerciseImageMap

@Composable
fun ExerciseImage(
    exerciseName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imagePath = remember(exerciseName) {
        ExerciseImageMap.findImagePath(context, exerciseName)
    }

    if (imagePath != null) {
        AsyncImage(
            model = imagePath,
            contentDescription = exerciseName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(120.dp)
        )
    } else {
        // Заглушка, если картинки нет
        Text("🏋️", modifier = modifier)
    }
}
