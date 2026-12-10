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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.db.ProfileEntity
import com.example.coach.service.ReminderScheduler
import com.example.coach.ui.screens.*
import kotlinx.coroutines.launch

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

private data class DrawerItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(vm: CoachViewModel, profile: ProfileEntity) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var currentScreen by remember { mutableIntStateOf(0) }

    val items = remember {
        listOf(
            DrawerItem("Тренер", Icons.Default.Home),
            DrawerItem("Прогресс", Icons.Default.Timeline),
            DrawerItem("Питание", Icons.Default.Restaurant), // Новая вкладка
            DrawerItem("Календарь", Icons.Default.DateRange),
            DrawerItem("Библиотека", Icons.Default.MenuBook),
            DrawerItem("Ещё", Icons.Default.Settings)
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text(
                    "Тренер",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(16.dp)
                )
                Divider()
                Spacer(Modifier.height(8.dp))
                items.forEachIndexed { index, item ->
                    NavigationDrawerItem(
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.title) },
                        selected = currentScreen == index,
                        onClick = {
                            currentScreen = index
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(items[currentScreen].title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Меню")
                        }
                    }
                )
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (currentScreen) {
                    0 -> TrainerScreen(vm, profile)
                    1 -> ProgressScreen(vm, profile)
                    2 -> NutritionScreen(vm, profile) // Новый экран
                    3 -> CalendarScreen(vm)
                    4 -> ExerciseLibraryScreen()
                    else -> MoreScreen(vm, profile)
                }
            }
        }
    }
}
