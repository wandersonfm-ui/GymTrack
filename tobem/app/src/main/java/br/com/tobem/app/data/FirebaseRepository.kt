package br.com.tobem.app.data

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import br.com.tobem.app.notify.FlushWorker
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.messaging.FirebaseMessaging
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalCoroutinesApi::class)
class FirebaseRepository(private val context: Context, scope: CoroutineScope) : TobemRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val functions = FirebaseFunctions.getInstance("southamerica-east1")
    override val isDemo = false
    override val pushReady = MutableStateFlow(true)

    private val user = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged { a, b -> a?.uid == b?.uid }

    override val people: StateFlow<List<PersonState>?> = user.flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else watchPeople(u)
    }.stateIn(scope, SharingStarted.Eagerly, null)

    override val session = MutableStateFlow<Session>(Session.Loading)

    init {
        scope.launch {
            combine(user, people) { u, list ->
                when {
                    u == null -> Session.None
                    !u.isAnonymous -> Session.Owner(u.displayName?.substringBefore(' ').orEmpty())
                    list == null -> Session.Loading
                    // Celular trocado pelo filho, ou código ainda não digitado.
                    list.isEmpty() -> Session.None
                    else -> Session.Elder
                }
            }.collect { session.value = it }
        }
        scope.launch {
            session.collectLatest { if (it is Session.Owner || it == Session.Elder) registerToken() }
        }
    }

    private fun Query.watch(): Flow<QuerySnapshot?> = callbackFlow {
        val reg = addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
            // Sem permissão (por exemplo, o celular foi trocado): deixa de mostrar os dados.
            trySend(if (error == null) snap else null)
        }
        awaitClose { reg.remove() }
    }

    private fun watchPeople(u: FirebaseUser): Flow<List<PersonState>?> =
        db.collection("people").whereEqualTo(if (u.isAnonymous) "elderUid" else "ownerUid", u.uid).watch()
            .map { snap ->
                when {
                    snap == null -> emptyList()
                    // Lista vazia vinda só do aparelho ainda não é resposta do servidor.
                    snap.isEmpty && snap.metadata.isFromCache -> null
                    else -> snap.documents.map { personFrom(it.id, it.data.orEmpty()) }.sortedBy { it.name }
                }
            }
            .distinctUntilChanged()
            .flatMapLatest { list ->
                when {
                    list == null -> flowOf(null)
                    list.isEmpty() -> flowOf(emptyList())
                    else -> combine(list.map(::watchDays)) { it.toList() }
                }
            }

    private fun watchDays(p: Person): Flow<PersonState> {
        val from = LocalDate.now(p.zone).minusDays(6).toString()
        return db.collection("people/${p.id}/days").whereGreaterThanOrEqualTo(FieldPath.documentId(), from).watch()
            .map { snap -> PersonState(p, snap?.documents.orEmpty().associate { LocalDate.parse(it.id) to dayFrom(it) }) }
    }

    private fun dayFrom(d: DocumentSnapshot): DayState {
        val at = d.getTimestamp("checkedInAt")
        return DayState(
            checkedInAt = at?.let { Instant.ofEpochSecond(it.seconds, it.nanoseconds.toLong()) },
            send = when {
                at == null -> SendState.NONE
                d.metadata.hasPendingWrites() -> SendState.PENDING
                else -> SendState.SENT
            },
            alerted = d.contains("alertedAt"),
        )
    }

    override suspend fun signInOwner(activity: Activity) {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (id == 0) throw UserError("O login com Google não está ativado neste aplicativo.")
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(context.getString(id)).build()).build()
        val credential = try {
            CredentialManager.create(activity).getCredential(activity, request).credential
        } catch (e: GetCredentialCancellationException) {
            throw UserError("Você cancelou a entrada.")
        } catch (e: NoCredentialException) {
            throw UserError("Nenhuma conta Google neste celular.")
        } catch (e: GetCredentialException) {
            throw UserError("Não deu para entrar com o Google. Tente de novo.")
        }
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw UserError("Não deu para entrar com o Google. Tente de novo.")
        }
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        friendly { auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await() }
    }

    override suspend fun savePerson(p: Person): Boolean {
        if (p.id.isEmpty()) return db.collection("people").add(newPersonFields(p, auth.uid!!)).reached()
        val old = people.value.orEmpty().first { it.person.id == p.id }.person
        val fields = changedFields(old, p)
        return fields.isEmpty() || db.document("people/${p.id}").update(fields).reached()
    }

    override suspend fun pause(id: String, until: LocalDate?): Boolean =
        db.document("people/$id").update(pauseFields(until)).reached()

    /** Sem internet o Firestore guarda a gravação e o await não termina; por isso o limite de tempo. */
    private suspend fun Task<*>.reached(): Boolean = friendly { withTimeoutOrNull(8_000) { await(); true } ?: false }
        .also { sent -> if (!sent) FlushWorker.enqueue(context) }

    override suspend fun createCode(id: String): String = call("createCode", mapOf("personId" to id), "code")

    override suspend fun redeem(code: String) {
        if (auth.currentUser == null) friendly { auth.signInAnonymously().await() }
        call("redeemCode", mapOf("code" to code), "personId")
    }

    private suspend fun call(name: String, args: Map<String, String>, result: String): String = friendly {
        (functions.getHttpsCallable(name).call(args).await().getData() as Map<*, *>)[result] as String
    }

    private suspend fun <T> friendly(block: suspend () -> T): T = try {
        block()
    } catch (e: FirebaseFunctionsException) {
        throw UserError(when (e.code) {
            // Textos escritos por nós no servidor (functions/src/pairing.ts).
            FirebaseFunctionsException.Code.NOT_FOUND, FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED,
            FirebaseFunctionsException.Code.PERMISSION_DENIED -> e.message ?: "Não deu certo. Tente de novo."
            else -> "Não deu certo. Confira a internet e tente de novo."
        })
    } catch (e: FirebaseNetworkException) {
        throw UserError("Sem internet. Tente de novo.")
    } catch (e: com.google.firebase.FirebaseException) {
        throw UserError("Não deu certo. Tente de novo.")
    }

    override fun checkIn() {
        val p = people.value?.singleOrNull() ?: return
        val now = Instant.now()
        val today = now.atZone(p.person.zone).toLocalDate()
        if (p.on(today).checkedInAt != null) return
        db.document("people/${p.person.id}/days/$today")
            .set(mapOf("checkedInAt" to com.google.firebase.Timestamp(now.epochSecond, now.nano)), SetOptions.merge())
        FlushWorker.enqueue(context)
    }

    /** Lê o cadastro direto do servidor, para refazer os lembretes com o app fechado. */
    suspend fun fetchElderPerson(): PersonState? {
        val uid = auth.currentUser?.takeIf { it.isAnonymous }?.uid ?: return null
        val doc = db.collection("people").whereEqualTo("elderUid", uid).get().await().documents.firstOrNull() ?: return null
        val p = personFrom(doc.id, doc.data.orEmpty())
        val today = LocalDate.now(p.zone)
        return PersonState(p, mapOf(today to dayFrom(db.document("people/${p.id}/days/$today").get().await())))
    }

    override suspend fun refreshPush() = registerToken()

    /** Só apaga se o registro for deste celular: o filho pode já ter entrado em um novo. */
    private suspend fun unregisterToken(uid: String) {
        val mine = FirebaseMessaging.getInstance().token.await()
        val ref = db.document("tokens/$uid")
        db.runTransaction { tx -> if (tx.get(ref).getString("token") == mine) tx.delete(ref); null }.await()
    }

    suspend fun registerToken(token: String? = null) {
        val uid = auth.uid ?: return
        pushReady.value = withTimeoutOrNull(15_000) {
            try {
                db.document("tokens/$uid").set(mapOf("token" to (token ?: FirebaseMessaging.getInstance().token.await()))).await()
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
        } ?: false
    }

    override suspend fun signOut() {
        // Depois de sair, este celular não deve mais receber avisos da conta.
        auth.uid?.let { uid -> withTimeoutOrNull(5_000) { runCatching { unregisterToken(uid) } } }
        runCatching { FirebaseMessaging.getInstance().deleteToken() }
        auth.signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    companion object {
        fun isConfigured(context: Context) = FirebaseApp.getApps(context).isNotEmpty()
    }
}
