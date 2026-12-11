package io.github.samuellct.odalo.ui

import android.content.Context
import android.content.Intent

/**
 * Starts the app again in a new process. A restore needs it: the swapped files are only read by a
 * fresh process, before the database and the settings are opened.
 */
fun restartApp(context: Context) {
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    context.startActivity(intent)
    Runtime.getRuntime().exit(0)
}
