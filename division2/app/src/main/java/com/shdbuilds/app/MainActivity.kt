package com.shdbuilds.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.*
import com.shdbuilds.app.data.*
import com.shdbuilds.app.ui.*
import java.io.File

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onStop() { super.onStop(); vm.flush() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val store by vm.store.collectAsStateWithLifecycle()
            ShdTheme {
                CompositionLocalProvider(LocalImages provides { n -> store.images[n]?.let { File(vm.imageDir, it) } }) {
                    if (store.active == null) ProfileForm("Criar perfil", null, null) { n, p, l -> vm.addProfile(n, p, l) }
                    else App(vm, store)
                }
            }
        }
    }
}

@Composable
private fun App(vm: AppViewModel, store: Store) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val go: (String) -> Unit = { nav.navigate(it) }
    val tab: (HomeTab) -> Unit = { t -> nav.navigate(t.route) { popUpTo(HomeTab.HOME.route) { saveState = true }; launchSingleTop = true; restoreState = true } }
    val profile = store.active ?: return
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    // A aba acesa é a última visitada; editores e formulários escondem a barra.
    var current by rememberSaveable { mutableStateOf(HomeTab.HOME.route) }
    LaunchedEffect(route) { if (HomeTab.entries.any { it.route == route }) current = route!! }
    val form = route != null && (route == "new" || route == "profiles" || route == "watch" || route.startsWith("build/{id}/"))
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { Box(Modifier.fillMaxSize().background(Bg)) {
        NavHost(nav, HomeTab.HOME.route) {
            composable("home") { HomeScreen(profile, go, tab) }
            composable("database") { DatabaseScreen(go) }
            composable("builds") { BuildsScreen(profile, go) }
            composable("intel") { IntelScreen() }
            composable("more") { MoreScreen(profile, go) }
            composable("mine") { MineScreen(vm, profile, back, go) }
            composable("new") { NewBuildScreen(back) { n, r -> val id = vm.addBuild(n, r); nav.navigate("build/$id") { popUpTo("new") { inclusive = true } } } }
            composable("item/{kind}/{key}") { e -> ItemScreen(DbKind.valueOf(e.arg("kind")), e.arg("key"), back, go) }
            composable("featured/{id}") { e ->
                Catalog.featured.find { it.build.id == e.arg("id") }?.let { f -> BuildScreen(f.build, profile.shd, f, null, back) { go("build/${vm.useFeatured(f)}") } }
            }
            composable("profiles") { ProfilesScreen(vm, store, back) { go("watch") } }
            composable("watch") { ProfileWatchScreen(vm, profile, back) }
            composable("build/{id}") { e ->
                profile.builds.find { it.id == e.arg("id") }?.let { b -> BuildScreen(b, profile.shd, null, BuildEdit({ go("build/${b.id}/$it") }) { f -> vm.updateBuild(b.id, f) }, back) }
            }
            composable("build/{id}/weapon/{slot}") { e -> profile.builds.find { it.id == e.arg("id") }?.let { WeaponScreen(vm, it, WeaponSlot.valueOf(e.arg("slot")), back) } }
            composable("build/{id}/gear/{slot}") { e -> profile.builds.find { it.id == e.arg("id") }?.let { GearScreen(vm, it, GearSlot.valueOf(e.arg("slot")), back) } }
            composable("build/{id}/skill/{slot}") { e -> profile.builds.find { it.id == e.arg("id") }?.let { SkillScreen(vm, it, e.arg("slot").toInt(), back) } }
        }
        if (!form) NavPill(current, Modifier.align(Alignment.BottomCenter), tab)
    } }
}

private fun NavBackStackEntry.arg(name: String) = arguments!!.getString(name)!!
