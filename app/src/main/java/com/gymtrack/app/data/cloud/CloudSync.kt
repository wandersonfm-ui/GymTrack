package com.gymtrack.app.data.cloud

import android.content.SharedPreferences
import com.gymtrack.app.data.PhotoStore
import com.gymtrack.app.data.Repository
import com.gymtrack.app.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Conteúdo salvo na nuvem: todos os perfis do app (JSON) + momento da última alteração. */
data class RemoteDoc(val store: String, val updatedAt: Long)

/** Onde os dados ficam online (Firestore no app; uma versão falsa nos testes). */
interface Remote {
    suspend fun get(uid: String): RemoteDoc?
    /** Retorna false se não deu para confirmar o envio agora (sem internet); o envio continua pendente. */
    suspend fun put(uid: String, doc: RemoteDoc): Boolean
    fun listen(uid: String, onChange: (RemoteDoc?) -> Unit): () -> Unit
    suspend fun getPhoto(uid: String, name: String): ByteArray?
    suspend fun putPhoto(uid: String, name: String, bytes: ByteArray)
    suspend fun deletePhoto(uid: String, name: String)
}

data class CloudUser(val uid: String, val name: String, val email: String, val photoUrl: String?)

enum class SyncStatus { SIGNED_OUT, SIGNING_IN, SYNCING, SYNCED, PENDING, ERROR }

data class SyncState(
    val user: CloudUser? = null,
    val status: SyncStatus = SyncStatus.SIGNED_OUT,
    val lastSync: Long? = null,
    val message: String? = null,
    /** Dados diferentes na nuvem e no aparelho no primeiro login: o usuário escolhe qual manter. */
    val conflict: RemoteDoc? = null,
)

/**
 * Sincroniza os dados do app com a nuvem.
 * - Cada alteração no aparelho é enviada (agrupada em ~1,5 s).
 * - Alterações feitas em outro aparelho chegam em tempo real e substituem as locais quando são mais novas.
 * - No primeiro login neste aparelho, se os dois lados tiverem dados, o usuário escolhe qual manter.
 * - As fotos de progresso vão em documentos separados; só as que ainda não estão na nuvem são enviadas.
 */
class CloudSync(
    private val repo: Repository,
    private val photos: PhotoStore,
    private val remote: Remote,
    private val prefs: SharedPreferences,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val debounceMs: Long = 1500,
) {
    private val _state = MutableStateFlow(SyncState())
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private var uid: String? = null
    private var unlisten: (() -> Unit)? = null
    private var pushJob: Job? = null
    private val mutex = Mutex()

    private var localUpdatedAt: Long
        get() = prefs.getLong("localUpdatedAt", 0)
        set(v) = prefs.edit().putLong("localUpdatedAt", v).apply()
    private var lastSyncedAt: Long
        get() = prefs.getLong("lastSyncedAt", 0)
        set(v) = prefs.edit().putLong("lastSyncedAt", v).apply()
    private var syncedUid: String?
        get() = prefs.getString("syncedUid", null)
        set(v) = prefs.edit().putString("syncedUid", v).apply()
    private fun uploadedKey() = "uploaded:$uid"
    private var uploaded: Set<String>
        get() = prefs.getStringSet(uploadedKey(), emptySet())!!.toSet()
        set(v) = prefs.edit().putStringSet(uploadedKey(), v).apply()

    /** Chamado pelo repositório a cada alteração local. */
    fun onLocalChange() {
        localUpdatedAt = maxOf(now(), lastSyncedAt + 1)
        if (uid != null && _state.value.conflict == null) schedulePush()
    }

    private fun schedulePush() {
        pushJob?.cancel()
        pushJob = scope.launch { delay(debounceMs); safely { push() } }
    }

    fun setSigningIn(on: Boolean, message: String? = null) = _state.update {
        if (on) it.copy(status = SyncStatus.SIGNING_IN, message = null)
        else it.copy(status = if (uid == null) SyncStatus.SIGNED_OUT else it.status, message = message)
    }

    /** Inicia a sincronização da conta [user] (após login ou ao abrir o app já logado). */
    suspend fun start(user: CloudUser) {
        stop()
        uid = user.uid
        _state.value = SyncState(user = user, status = SyncStatus.SYNCING)
        safely {
            val r = remote.get(user.uid)
            when {
                r == null -> push()
                syncedUid != user.uid ->
                    if (isEmpty(repo.store.value) || r.store == repo.encode(repo.store.value)) applyRemote(r)
                    else _state.update { it.copy(conflict = r, status = SyncStatus.PENDING) }
                else -> reconcile(r)
            }
        }
        unlisten = remote.listen(user.uid) { doc -> scope.launch { safely { onRemote(doc) } } }
    }

    private suspend fun reconcile(r: RemoteDoc) {
        val remoteChanged = r.updatedAt > lastSyncedAt
        val localChanged = localUpdatedAt > lastSyncedAt
        when {
            remoteChanged && (!localChanged || r.updatedAt >= localUpdatedAt) -> applyRemote(r)
            localChanged -> push()
            else -> { syncPhotos(); synced() }
        }
    }

    private suspend fun onRemote(doc: RemoteDoc?) {
        if (uid == null || _state.value.conflict != null || doc == null) return
        if (doc.updatedAt <= lastSyncedAt) return
        // Alteração vinda de outro aparelho
        if (localUpdatedAt <= lastSyncedAt || doc.updatedAt >= localUpdatedAt) {
            pushJob?.cancel()
            applyRemote(doc)
        }
    }

    /** Resolve o conflito do primeiro login: true = usar os dados da nuvem; false = enviar os deste aparelho. */
    fun resolveConflict(useCloud: Boolean) {
        val r = _state.value.conflict ?: return
        _state.update { it.copy(conflict = null, status = SyncStatus.SYNCING) }
        scope.launch {
            safely {
                if (useCloud) applyRemote(r)
                else { localUpdatedAt = maxOf(now(), r.updatedAt + 1); push() }
            }
        }
    }

    fun syncNow() {
        val u = _state.value.user ?: return
        scope.launch { start(u) }
    }

    fun stop() {
        unlisten?.invoke(); unlisten = null
        pushJob?.cancel(); pushJob = null
        uid = null
    }

    /** Sai da conta: os dados continuam no aparelho. */
    fun signOut() {
        stop()
        _state.value = SyncState()
    }

    private suspend fun applyRemote(r: RemoteDoc) = mutex.withLock {
        val store = repo.decode(r.store) ?: return@withLock
        repo.applyRemote(store)
        lastSyncedAt = r.updatedAt
        localUpdatedAt = r.updatedAt
        syncedUid = uid
        // Fotos: baixa as que faltam e apaga as que foram removidas em outro aparelho
        val refs = referenced(store)
        val u = uid ?: return@withLock
        for (name in refs) if (!photos.exists(name)) remote.getPhoto(u, name)?.let { photos.write(name, it) }
        photos.names().filter { it !in refs }.forEach(photos::delete)
        uploaded = refs.filter { photos.exists(it) }.toSet()
        synced()
    }

    private suspend fun push() = mutex.withLock {
        val u = uid ?: return@withLock
        _state.update { it.copy(status = SyncStatus.SYNCING) }
        if (localUpdatedAt <= lastSyncedAt) localUpdatedAt = maxOf(now(), lastSyncedAt + 1)
        val t = localUpdatedAt
        val ok = remote.put(u, RemoteDoc(repo.encode(repo.store.value), t))
        lastSyncedAt = t
        syncedUid = u
        if (!ok) {
            _state.update { it.copy(status = SyncStatus.PENDING, message = "Sem conexão: as alterações serão enviadas quando a internet voltar.") }
            return@withLock
        }
        syncPhotos()
        synced()
    }

    private suspend fun syncPhotos() {
        val u = uid ?: return
        val refs = referenced(repo.store.value)
        var up = uploaded
        for (name in refs - up) {
            val bytes = photos.cloudBytes(name) ?: continue
            remote.putPhoto(u, name, bytes)
            up = up + name
            uploaded = up
        }
        for (name in up - refs) {
            remote.deletePhoto(u, name)
            up = up - name
            uploaded = up
        }
    }

    private fun synced() = _state.update { it.copy(status = SyncStatus.SYNCED, lastSync = now(), message = null) }

    private suspend fun safely(block: suspend () -> Unit) {
        try { block() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
            _state.update { it.copy(status = SyncStatus.ERROR, message = "Não foi possível sincronizar: ${e.message ?: e.javaClass.simpleName}") }
        }
    }

    companion object {
        fun referenced(store: Store): Set<String> =
            store.users.flatMap { u -> u.progress.flatMap { it.photos.values } }.toSet()

        /** Aparelho sem nada cadastrado (instalação nova). */
        fun isEmpty(store: Store): Boolean = store.users.size == 1 && store.users[0].let { d ->
            d.profile.name.isBlank() && d.weights.isEmpty() && d.progress.isEmpty() && d.logs.isEmpty() &&
                d.plans.values.all { it.items.isEmpty() }
        }
    }
}
