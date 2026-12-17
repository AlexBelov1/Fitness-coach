plugins {
    id("com.android.application") version "8.2.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
    id("com.google.devtools.ksp") version "1.9.22-1.0.17" apply false
}
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun ExerciseImage(
    exerciseName: String,
    modifier: Modifier = Modifier
) {
    val slug = ExerciseImageMap.imageName(exerciseName)
    val model = if (slug != null) {
        "file:///android_asset/images/flat/${slug}-start.webp"
    } else {
        null
    }

    if (model != null) {
        AsyncImage(
            model = model,
            contentDescription = exerciseName,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(120.dp)
        )
    } else {
        // Заглушка, если картинки нет
        // можно показать иконку или просто пустое место
    }
}
