package com.daymark.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.daymark.app.alarm.AlarmScheduler
import com.daymark.app.data.backup.BackupManager
import com.daymark.app.ui.components.SettingsBottomSheet
import com.daymark.app.ui.components.openExactAlarmSettings
import com.daymark.app.ui.navigation.DayMarkTab
import com.daymark.app.ui.screens.goals.GoalsScreen
import com.daymark.app.ui.screens.goals.GoalsViewModel
import com.daymark.app.ui.screens.marks.MarksScreen
import com.daymark.app.ui.screens.marks.MarksViewModel
import com.daymark.app.ui.screens.templates.TemplatesScreen
import com.daymark.app.ui.screens.templates.TemplatesViewModel
import com.daymark.app.ui.screens.today.TodayScreen
import com.daymark.app.ui.screens.today.TodayViewModel
import com.daymark.app.ui.theme.DayMarkTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* Handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        val startTab = when (intent?.getStringExtra("open_tab")) {
            DayMarkTab.MARKS.route -> DayMarkTab.MARKS.route
            else -> DayMarkTab.TODAY.route
        }

        val container = (application as DayMarkApplication).container

        setContent {
            val isDarkMode by container.themePreferences.isDarkMode.collectAsStateWithLifecycle()

            DayMarkTheme(darkTheme = isDarkMode) {
                DayMarkAppRoot(
                    startDestination = startTab,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { container.themePreferences.setDarkMode(it) },
                    alarmScheduler = container.alarmScheduler,
                    backupManager = container.backupManager,
                    onBackupRestored = {
                        container.repository.ensureTodayTasksExist()
                        container.repository.rescheduleTodayAlarms()
                    },
                    todayViewModelFactory = TodayViewModel.factory(container.repository),
                    templatesViewModelFactory = TemplatesViewModel.factory(container.repository),
                    goalsViewModelFactory = GoalsViewModel.factory(container.repository),
                    marksViewModelFactory = MarksViewModel.factory(container.repository)
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
private fun DayMarkAppRoot(
    startDestination: String,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    alarmScheduler: AlarmScheduler,
    backupManager: BackupManager,
    onBackupRestored: suspend () -> Unit,
    todayViewModelFactory: ViewModelProvider.Factory,
    templatesViewModelFactory: ViewModelProvider.Factory,
    goalsViewModelFactory: ViewModelProvider.Factory,
    marksViewModelFactory: ViewModelProvider.Factory
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colors = MaterialTheme.colorScheme

    var showSettings by remember { mutableStateOf(false) }
    var canScheduleExactAlarms by remember {
        mutableStateOf(alarmScheduler.canScheduleExactAlarms())
    }

    // Re-check exact-alarm permission whenever the user returns from System Settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Box(modifier = Modifier.navigationBarsPadding()) {
                HorizontalDivider(thickness = 1.dp, color = colors.outline)
                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = 0.dp
                ) {
                    DayMarkTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary,
                                indicatorColor = colors.primaryContainer,
                                unselectedIconColor = colors.onSurfaceVariant,
                                unselectedTextColor = colors.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(DayMarkTab.TODAY.route) {
                val viewModel: TodayViewModel = viewModel(factory = todayViewModelFactory)
                TodayScreen(
                    viewModel = viewModel,
                    canScheduleExactAlarms = canScheduleExactAlarms,
                    onEnableExactAlarms = { openExactAlarmSettings(context) },
                    onOpenSettings = { showSettings = true }
                )
            }

            composable(DayMarkTab.TEMPLATES.route) {
                val viewModel: TemplatesViewModel = viewModel(factory = templatesViewModelFactory)
                TemplatesScreen(viewModel = viewModel)
            }

            composable(DayMarkTab.GOALS.route) {
                val viewModel: GoalsViewModel = viewModel(factory = goalsViewModelFactory)
                GoalsScreen(viewModel = viewModel)
            }

            composable(DayMarkTab.MARKS.route) {
                val viewModel: MarksViewModel = viewModel(factory = marksViewModelFactory)
                MarksScreen(viewModel = viewModel)
            }
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            isDarkMode = isDarkMode,
            canScheduleExactAlarms = canScheduleExactAlarms,
            backupManager = backupManager,
            onToggleDarkMode = onToggleDarkMode,
            onBackupRestored = onBackupRestored,
            onDismiss = { showSettings = false }
        )
    }
}
