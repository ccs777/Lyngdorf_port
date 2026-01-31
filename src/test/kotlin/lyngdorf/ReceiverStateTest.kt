package lyngdorf

import kotlin.test.Test
import kotlin.test.assertEquals

class ReceiverStateTest {
    @Test
    fun updatesStateFromMessages() {
        val receiver = MP60Receiver("127.0.0.1")
        receiver.initializeForTest()

        receiver.handleIncomingMessage("!VOL(250)")
        assertEquals(25.0, receiver.volume, 0.001)

        receiver.handleIncomingMessage("!MUTE(1)")
        assertEquals(true, receiver.muteEnabled)

        receiver.handleIncomingMessage("!ZMUTE(0)")
        assertEquals(false, receiver.zoneBMuteEnabled)

        receiver.handleIncomingMessage("!TRIMTREB(5)")
        assertEquals(0.5, receiver.trimTreble, 0.001)
    }
}
