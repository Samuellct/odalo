package io.github.samuellct.odalo

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.samuellct.odalo.data.backup.AppFiles
import io.github.samuellct.odalo.data.backup.PendingRestore
import javax.inject.Inject

@HiltAndroidApp
class OdaloApp :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        // Before Hilt builds anything: a confirmed restore swaps files that nothing has opened yet.
        PendingRestore.lastResult = PendingRestore.applyIfStaged(AppFiles.of(this))
        super.onCreate()
    }
}
