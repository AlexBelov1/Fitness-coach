package com.example.coach.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Divider
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.ThemePrefs
import com.example.coach.data.db.ProfileEntity
import com.example.coach.service.ReminderScheduler
import com.example.coach.ui.screens.CalendarScreen
import com.example.coach.ui.screens.CheckInScreen
import com.example.coach.ui.screens.ExerciseLibraryScreen
import com.example.coach.ui.screens.MoreScreen
import com.example.coach.ui.screens.NutritionScreen
import com.example.coach.ui.screens.OnboardingScreen
import com.example.coach.ui.screens.ProfileScreen
import com.example.coach.ui.screens.ProgressScreen
import com.example.coach.ui.screens.TrainerScreen
import com.example.coach.util.CrashLogger
import com.example.coach.service.SmartReminderScheduler
import kotlinx.coroutines.launch
import java.util.Calendar

class MainActivity : ComponentActivity() {
    private val vm: CoachViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLogger.init(this)
        ExerciseLibrary.init(this)
        ReminderScheduler.createChannel(this)
        SmartReminderScheduler.createChannel(this)
        SmartReminderScheduler.schedule(this)
        setContent {
            val context = LocalContext.current
            var themeMode by remember { mutableStateOf(ThemePrefs.getMode(context)) }
            val darkTheme = when (themeMode) {
                ThemePrefs.MODE_LIGHT -> false
                ThemePrefs.MODE_DARK -> true
                else -> isSystemInDarkTheme()
            }

            MaterialTheme(
                colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()
            ) {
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
                if (p == null || !p.questionnaireCompleted) {
                    OnboardingScreen(vm, p)
                } else {
                    AppShellWithCheckIn(
                        vm = vm,
                        profile = p,
                        themeMode = themeMode,
                        onThemeModeChange = { newMode ->
                            ThemePrefs.setMode(context, newMode)
                            themeMode = newMode
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AppShellWithCheckIn(
    vm: CoachViewModel,
    profile: ProfileEntity,
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    var showCheckIn by remember { mutableStateOf<Boolean?>(null) }
    var existingReadiness by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val has = vm.hasCheckInToday()
        val inMorningWindow = hour in 5..14
        showCheckIn = !has && inMorningWindow
        if (has) {
            existingReadiness = vm.todayCheckIn()?.readiness
        }
    }

    when (showCheckIn) {
        null -> { }
        true -> {
            CheckInScreen(
                existingReadiness = existingReadiness,
                onDone = { showCheckIn = false },
                onSave = { sleep, quality, well, soreness, stress ->
                    vm.saveCheckIn(sleep, quality, well, soreness, stress)
                }
            )
        }
        else -> AppShell(vm, profile, themeMode, onThemeModeChange)
    }
}

private data class DrawerItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    vm: CoachViewModel,
    profile: ProfileEntity,
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var currentScreen by remember { mutableIntStateOf(0) }

    val items = remember {
        listOf(
            DrawerItem("Тренер", Icons.Default.Home),
            DrawerItem("Прогресс", Icons.Default.Timeline),
            DrawerItem("Питание", Icons.Default.Restaurant),
            DrawerItem("Календарь", Icons.Default.DateRange),
            DrawerItem("Библиотека", Icons.Default.MenuBook),
            DrawerItem("Профиль", Icons.Default.Person),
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
                    2 -> NutritionScreen(vm, profile)
                    3 -> CalendarScreen(vm)
                    4 -> ExerciseLibraryScreen()
                    5 -> ProfileScreen(vm)
                    else -> MoreScreen(
                        vm = vm,
                        profile = profile,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange
                    )
                }
            }
        }
    }
}
