package com.lipengzhou.webtvlive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteControlTokenTest {
    @Test
    fun formatsSixDigitsWithLeadingZeros() {
        assertEquals("000000", RemoteControlToken.format(0))
        assertEquals("000042", RemoteControlToken.format(42))
        assertEquals("999999", RemoteControlToken.format(999_999))
    }

    @Test
    fun acceptsOnlySixAsciiDigits() {
        assertTrue(RemoteControlToken.isValid("123456"))
        assertFalse(RemoteControlToken.isValid("12345"))
        assertFalse(RemoteControlToken.isValid("1234567"))
        assertFalse(RemoteControlToken.isValid("12a456"))
        assertFalse(RemoteControlToken.isValid("１２３４５６"))
        assertFalse(RemoteControlToken.isValid(null))
    }
}
