package com.lipengzhou.webtvlive

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteControlHttpHandlerTest {
    private val session = RemoteControlSession()
    private var played: RemoteControlContract.Command? = null
    private val handler = RemoteControlHttpHandler("secret-token", session) { played = it }

    @Test
    fun healthRequiresTokenAndDoesNotExposeIt() {
        val unauthorized = request("GET", "/v1/health", token = "wrong")
        val response = request("GET", "/v1/health")

        assertTrue(unauthorized.startsWith("HTTP/1.1 401"))
        assertTrue(response.startsWith("HTTP/1.1 200"))
        assertEquals("webtvlive", JSONObject(response.substringAfter("\r\n\r\n")).getString("service"))
        assertFalse(response.contains("secret-token"))
    }

    @Test
    fun validPlayAcceptsCommandButDoesNotClaimPlayback() {
        val response = request(
            "POST",
            "/v1/play",
            """{"commandId":"phone-1","channelId":"cctv13"}""",
        )

        assertTrue(response.startsWith("HTTP/1.1 202"))
        assertEquals("cctv13", played?.channelId)
        assertEquals("loading", session.status("phone-1")?.phase?.wireValue)
    }

    @Test
    fun wrongTokenAndUnknownChannelDoNotChangePlayback() {
        val wrongToken = request(
            "POST", "/v1/play", """{"commandId":"phone-1","channelId":"cctv13"}""", "wrong",
        )
        val unknown = request(
            "POST", "/v1/play", """{"commandId":"phone-1","channelId":"cgtn"}""",
        )

        assertTrue(wrongToken.startsWith("HTTP/1.1 401"))
        assertTrue(unknown.startsWith("HTTP/1.1 400"))
        assertEquals(null, played)
        assertEquals(null, session.status("phone-1"))
    }

    @Test
    fun statusReturnsOnlyTheRequestedCommandResult() {
        request("POST", "/v1/play", """{"commandId":"phone-1","channelId":"cctv6"}""")
        session.complete("phone-1", "cctv6")

        val response = request("GET", "/v1/status?commandId=phone-1")
        val missing = request("GET", "/v1/status?commandId=phone-2")
        val body = JSONObject(response.substringAfter("\r\n\r\n"))

        assertTrue(response.startsWith("HTTP/1.1 200"))
        assertEquals("playing", body.getString("phase"))
        assertEquals("cctv6", body.getString("actualChannelId"))
        assertTrue(missing.startsWith("HTTP/1.1 404"))
    }

    @Test
    fun locksOutAfterTenFailedAuthenticationAttempts() {
        var now = 0L
        val guardedHandler = RemoteControlHttpHandler(
            token = "123456",
            session = session,
            nowMillis = { now },
            onPlay = { played = it },
        )
        repeat(9) {
            assertTrue(request(guardedHandler, "GET", "/v1/health", token = "000000")
                .startsWith("HTTP/1.1 401"))
        }

        val tenth = request(guardedHandler, "GET", "/v1/health", token = "000000")
        val correctWhileLocked = request(guardedHandler, "GET", "/v1/health", token = "123456")

        assertTrue(tenth.startsWith("HTTP/1.1 429"))
        assertTrue(correctWhileLocked.startsWith("HTTP/1.1 429"))
        now += 5 * 60 * 1000L + 1
        assertTrue(request(guardedHandler, "GET", "/v1/health", token = "123456")
            .startsWith("HTTP/1.1 200"))
    }

    @Test
    fun successfulAuthenticationClearsPreviousFailures() {
        var now = 0L
        val guardedHandler = RemoteControlHttpHandler(
            token = "123456",
            session = session,
            nowMillis = { now },
            onPlay = { played = it },
        )
        repeat(9) {
            request(guardedHandler, "GET", "/v1/health", token = "000000")
        }

        assertTrue(request(guardedHandler, "GET", "/v1/health", token = "123456")
            .startsWith("HTTP/1.1 200"))
        assertTrue(request(guardedHandler, "GET", "/v1/health", token = "000000")
            .startsWith("HTTP/1.1 401"))
    }


    @Test
    fun activityLaunchFailureBecomesFailedInsteadOfHanging() {
        val failingHandler = RemoteControlHttpHandler("secret-token", session) {
            throw IllegalStateException("activity blocked")
        }
        val body = """{"commandId":"phone-1","channelId":"cctv13"}"""
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val request = listOf(
            "POST /v1/play HTTP/1.1",
            "Authorization: Bearer secret-token",
            "Content-Length: ${bodyBytes.size}",
            "",
            "",
        ).joinToString(separator = "\r\n")
        val output = ByteArrayOutputStream()

        failingHandler.handle(
            ByteArrayInputStream(request.toByteArray(Charsets.ISO_8859_1) + bodyBytes),
            output,
        )

        assertTrue(output.toString(Charsets.UTF_8.name()).startsWith("HTTP/1.1 500"))
        assertEquals(RemoteControlSession.Phase.FAILED, session.status("phone-1")?.phase)
    }

    private fun request(method: String, target: String, body: String = "", token: String = "secret-token"): String {
        return request(handler, method, target, body, token)
    }

    private fun request(
        targetHandler: RemoteControlHttpHandler,
        method: String,
        target: String,
        body: String = "",
        token: String = "secret-token",
    ): String {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val head = "$method $target HTTP/1.1\r\n" +
            "Host: 127.0.0.1\r\n" +
            "Authorization: Bearer $token\r\n" +
            "Content-Length: ${bodyBytes.size}\r\n\r\n"
        val input = ByteArrayInputStream(head.toByteArray(Charsets.ISO_8859_1) + bodyBytes)
        val output = ByteArrayOutputStream()
        targetHandler.handle(input, output)
        return output.toString(Charsets.UTF_8.name())
    }
}
