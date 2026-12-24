package br.com.tobem.app

import android.app.Application
import br.com.tobem.app.data.DemoRepository
import br.com.tobem.app.data.FirebaseRepository
import br.com.tobem.app.data.Session
import br.com.tobem.app.data.TobemRepository
import br.com.tobem.app.notify.ReminderScheduler
import br.com.tobem.app.notify.createChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class TobemApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository: TobemRepository by lazy {
        if (FirebaseRepository.isConfigured(this)) FirebaseRepository(this, scope) else DemoRepository(scope)
    }

    override fun onCreate() {
        super.onCreate()
        createChannels(this)
        // Os lembretes acompanham o cadastro e os toques, neste celular.
        scope.launch {
            combine(repository.session, repository.people) { session, people -> session to people }.collect { (session, people) ->
                when (session) {
                    Session.Elder -> people?.singleOrNull()?.let { ReminderScheduler.reschedule(this@TobemApp, it) }
                    Session.None, is Session.Owner -> ReminderScheduler.cancel(this@TobemApp)
                    Session.Loading -> Unit
                }
            }
        }
    }
}
