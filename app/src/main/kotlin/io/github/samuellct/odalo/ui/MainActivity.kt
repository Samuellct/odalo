package io.github.samuellct.odalo.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.data.backup.PendingRestore
import io.github.samuellct.odalo.ui.theme.OdaloTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        showRestoreResult()
        setContent {
            OdaloTheme {
                OdaloRoot()
            }
        }
    }

    /** Reports, once, the restore that ran when the app started. */
    private fun showRestoreResult() {
        val text = when (PendingRestore.lastResult ?: return) {
            PendingRestore.Result.RESTORED -> R.string.message_restore_done
            PendingRestore.Result.FAILED -> R.string.message_restore_failed
        }
        PendingRestore.lastResult = null
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }
}
