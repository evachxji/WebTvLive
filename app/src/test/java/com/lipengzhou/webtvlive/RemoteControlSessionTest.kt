package com.lipengzhou.webtvlive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RemoteControlSessionTest {
    @Test
    fun acceptedCommandIsLoadingUntilTargetIsReallyPlaying() {
        val session = RemoteControlSession()

        session.accept("phone-1", "cctv13")
        assertEquals(RemoteControlSession.Phase.LOADING, session.status("phone-1")?.phase)

        session.complete("phone-1", "cctv13")
        val state = session.status("phone-1")
        assertEquals(RemoteControlSession.Phase.PLAYING, state?.phase)
        assertEquals("cctv13", state?.actualChannelId)
    }

    @Test
    fun fallbackIsFailureForTheRequestedChannelAndReportsActualChannel() {
        val session = RemoteControlSession()
        session.accept("phone-1", "cctv13")

        session.complete("phone-1", "cctv9")

        val state = session.status("phone-1")
        assertEquals(RemoteControlSession.Phase.FAILED, state?.phase)
        assertEquals("cctv13", state?.requestedChannelId)
        assertEquals("cctv9", state?.actualChannelId)
    }

    @Test
    fun latestCommandRejectsLateEventsFromPreviousCommand() {
        val session = RemoteControlSession()
        session.accept("phone-1", "cctv13")
        session.accept("phone-2", "cctv6")

        session.complete("phone-1", "cctv13")

        assertNull(session.status("phone-1"))
        assertEquals(RemoteControlSession.Phase.LOADING, session.status("phone-2")?.phase)
    }

    @Test
    fun exhaustedRecoveryIsFailedWithRealError() {
        val session = RemoteControlSession()
        session.accept("phone-1", "cctv6")

        session.fail("phone-1", "播放恢复已耗尽")

        assertEquals(RemoteControlSession.Phase.FAILED, session.status("phone-1")?.phase)
        assertEquals("播放恢复已耗尽", session.status("phone-1")?.error)
        assertNull(session.status("missing"))
    }
}
