package com.gymtrack.app.data.cloud

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

object CloudConfig {
    /** true quando o app foi compilado com o google-services.json do projeto Firebase. */
    fun isConfigured(context: Context): Boolean =
        FirebaseApp.getApps(context).isNotEmpty() || runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)

    fun webClientId(context: Context): String? {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id)
    }
}

fun FirebaseUser.toCloudUser() = CloudUser(uid, displayName ?: "", email ?: "", photoUrl?.toString())

/** Login com a conta Google (Credential Manager) e depois no Firebase. */
object GoogleAuth {
    val current: FirebaseUser? get() = FirebaseAuth.getInstance().currentUser

    class SignInError(message: String) : Exception(message)

    suspend fun signIn(activity: Activity): FirebaseUser {
        val clientId = CloudConfig.webClientId(activity)
            ?: throw SignInError("Login com Google não está ativado no projeto Firebase.")
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        val result = try {
            CredentialManager.create(activity).getCredential(activity, request)
        } catch (e: GetCredentialCancellationException) {
            throw SignInError("Login cancelado.")
        } catch (e: NoCredentialException) {
            throw SignInError("Nenhuma conta Google encontrada neste aparelho.")
        }
        val cred = result.credential
        if (cred !is CustomCredential || cred.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw SignInError("Resposta inesperada do login do Google.")
        }
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val auth = FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        return auth.user ?: throw SignInError("Falha ao entrar.")
    }

    suspend fun signOut(context: Context) {
        FirebaseAuth.getInstance().signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}

/**
 * Estrutura no Firestore:
 *   users/{uid}                 -> { store: JSON com todos os perfis, updatedAt }
 *   users/{uid}/photos/{arquivo} -> { data: bytes da foto (JPEG) }
 */
class FirestoreRemote(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) : Remote {
    private fun user(uid: String) = db.collection("users").document(uid)
    private fun photo(uid: String, name: String) = user(uid).collection("photos").document(name)

    private fun DocumentSnapshot.toDoc(): RemoteDoc? {
        val s = getString("store") ?: return null
        return RemoteDoc(s, getLong("updatedAt") ?: 0)
    }

    override suspend fun get(uid: String): RemoteDoc? = user(uid).get().await().toDoc()

    override suspend fun put(uid: String, doc: RemoteDoc): Boolean {
        val task = user(uid).set(mapOf("store" to doc.store, "updatedAt" to doc.updatedAt, "app" to "GymTrack"), SetOptions.merge())
        // Sem internet o Firestore guarda o envio e completa depois; não travamos a sincronização esperando.
        return withTimeoutOrNull(15_000) { task.await(); true } ?: false
    }

    override fun listen(uid: String, onChange: (RemoteDoc?) -> Unit): () -> Unit {
        val reg = user(uid).addSnapshotListener { snap, _ ->
            if (snap != null && !snap.metadata.hasPendingWrites()) onChange(snap.toDoc())
        }
        return { reg.remove() }
    }

    override suspend fun getPhoto(uid: String, name: String): ByteArray? =
        photo(uid, name).get().await().getBlob("data")?.toBytes()

    override suspend fun putPhoto(uid: String, name: String, bytes: ByteArray) {
        withTimeoutOrNull(60_000) { photo(uid, name).set(mapOf("data" to Blob.fromBytes(bytes))).await() }
    }

    override suspend fun deletePhoto(uid: String, name: String) {
        withTimeoutOrNull(15_000) { photo(uid, name).delete().await() }
    }
}
