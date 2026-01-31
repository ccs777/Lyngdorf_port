package lyngdorf

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MessageParserTest {
    @Test
    fun parsesQuotedSecondParam() {
        val parsed = parseMessage("!SRC(1)\"HDMI 1\"", LyngdorfModel.MP_60)
        requireNotNull(parsed)
        assertEquals("SRC", parsed.command)
        assertEquals("1", parsed.param1)
        assertEquals("HDMI 1", parsed.param2)
    }

    @Test
    fun ignoresPong() {
        val parsed = parseMessage("!PONG", LyngdorfModel.MP_60)
        assertNull(parsed)
    }

    @Test
    fun ignoresNonMessage() {
        val parsed = parseMessage("PING", LyngdorfModel.MP_60)
        assertNull(parsed)
    }
}
