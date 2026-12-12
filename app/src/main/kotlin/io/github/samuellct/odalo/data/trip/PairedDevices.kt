package io.github.samuellct.odalo.data.trip

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/** A Bluetooth device paired with the phone. */
data class PairedDevice(val name: String, val address: String)

object PairedDevices {
    /** Paired devices by name; empty without the nearby devices permission or with Bluetooth off. */
    fun list(context: Context): List<PairedDevice> {
        val allowed = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        return try {
            if (!allowed || adapter == null) {
                emptyList()
            } else {
                adapter.bondedDevices.orEmpty()
                    .map { PairedDevice(name = it.name ?: it.address, address = it.address) }
                    .sortedBy { it.name.lowercase() }
            }
        } catch (_: SecurityException) {
            emptyList()
        }
    }
}
