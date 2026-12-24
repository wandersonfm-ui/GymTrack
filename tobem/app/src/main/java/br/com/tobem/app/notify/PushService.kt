package br.com.tobem.app.notify

import br.com.tobem.app.TobemApp
import br.com.tobem.app.data.FirebaseRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class PushService : FirebaseMessagingService() {
    private val repository get() = (application as TobemApp).repository as? FirebaseRepository

    override fun onMessageReceived(message: RemoteMessage) {
        // Com o app aberto o Android não mostra a notificação sozinho.
        message.notification?.body?.let { showNotification(this, CHANNEL_ALERTS, it.hashCode(), it) }
        if (message.data["type"] == "sync") runBlocking {
            withTimeoutOrNull(8_000) {
                runCatching { repository?.fetchElderPerson() }.getOrNull()?.let { ReminderScheduler.reschedule(this@PushService, it) }
            }
        }
    }

    override fun onNewToken(token: String) {
        runBlocking { withTimeoutOrNull(8_000) { repository?.registerToken(token) } }
    }
}
