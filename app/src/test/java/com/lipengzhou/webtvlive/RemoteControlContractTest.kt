package com.lipengzhou.webtvlive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteControlContractTest {
    @Test
    fun parse_returnsRequestedCommandAndChannel() {
        val command = RemoteControlContract.parse("phone-123", "cctv13")

        assertEquals("phone-123", command?.commandId)
        assertEquals("cctv13", TvCatalog.flatChannels[command!!.channelIndex].remoteId)
    }

    @Test
    fun parse_rejectsMissingMalformedOrUnknownValues() {
        assertNull(RemoteControlContract.parse(null, "cctv13"))
        assertNull(RemoteControlContract.parse("phone-123", null))
        assertNull(RemoteControlContract.parse("", "cctv13"))
        assertNull(RemoteControlContract.parse("bad command", "cctv13"))
        assertNull(RemoteControlContract.parse("a".repeat(65), "cctv13"))
        assertNull(RemoteControlContract.parse("phone-123", "cctv16_4k"))
        assertNull(RemoteControlContract.parse("phone-123", "cgtn"))
    }
}
