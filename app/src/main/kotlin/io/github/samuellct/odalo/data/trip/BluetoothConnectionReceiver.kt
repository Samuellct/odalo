package io.github.samuellct.odalo.data.trip

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.samuellct.odalo.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock

/**
 * Declared in the manifest, so Android wakes the app for it even when the app is closed. Both actions
 * are protected broadcasts: only the system's Bluetooth stack can send them. Changes of any device
 * other than the one chosen in the settings are ignored.
 */
class BluetoothConnectionReceiver : BroadcastReceiver() {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun settingsRepository(): SettingsRepository

        fun carConnectionHandler(): CarConnectionHandler

        fun clock(): Clock
    }

    override fun onReceive(context: Context, intent: Intent) {
        val change = when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> CarConnection.CONNECTED
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> CarConnection.DISCONNECTED
            else -> return
        }
        val address = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)?.address
        val dependencies = EntryPointAccessors.fromApplication(context, Dependencies::class.java)
        val at = dependencies.clock().instant()
        // Reading the chosen device takes a moment: keep the receiver alive until it is done.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val chosen = dependencies.settingsRepository().settings.first().triggerDeviceAddress
                if (isTriggerDevice(address, chosen)) {
                    dependencies.carConnectionHandler().onCarConnection(change, at)
                } else {
                    Log.d(TRIP_LOG_TAG, "ignored $change of another device")
                }
            } finally {
                pending.finish()
            }
        }
    }
}
