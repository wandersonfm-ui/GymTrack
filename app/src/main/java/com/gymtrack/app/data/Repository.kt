package com.gymtrack.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.time.LocalDate

class Repository(context: Context) {
    private val prefs = context.getSharedPreferences("gymtrack", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val exercises: List<Exercise> = context.assets.open("exercises.json").bufferedReader().use {
        json.decodeFromString<List<Exercise>>(it.readText())
    }
    private val byCode = exercises.associateBy { it.code }
    fun exercise(code: String): Exercise? = byCode[code]

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): AppData = prefs.getString("data", null)?.let {
        runCatching { json.decodeFromString<AppData>(it) }.getOrNull()
    } ?: AppData()

    fun update(transform: (AppData) -> AppData) {
        val new = transform(_data.value)
        _data.value = new
        prefs.edit().putString("data", json.encodeToString(AppData.serializer(), new)).apply()
    }

    companion object {
        fun today(): LocalDate = LocalDate.now()
    }
}
