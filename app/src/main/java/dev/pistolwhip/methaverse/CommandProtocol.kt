package dev.pistolwhip.methaverse

import java.util.UUID

object CommandProtocol {
    val SERVICE_UUID: UUID = UUID.fromString("ad3f0001-6b6a-4e72-a8c1-7f6a0c9d1000")
    val COMMAND_UUID: UUID = UUID.fromString("ad3f0002-6b6a-4e72-a8c1-7f6a0c9d1000")
    val STATE_UUID: UUID = UUID.fromString("ad3f0003-6b6a-4e72-a8c1-7f6a0c9d1000")
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    const val STOP_ALARM = 0
    const val START_ALARM = 1
    const val ALERT_STOPPED = 0
    const val ALERT_ACTIVE = 1

    fun isMethaverseAdvertisement(advertisedServiceUuids: Collection<UUID>?): Boolean =
        advertisedServiceUuids?.contains(SERVICE_UUID) == true
}

internal class AlertSessionTracker {
    private val receiverStates = linkedMapOf<String, Boolean>()
    fun discovered(address: String) { receiverStates.putIfAbsent(address, false) }
    fun alerting(address: String) { receiverStates[address] = true }
    fun stopped(address: String) { if (receiverStates.containsKey(address)) receiverStates[address] = false }
    fun hasReceivers(): Boolean = receiverStates.isNotEmpty()
    fun hasActiveReceivers(): Boolean = receiverStates.values.any { it }
    fun allStopped(): Boolean = receiverStates.isNotEmpty() && receiverStates.values.none { it }
    fun activeCount(): Int = receiverStates.values.count { it }
}
