package com.example.coach.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.ProfileEntity
import com.example.coach.service.ReminderScheduler
import com.example.coach.ui.screens.CalendarScreen
import com.example.coach.ui.screens.ExerciseLibraryScreen
import com.example.coach.ui.screens.MoreScreen
import com.example.coach.ui.screens.OnboardingScreen
import com.example.coach.ui.screens.ProgressScreen
import com.example.coach.ui.screens.TrainerScreen

class MainActivity : ComponentActivity() {

    private val vm: CoachViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.createChannel(this)
        setContent {
            MaterialTheme {
                val profile by vm.profile.collectAsStateWithLifecycle()

                val notifLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                val p = profile
                if (p == null || !p.onboarded) {
                    OnboardingScreen(vm, p)
                } else {
                    AppShell(vm, p)
                }
            }
        }
    }
}

private data class TabItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun AppShell(vm: CoachViewModel, profile: ProfileEntity) {
    var tab by remember { mutableIntStateOf(0) }

    val items = remember {
        listOf(
            TabItem("Тренер", Icons.Default.Home),
            TabItem("Прогресс", Icons.Default.Timeline),
            TabItem("Календарь", Icons.Default.DateRange),
            TabItem("База", Icons.Default.MenuBook),
            TabItem("Ещё", Icons.Default.Settings)
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        alwaysShowLabel = false
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> TrainerScreen(vm, profile)
                1 -> ProgressScreen(vm, profile)
                2 -> CalendarScreen(vm)
                3 -> ExerciseLibraryScreen()
                else -> MoreScreen(vm, profile)
            }
        }
    }
}
