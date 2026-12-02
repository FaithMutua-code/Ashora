package com.timer.ashora.ui.navigation

import com.timer.ashora.ui.components.AshoraIcons
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.timer.ashora.AppContainer
import com.timer.ashora.timer.TimerEvent
import com.timer.ashora.ui.screens.AsherRoomScreen
import com.timer.ashora.ui.screens.HomeScreen
import com.timer.ashora.ui.screens.ProgressScreen
import com.timer.ashora.ui.screens.SettingsScreen
import com.timer.ashora.ui.screens.TaskEditorScreen
import com.timer.ashora.ui.screens.TasksScreen
import com.timer.ashora.ui.screens.TimerScreen

object Routes {
    const val HOME = "home"
    const val TIMER = "timer"
    const val ASHER = "asher"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val TASKS = "tasks"
    const val TASK_EDITOR = "task_editor?taskId={taskId}"
    fun taskEditor(id: Long? = null) = "task_editor?taskId=${id ?: -1L}"
}

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.HOME, "Home", Icons.Filled.Home),
    BottomDestination(Routes.TIMER, "Timer", AshoraIcons.Timer),
    BottomDestination(Routes.ASHER, "Asher", AshoraIcons.Paw),
    BottomDestination(Routes.PROGRESS, "Progress", AshoraIcons.Insights),
    BottomDestination(Routes.SETTINGS, "Settings", Icons.Filled.Settings),
)

@Composable
fun AshoraApp(container: AppContainer) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        container.timer.events.collect { event ->
            val message = when (event) {
                is TimerEvent.FocusCompleted ->
                    "Lovely focus! +${event.points} paw points \uD83D\uDC3E"

                is TimerEvent.BreakStarted ->
                    if (event.longBreak) {
                        "Long break \u2014 ${event.minutes} minutes. Stretch your paws."
                    } else {
                        "Break time \u2014 ${event.minutes} minutes."
                    }

                TimerEvent.BreakCompleted -> "Break finished. Asher is ready when you are."
                is TimerEvent.SessionEnded ->
                    if (event.partialMinutes > 0) {
                        "Session saved \u2014 ${event.partialMinutes} minutes."
                    } else {
                        "Session ended."
                    }
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomDestinations.map { it.route }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                AshoraBottomBar(
                    navController = navController,
                    currentRoute = currentRoute,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    container = container,
                    onAddTask = { navController.navigate(Routes.taskEditor()) },
                    onOpenTasks = { navController.navigate(Routes.TASKS) },
                    onOpenAsher = { navController.navigate(Routes.ASHER) },
                    onOpenTimer = { navController.navigate(Routes.TIMER) },
                    onOpenProgress = { navController.navigate(Routes.PROGRESS) },
                    onEditTask = { id -> navController.navigate(Routes.taskEditor(id)) },
                )
            }
            composable(Routes.TIMER) {
                TimerScreen(
                    container = container,
                    onOpenTasks = { navController.navigate(Routes.TASKS) },
                )
            }
            composable(Routes.ASHER) {
                AsherRoomScreen(container = container)
            }
            composable(Routes.PROGRESS) {
                ProgressScreen(container = container)
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(container = container)
            }
            composable(Routes.TASKS) {
                TasksScreen(
                    container = container,
                    onAddTask = { navController.navigate(Routes.taskEditor()) },
                    onEditTask = { id -> navController.navigate(Routes.taskEditor(id)) },
                    onOpenTimer = { navController.navigate(Routes.TIMER) },
                )
            }
            composable(
                route = Routes.TASK_EDITOR,
                arguments = listOf(
                    navArgument("taskId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) { entry ->
                val rawId = entry.arguments?.getLong("taskId") ?: -1L
                TaskEditorScreen(
                    container = container,
                    taskId = rawId.takeIf { it > 0L },
                    onClose = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun AshoraBottomBar(
    navController: NavHostController,
    currentRoute: String?,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        bottomDestinations.forEach { destination ->
            val selected = currentRoute == destination.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = destination.label,
                    )
                },
                label = { Text(destination.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
