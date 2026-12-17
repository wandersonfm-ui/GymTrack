package com.gymtrack.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.gymtrack.app.data.*
import com.gymtrack.app.data.cloud.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Nuvem falsa em memória, compartilhada pelos "aparelhos" do teste. */
class FakeRemote : Remote {
    val docs = mutableMapOf<String, RemoteDoc>()
    val photos = mutableMapOf<String, ByteArray>()
    private val listeners = mutableMapOf<String, MutableList<(RemoteDoc?) -> Unit>>()
    var online = true
    override suspend fun get(uid: String) = docs[uid]
    override suspend fun put(uid: String, doc: RemoteDoc): Boolean {
        if (!online) return false
        docs[uid] = doc
        listeners[uid]?.toList()?.forEach { it(doc) }
        return true
    }
    override fun listen(uid: String, onChange: (RemoteDoc?) -> Unit): () -> Unit {
        listeners.getOrPut(uid) { mutableListOf() }.add(onChange)
        return { listeners[uid]?.remove(onChange) }
    }
    override suspend fun getPhoto(uid: String, name: String) = photos["$uid/$name"]
    override suspend fun putPhoto(uid: String, name: String, bytes: ByteArray) { photos["$uid/$name"] = bytes }
    override suspend fun deletePhoto(uid: String, name: String) { photos.remove("$uid/$name") }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [32])
class CloudSyncTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val user = CloudUser("uid-1", "Ana", "ana@example.com", null)
    private var clock = 1_000_000L

    private inner class Device(name: String, remote: Remote, scope: TestScope) {
        val repo = Repository(ctx, "data-$name")
        val photos = PhotoStore(ctx, "photos-$name")
        val sync = CloudSync(repo, photos, remote, ctx.getSharedPreferences("sync-$name", Context.MODE_PRIVATE),
            scope, now = { clock++ }, debounceMs = 100)
        init { repo.onLocalChange = sync::onLocalChange }
        fun edit(t: (AppData) -> AppData) = repo.update(t)
        val data get() = repo.store.value.active
    }

    private fun photo(d: Device, tag: String): String {
        val name = "p_$tag.jpg"; d.photos.write(name, tag.toByteArray()); return name
    }

    @Test fun fluxoCompletoEntreDoisAparelhos() = runTest {
        val remote = FakeRemote()
        val a = Device("a", remote, this)
        // Aparelho A tem dados, faz login: nuvem vazia -> envia tudo
        val ph = photo(a, "frente")
        a.edit { it.copy(profile = Profile(name = "Ana Souza", currentWeight = 70f),
            progress = listOf(ProgressEntry("e1", "2026-12-01", mapOf("Frente" to ph), weight = 70f))) }
        a.sync.start(user); advanceUntilIdle()
        assertEquals(SyncStatus.SYNCED, a.sync.state.value.status)
        assertTrue(remote.docs["uid-1"]!!.store.contains("Ana Souza"))
        assertArrayEquals("frente".toByteArray(), remote.photos["uid-1/$ph"])

        // Aparelho B novo (vazio) entra na mesma conta -> recebe os dados e a foto, sem perguntar
        val b = Device("b", remote, this)
        b.sync.start(user); advanceUntilIdle()
        assertNull(b.sync.state.value.conflict)
        assertEquals("Ana Souza", b.data.profile.name)
        assertTrue(b.photos.exists(ph))

        // B altera -> enviado após o intervalo -> A recebe em tempo real
        b.edit { it.copy(profile = it.profile.copy(goalWeight = 62f)) }
        advanceUntilIdle()
        assertEquals(62f, a.data.profile.goalWeight)

        // A apaga o registro com foto -> foto removida da nuvem e do aparelho B
        a.photos.delete(ph)
        a.edit { it.copy(progress = emptyList()) }
        advanceUntilIdle()
        assertNull(remote.photos["uid-1/$ph"])
        assertTrue(b.data.progress.isEmpty())
        assertFalse(b.photos.exists(ph))

        // Sem internet: fica pendente e envia quando voltar
        remote.online = false
        a.edit { it.copy(profile = it.profile.copy(gym = "Smart Fit")) }
        advanceUntilIdle()
        assertEquals(SyncStatus.PENDING, a.sync.state.value.status)
        remote.online = true
        a.edit { it.copy(profile = it.profile.copy(gym = "Smart Fit Centro")) }
        advanceUntilIdle()
        assertEquals(SyncStatus.SYNCED, a.sync.state.value.status)
        assertEquals("Smart Fit Centro", b.data.profile.gym)

        // Sair: alterações deixam de ser enviadas
        a.sync.signOut()
        a.edit { it.copy(profile = it.profile.copy(gym = "Local")) }
        advanceUntilIdle()
        assertEquals("Smart Fit Centro", b.data.profile.gym)
        b.sync.stop()
    }

    @Test fun conflitoNoPrimeiroLogin() = runTest {
        val remote = FakeRemote()
        val a = Device("c", remote, this)
        a.edit { it.copy(profile = Profile(name = "Na nuvem")) }
        a.sync.start(user); advanceUntilIdle(); a.sync.stop()

        // Aparelho com outros dados: deve perguntar
        val b = Device("d", remote, this)
        b.edit { it.copy(profile = Profile(name = "No aparelho")) }
        b.sync.start(user); advanceUntilIdle()
        assertNotNull(b.sync.state.value.conflict)
        // Enquanto não escolhe, nada é enviado
        b.edit { it.copy(profile = it.profile.copy(gym = "X")) }
        advanceUntilIdle()
        assertTrue(remote.docs["uid-1"]!!.store.contains("Na nuvem"))
        // Escolhe manter os do aparelho
        b.sync.resolveConflict(useCloud = false); advanceUntilIdle()
        assertTrue(remote.docs["uid-1"]!!.store.contains("No aparelho"))
        b.sync.stop()

        // Outro aparelho escolhe usar os da nuvem
        val c = Device("e", remote, this)
        c.edit { it.copy(profile = Profile(name = "Terceiro")) }
        c.sync.start(user); advanceUntilIdle()
        c.sync.resolveConflict(useCloud = true); advanceUntilIdle()
        assertEquals("No aparelho", c.data.profile.name)
        c.sync.stop()
    }

    @Test fun reaberturaDoAppEnviaAlteracoesFeitasOffline() = runTest {
        val remote = FakeRemote()
        val a = Device("f", remote, this)
        a.edit { it.copy(profile = Profile(name = "Ana")) }
        a.sync.start(user); advanceUntilIdle(); a.sync.stop()
        // App fechado sem login ativo; alteração local
        a.edit { it.copy(profile = it.profile.copy(name = "Ana Maria")) }
        // Reabre já logado: alteração local mais nova é enviada
        a.sync.start(user); advanceUntilIdle()
        assertTrue(remote.docs["uid-1"]!!.store.contains("Ana Maria"))
        a.sync.stop()
    }
}
