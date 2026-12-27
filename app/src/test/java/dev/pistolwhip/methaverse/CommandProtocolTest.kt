package dev.pistolwhip.methaverse
import org.junit.Assert.assertEquals
import org.junit.Test
class CommandProtocolTest {
    @Test fun commandValuesAreStable() {
        assertEquals(0, CommandProtocol.STOP_ALARM)
        assertEquals(1, CommandProtocol.START_ALARM)
    }
    @Test fun gattIdentifiersAreDistinct() {
        assertEquals(false, CommandProtocol.SERVICE_UUID == CommandProtocol.COMMAND_UUID)
    }
}
