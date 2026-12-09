package com.lipengzhou.webtvlive

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemoteControlHandlerDeviceTest {
    @Test
    fun healthWorksOnTheDeviceRuntime() {
        val request = "GET /v1/health HTTP/1.1\r\n" +
            "Authorization: Bearer token\r\nContent-Length: 0\r\n\r\n"
        val output = ByteArrayOutputStream()

        RemoteControlHttpHandler("token", RemoteControlSession()) {}
            .handle(ByteArrayInputStream(request.toByteArray()), output)

        assertTrue(output.toString(Charsets.UTF_8.name()).startsWith("HTTP/1.1 200"))
    }
}
