package dev.pistolwhip.methaverse
import java.util.UUID
object CommandProtocol {
    val SERVICE_UUID: UUID = UUID.fromString("ad3f0001-6b6a-4e72-a8c1-7f6a0c9d1000")
    val COMMAND_UUID: UUID = UUID.fromString("ad3f0002-6b6a-4e72-a8c1-7f6a0c9d1000")
    const val STOP_ALARM = 0
    const val START_ALARM = 1

    fun isMethaverseAdvertisement(advertisedServiceUuids: Collection<UUID>?): Boolean =
        advertisedServiceUuids?.contains(SERVICE_UUID) == true
}
