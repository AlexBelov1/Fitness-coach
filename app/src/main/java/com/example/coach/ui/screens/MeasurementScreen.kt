package com.example.coach.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.util.PhotoStorage
import java.io.File

@Composable
fun MeasurementScreen(
    onBack: () -> Unit,
    onSave: (MeasurementEntity) -> Unit
) {
    BackHandler { onBack() }

    var chest by rememberSaveable { mutableStateOf("") }
    var waist by rememberSaveable { mutableStateOf("") }
    var hip by rememberSaveable { mutableStateOf("") }
    var leftArm by rememberSaveable { mutableStateOf("") }
    var rightArm by rememberSaveable { mutableStateOf("") }
    var leftForearm by rememberSaveable { mutableStateOf("") }
    var rightForearm by rememberSaveable { mutableStateOf("") }
    var leftThigh by rememberSaveable { mutableStateOf("") }
    var rightThigh by rememberSaveable { mutableStateOf("") }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    val ctx = LocalContext.current

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraFilePath
        if (success && path != null) {
            val file = File(path)
            if (file.exists() && file.length() > 0) {
                photoPath = path
                Toast.makeText(ctx, "Фото сделано", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(ctx, "Файл пустой, попробуй ещё раз", Toast.LENGTH_LONG).show()
                runCatching { file.delete() }
            }
        } else {
            if (path != null) runCatching { File(path).delete() }
            Toast.makeText(ctx, "Съёмка отменена", Toast.LENGTH_SHORT).show()
        }
        pendingCameraFilePath = null
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val file = PhotoStorage.createPhotoFile(ctx)
            if (PhotoStorage.copyUriToFile(ctx, uri, file)) {
                photoPath = file.absolutePath
                Toast.makeText(ctx, "Фото выбрано", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(ctx, "Не удалось сохранить фото", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text(
                "Новый замер",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(chest, { chest = it }, label = { Text("Грудь, см") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(waist, { waist = it }, label = { Text("Талия, см") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(hip, { hip = it }, label = { Text("Бёдра (обхват), см") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Бицепс (обхват)", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(leftArm, { leftArm = it }, label = { Text("Лев.") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(rightArm, { rightArm = it }, label = { Text("Прав.") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Text("Предплечье", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(leftForearm, { leftForearm = it }, label = { Text("Лев.") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(rightForearm, { rightForearm = it }, label = { Text("Прав.") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Text("Бедро", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(leftThigh, { leftThigh = it }, label = { Text("Лев.") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(rightThigh, { rightThigh = it }, label = { Text("Прав.") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            Text("Фото", fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        val file = PhotoStorage.createPhotoFile(ctx)
                        pendingCameraFilePath = file.absolutePath
                        val uri = PhotoStorage.getUriForFile(ctx, file)
                        cameraLauncher.launch(uri)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (photoPath == null) "📷 Камера" else "📷 Переснять")
                }
                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("🖼 Галерея")
                }
            }

            photoPath?.let { path ->
                val bmp = remember(path) { PhotoStorage.decodeSampledBitmap(path, 800) }
                if (bmp != null) {
                    Text(
                        "Фото добавлено",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(180.dp)
                    )
                } else {
                    Text(
                        "Фото сохранено, но превью не показать",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    onSave(
                        MeasurementEntity(
                            date = System.currentTimeMillis(),
                            chestCm = chest.toDoubleOrNull(),
                            waistCm = waist.toDoubleOrNull(),
                            hipCm = hip.toDoubleOrNull(),
                            leftArmCm = leftArm.toDoubleOrNull(),
                            rightArmCm = rightArm.toDoubleOrNull(),
                            leftForearmCm = leftForearm.toDoubleOrNull(),
                            rightForearmCm = rightForearm.toDoubleOrNull(),
                            leftThighCm = leftThigh.toDoubleOrNull(),
                            rightThighCm = rightThigh.toDoubleOrNull(),
                            photoPath = photoPath
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить") }

            Spacer(Modifier.height(16.dp))
        }
    }
}
