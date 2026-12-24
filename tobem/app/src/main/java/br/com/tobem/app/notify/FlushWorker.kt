package br.com.tobem.app.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * O Firestore só envia o que ficou guardado enquanto o app está aberto. Sem isto, quem tocasse sem
 * internet e fechasse o app geraria um aviso falso para a família.
 */
class FlushWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val sent = withTimeoutOrNull(60_000) { FirebaseFirestore.getInstance().waitForPendingWrites().await(); true }
        return if (sent == true) Result.success() else Result.retry()
    }

    companion object {
        const val NAME = "enviar-pendentes"
        fun enqueue(context: Context) {
            val work = OneTimeWorkRequestBuilder<FlushWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED)).build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, work)
        }
    }
}
