package com.shdbuilds.app.data

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private val file = AtomicFile(File(app.filesDir, "store.json"))
    val imageDir = File(app.filesDir, "images").apply { mkdirs() }
    private val _store = MutableStateFlow(load())
    val store: StateFlow<Store> = _store

    init {
        if (Catalog.weapons.isEmpty()) Catalog.load(app.assets.open("catalog.json").bufferedReader().use { it.readText() })
        if (Catalog.featured.isEmpty()) Catalog.loadFeatured(app.assets.open("featured_builds.json").bufferedReader().use { it.readText() })
        // Remove fotos que nenhum item usa mais.
        val used = _store.value.images.values.toSet()
        imageDir.listFiles()?.filter { it.name !in used }?.forEach { it.delete() }
        viewModelScope.launch(Dispatchers.IO) { _store.drop(1).collectLatest { write(it) } }
    }

    private fun load(): Store {
        if (!file.baseFile.exists()) return Store()
        return try {
            json.decodeFromString<Store>(file.readFully().decodeToString())
        } catch (e: Exception) {
            Log.e("SHDBuilds", "Dados ilegíveis; cópia mantida em store.bad.json", e)
            file.baseFile.copyTo(File(file.baseFile.parentFile, "store.bad.json"), overwrite = true)
            Store()
        }
    }

    @Synchronized private fun write(s: Store) {
        val out = file.startWrite()
        try { out.write(json.encodeToString(s).encodeToByteArray()); file.finishWrite(out) }
        catch (e: Exception) { file.failWrite(out); Log.e("SHDBuilds", "Falha ao salvar", e) }
    }

    /** Chamado quando o app sai da tela: garante que a última edição foi gravada. */
    fun flush() = write(_store.value)

    // Perfis
    fun addProfile(name: String, platform: String, level: Int) {
        val p = Profile(name = name.trim(), platform = platform, shd = ShdWatch(level, if (level >= 1000) Watch.allMaxed else emptyMap()))
        _store.update { it.copy(profiles = it.profiles + p, activeId = p.id) }
    }
    fun selectProfile(id: String) = _store.update { it.copy(activeId = id) }
    fun updateProfile(id: String, f: (Profile) -> Profile) =
        _store.update { s -> s.copy(profiles = s.profiles.map { if (it.id == id) f(it) else it }) }
    fun deleteProfile(id: String) = _store.update { s ->
        val rest = s.profiles.filter { it.id != id }
        s.copy(profiles = rest, activeId = if (s.activeId == id) rest.firstOrNull()?.id.orEmpty() else s.activeId)
    }

    // Builds do perfil ativo
    private fun editBuilds(f: (List<Build>) -> List<Build>) {
        _store.value.active?.let { a -> updateProfile(a.id) { it.copy(builds = f(it.builds)) } }
    }
    fun addBuild(name: String, role: Role): String {
        val b = Build(name = name.trim(), role = role, updatedAt = System.currentTimeMillis())
        editBuilds { it + b }
        return b.id
    }
    fun updateBuild(id: String, f: (Build) -> Build) =
        editBuilds { l -> l.map { if (it.id == id) f(it).copy(updatedAt = System.currentTimeMillis()) else it } }
    fun duplicateBuild(id: String) = editBuilds { l ->
        val b = l.find { it.id == id } ?: return@editBuilds l
        l + b.copy(id = newId(), name = b.name + " (cópia)", favorite = false, updatedAt = System.currentTimeMillis())
    }
    fun deleteBuild(id: String) = editBuilds { l -> l.filter { it.id != id } }

    /** Copia uma build pronta para o perfil ativo, já editável. */
    fun useFeatured(f: Featured): String {
        val b = f.build.copy(id = newId(), sourceName = "${f.source} · ${f.author}", sourceUrl = f.url, updatedAt = System.currentTimeMillis())
        editBuilds { it + b }
        return b.id
    }

    /** Copia a foto para o app (reduzida); devolve false se o arquivo não for uma imagem legível. */
    suspend fun setImage(item: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val app = getApplication<Application>()
            val bmp = if (android.os.Build.VERSION.SDK_INT >= 28)
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, uri)) { d, info, _ ->
                    val k = maxOf(info.size.width, info.size.height) / 1000f
                    if (k > 1) d.setTargetSize((info.size.width / k).toInt().coerceAtLeast(1), (info.size.height / k).toInt().coerceAtLeast(1))
                    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            else app.contentResolver.openInputStream(uri).use { android.graphics.BitmapFactory.decodeStream(it) } ?: return@withContext false
            val name = newId() + ".png"
            File(imageDir, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            _store.value.images[item]?.let { File(imageDir, it).delete() }
            _store.update { it.copy(images = it.images + (item to name)) }
            true
        } catch (e: Exception) { Log.w("SHDBuilds", "Imagem inválida", e); false }
    }
    fun clearImage(item: String) {
        _store.value.images[item]?.let { File(imageDir, it).delete() }
        _store.update { it.copy(images = it.images - item) }
    }
}
