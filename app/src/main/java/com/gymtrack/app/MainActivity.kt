package com.gymtrack.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import com.gymtrack.app.data.ThemeMode
import androidx.activity.viewModels
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.gymtrack.app.data.AppViewModel
import com.gymtrack.app.ui.components.dayFull
import com.gymtrack.app.ui.screens.*
import com.gymtrack.app.ui.theme.GymTrackTheme
import java.time.LocalDate

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab("home", "Início", Icons.Outlined.Home, Icons.Filled.Home),
    Tab("train", "Treinos", Icons.Outlined.SportsGymnastics, Icons.Filled.SportsGymnastics),
    Tab("sheets", "Fichas", Icons.Outlined.FitnessCenter, Icons.Filled.FitnessCenter),
    Tab("agenda", "Agenda", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    Tab("profile", "Perfil", Icons.Outlined.Person, Icons.Filled.Person),
)

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val store by vm.store.collectAsStateWithLifecycle()
            val dark = when (store.theme) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            // Ícones da barra de status acompanham o tema escolhido
            LaunchedEffect(dark) {
                val t = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t),
                )
            }
            GymTrackTheme(dark = dark) { App(vm) }
        }
    }
}

@Composable
private fun App(vm: AppViewModel) {
    val nav = rememberNavController()
    val data by vm.data.collectAsStateWithLifecycle()
    val store by vm.store.collectAsStateWithLifecycle()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var sheetDay by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }

    fun goTab(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    fun openSheet(day: Int) { sheetDay = day; goTab("sheets") }
    fun howTo(code: String) = nav.navigate("exercise/$code")

    // Primeiro login com dados na nuvem e no aparelho: perguntar qual manter
    vm.cloud?.let { cloud ->
        val cs by cloud.state.collectAsStateWithLifecycle()
        cs.conflict?.let { r ->
            com.gymtrack.app.ui.components.CloudConflictDialog(store, r, vm.repo.decode(r.store),
                onUseCloud = { cloud.resolveConflict(true) }, onUseDevice = { cloud.resolveConflict(false) })
        }
    }

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar {
                    tabs.forEach { t ->
                        val sel = route == t.route
                        NavigationBarItem(
                            selected = sel, onClick = { goTab(t.route) },
                            icon = { Icon(if (sel) t.selectedIcon else t.icon, t.label) },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(bottom = pad.calculateBottomPadding())
            .consumeWindowInsets(PaddingValues(bottom = pad.calculateBottomPadding()))) {
            composable("home") {
                HomeScreen(vm, data, ::howTo, ::openSheet, onOpenProfile = { goTab("profile") }, onOpenCatalog = { nav.navigate("catalog") }, store = store,
                    onOpenSettings = { nav.navigate("settings") },
                    onOpenTrain = { goTab("train") },
                    onOpenProgram = { nav.navigate("program/$it") }, onOpenWorkout = { nav.navigate("workout/$it") })
            }
            composable("sheets") {
                SheetsScreen(vm, data, sheetDay, onSelectDay = { sheetDay = it }, onAddExercise = { nav.navigate("picker/$it") }, onHowTo = ::howTo,
                    onOpenSettings = { nav.navigate("settings") }, onStartWorkout = { nav.navigate("workout/ficha:$it") })
            }
            composable("train") {
                TrainScreen(vm, data, onOpenProgram = { nav.navigate("program/$it") }, onOpenWorkout = { nav.navigate("workout/$it") },
                    onOpenCategory = { nav.navigate("category/$it") })
            }
            composable("program/{id}") { e ->
                ProgramScreen(vm, data, e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() },
                    onOpenWorkout = { nav.navigate("workout/$it") })
            }
            composable("category/{tag}") { e ->
                CategoryScreen(vm, data, e.arguments?.getString("tag").orEmpty(), onBack = { nav.popBackStack() },
                    onOpenWorkout = { nav.navigate("workout/$it") })
            }
            composable("workout/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                WorkoutScreen(vm, id, onBack = { nav.popBackStack() }, onStart = { nav.navigate("player/$id") }, onHowTo = ::howTo)
            }
            composable("player/{id}") { e ->
                PlayerScreen(vm, data, e.arguments?.getString("id").orEmpty(), onClose = {
                    nav.popBackStack()
                    // volta para onde o treino foi escolhido (plano, lista, ficha)
                    if (nav.currentBackStackEntry?.destination?.route == "workout/{id}") nav.popBackStack()
                })
            }
            composable("stats") { StatsScreen(vm, data, onBack = { nav.popBackStack() }) }
            composable("agenda") { AgendaScreen(vm, data, ::howTo, ::openSheet) }
            composable("profile") {
                ProfileScreen(vm, data, store, onOpenSettings = { nav.navigate("settings") },
                    onOpenProgress = { nav.navigate("progress") }, onNewProgress = { nav.navigate("progress/edit") },
                    onOpenStats = { nav.navigate("stats") })
            }
            composable("progress") {
                ProgressScreen(vm, data, onBack = { nav.popBackStack() },
                    onEdit = { id -> nav.navigate(if (id == null) "progress/edit" else "progress/edit?id=$id") })
            }
            composable("progress/edit?id={id}", arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null })) { e ->
                ProgressEditScreen(vm, data, e.arguments?.getString("id"), onDone = { nav.popBackStack() })
            }
            composable("settings") { SettingsScreen(vm, store, onBack = { nav.popBackStack() }) }
            composable("catalog") {
                ExercisePickerScreen("Catálogo de exercícios", vm.exercises, onBack = { nav.popBackStack() }, onInfo = { howTo(it.code) }, onPick = null)
            }
            composable("picker/{day}", arguments = listOf(navArgument("day") { type = NavType.IntType })) { e ->
                val day = e.arguments?.getInt("day") ?: 1
                var pending by remember { mutableStateOf<com.gymtrack.app.data.WorkoutItem?>(null) }
                ExercisePickerScreen(
                    "Adicionar em ${dayFull(day)}", vm.exercises, onBack = { nav.popBackStack() },
                    onInfo = { nav.navigate("exercise/${it.code}?day=$day") },
                    onPick = { pending = vm.newItem(it) },
                )
                pending?.let { item ->
                    ItemEditorDialog(vm.exercise(item.exerciseCode), item, onDismiss = { pending = null }) {
                        vm.upsertItem(day, it); pending = null; nav.popBackStack()
                    }
                }
            }
            composable(
                "exercise/{code}?day={day}",
                arguments = listOf(navArgument("code") { type = NavType.StringType }, navArgument("day") { type = NavType.IntType; defaultValue = 0 }),
            ) { e ->
                val ex = vm.exercise(e.arguments?.getString("code").orEmpty())
                val day = e.arguments?.getInt("day") ?: 0
                var pending by remember { mutableStateOf<com.gymtrack.app.data.WorkoutItem?>(null) }
                if (ex == null) { LaunchedEffect(Unit) { nav.popBackStack() }; return@composable }
                ExerciseDetailScreen(ex, onBack = { nav.popBackStack() }, onAdd = if (day > 0) ({ pending = vm.newItem(ex) }) else null)
                pending?.let { item ->
                    ItemEditorDialog(ex, item, onDismiss = { pending = null }) {
                        vm.upsertItem(day, it); pending = null
                        nav.popBackStack("sheets", inclusive = false)
                    }
                }
            }
        }
    }
}
