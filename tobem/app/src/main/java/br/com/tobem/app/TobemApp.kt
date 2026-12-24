package br.com.tobem.app

import android.app.Application
import br.com.tobem.app.data.DemoRepository
import br.com.tobem.app.data.FirebaseRepository
import br.com.tobem.app.data.TobemRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TobemApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository: TobemRepository by lazy {
        if (FirebaseRepository.isConfigured(this)) FirebaseRepository(this, scope) else DemoRepository(scope)
    }
}
