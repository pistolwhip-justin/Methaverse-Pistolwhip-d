package dev.pistolwhip.methaverse
import org.junit.Assert.assertEquals
import org.junit.Test
class CommandProtocolTest {
    @Test fun commandValuesAreStable() {
        assertEquals(0, CommandProtocol.STOP_ALARM)
        assertEquals(1, CommandProtocol.START_ALARM)
    }
    @Test fun discoveryAcceptsOnlyTheMethaverseServiceUuid() {
        assertEquals(true, CommandProtocol.isMethaverseAdvertisement(listOf(CommandProtocol.SERVICE_UUID)))
        assertEquals(false, CommandProtocol.isMethaverseAdvertisement(listOf(CommandProtocol.COMMAND_UUID)))
        assertEquals(false, CommandProtocol.isMethaverseAdvertisement(emptyList()))
        assertEquals(false, CommandProtocol.isMethaverseAdvertisement(null))
    }
    @Test fun advertisedServiceUuidMatchesReceiverAdvertisementFormat() {
        assertEquals(
            CommandProtocol.SERVICE_UUID,
            java.util.UUID.fromString("ad3f0001-6b6a-4e72-a8c1-7f6a0c9d1000")
        )
    }
    @Test fun gattIdentifiersAreDistinct() {
        assertEquals(false, CommandProtocol.SERVICE_UUID == CommandProtocol.COMMAND_UUID)
    }
}
