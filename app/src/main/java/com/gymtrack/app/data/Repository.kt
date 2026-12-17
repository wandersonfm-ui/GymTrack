package com.gymtrack.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.util.UUID

class Repository(context: Context, prefsName: String = "gymtrack") {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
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

    /** Chamado a cada alteração feita no aparelho (usado pela sincronização com a nuvem). */
    var onLocalChange: (() -> Unit)? = null

    fun encode(store: Store): String = json.encodeToString(Store.serializer(), store)
    fun decode(raw: String): Store? = runCatching { json.decodeFromString<Store>(raw) }.getOrNull()?.takeIf { it.users.isNotEmpty() }

    private fun set(new: Store) {
        val fixed = if (new.users.none { it.id == new.activeId }) new.copy(activeId = new.users.first().id) else new
        _store.value = fixed
        _data.value = fixed.active
        prefs.edit().putString("store", encode(fixed)).apply()
    }

    fun updateStore(transform: (Store) -> Store) {
        val before = _store.value
        set(transform(before))
        if (_store.value != before) onLocalChange?.invoke()
    }

    /** Substitui os dados pelos que vieram da nuvem (sem disparar novo envio). */
    fun applyRemote(store: Store) = set(store)

    /** Altera apenas o perfil ativo. */
    fun update(transform: (AppData) -> AppData) = updateStore { s ->
        s.copy(users = s.users.map { if (it.id == s.activeId) transform(it) else it })
    }
}
