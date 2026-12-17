package com.gymtrack.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.util.UUID

class Repository(context: Context) {
    private val prefs = context.getSharedPreferences("gymtrack", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val exercises: List<Exercise> = context.assets.open("exercises.json").bufferedReader().use {
        json.decodeFromString<List<Exercise>>(it.readText())
    }
    private val byCode = exercises.associateBy { it.code }
    fun exercise(code: String): Exercise? = byCode[code]

    private val _store = MutableStateFlow(load())
    val store: StateFlow<Store> = _store.asStateFlow()
    private val _data = MutableStateFlow(_store.value.active)
    /** Dados do perfil ativo. */
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): Store {
        prefs.getString("store", null)?.let { raw ->
            runCatching { json.decodeFromString<Store>(raw) }.getOrNull()?.let { if (it.users.isNotEmpty()) return it }
        }
        // Migração da versão 1 (um único perfil salvo em "data")
        val legacy = prefs.getString("data", null)?.let { runCatching { json.decodeFromString<AppData>(it) }.getOrNull() }
        val first = (legacy ?: AppData()).copy(id = UUID.randomUUID().toString())
        return Store(users = listOf(first), activeId = first.id)
    }

    fun updateStore(transform: (Store) -> Store) {
        val new = transform(_store.value).let { s ->
            if (s.users.none { it.id == s.activeId }) s.copy(activeId = s.users.first().id) else s
        }
        _store.value = new
        _data.value = new.active
        prefs.edit().putString("store", json.encodeToString(Store.serializer(), new)).apply()
    }

    /** Altera apenas o perfil ativo. */
    fun update(transform: (AppData) -> AppData) = updateStore { s ->
        s.copy(users = s.users.map { if (it.id == s.activeId) transform(it) else it })
    }
}
