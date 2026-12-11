package io.github.samuellct.odalo

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.github.samuellct.odalo.data.backup.AppFiles
import io.github.samuellct.odalo.data.backup.PendingRestore

@HiltAndroidApp
class OdaloApp : Application() {
    override fun onCreate() {
        // Before Hilt builds anything: a confirmed restore swaps files that nothing has opened yet.
        PendingRestore.lastResult = PendingRestore.applyIfStaged(AppFiles.of(this))
        super.onCreate()
    }
}
