package dev.pistolwhip.methaverse

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.ComponentName
import android.service.quicksettings.TileService

object DeviceRegistry {
    private const val PREFS = "methaverse_devices"
    private const val KEY_ADDRESSES = "paired_addresses"
    private const val ROLE_PREFS = "methaverse_roles"
    private const val KEY_RECEIVER_ENABLED = "receiver_enabled"

    fun remember(context: Context, address: String) {
        if (address.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val values = prefs.getStringSet(KEY_ADDRESSES, emptySet())?.toMutableSet() ?: mutableSetOf()
        values.add(address)
        prefs.edit().putStringSet(KEY_ADDRESSES, values).apply()
    }
    fun remember(context: Context, device: BluetoothDevice) = remember(context, device.address)
    fun contains(context: Context, address: String): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_ADDRESSES, emptySet())?.contains(address) == true
    fun addresses(context: Context): Set<String> = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(KEY_ADDRESSES, emptySet())?.toSet() ?: emptySet()
    fun isReceiverEnabled(context: Context): Boolean = context.getSharedPreferences(ROLE_PREFS, Context.MODE_PRIVATE).getBoolean(KEY_RECEIVER_ENABLED, false)
    fun setReceiverEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(ROLE_PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_RECEIVER_ENABLED, enabled).apply()
        try { TileService.requestListeningState(context, ComponentName(context, ReceiverTileService::class.java)) } catch (_: Exception) { }
    }
}
