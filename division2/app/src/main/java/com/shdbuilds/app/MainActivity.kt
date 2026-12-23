package com.shdbuilds.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

@androidx.compose.runtime.Composable
private fun App(vm: AppViewModel, store: Store) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val profile = store.active ?: return
    NavHost(nav, "builds") {
        composable("builds") {
            BuildsScreen(vm, profile, store, { nav.navigate("build/$it") }, { nav.navigate("profiles") }, { nav.navigate("sets") })
        }
        composable("profiles") { ProfilesScreen(vm, store, back) { nav.navigate("watch") } }
        composable("watch") { ProfileWatchScreen(vm, profile, back) }
        composable("sets") { SetsScreen(vm, store, back) }
        composable("build/{id}") { e ->
            profile.builds.find { it.id == e.arguments?.getString("id") }?.let { b ->
                BuildScreen(vm, profile, store, b, back) { nav.navigate("build/${b.id}/$it") }
            }
        }
        composable("build/{id}/weapon/{slot}") { e ->
            val slot = WeaponSlot.valueOf(e.arguments!!.getString("slot")!!)
            profile.builds.find { it.id == e.arguments?.getString("id") }?.let { WeaponScreen(vm, it, slot, back) }
        }
        composable("build/{id}/gear/{slot}") { e ->
            val slot = GearSlot.valueOf(e.arguments!!.getString("slot")!!)
            profile.builds.find { it.id == e.arguments?.getString("id") }?.let { GearScreen(vm, store, it, slot, back) }
        }
        composable("build/{id}/skill/{slot}") { e ->
            val slot = e.arguments!!.getString("slot")!!.toInt()
            profile.builds.find { it.id == e.arguments?.getString("id") }?.let { SkillScreen(vm, it, slot, back) }
        }
    }
}
