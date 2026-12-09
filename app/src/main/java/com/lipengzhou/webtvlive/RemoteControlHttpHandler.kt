package com.lipengzhou.webtvlive

import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import org.json.JSONException
import org.json.JSONObject

/** Minimal HTTP/1.1 handler for three fixed endpoints; it never accepts URLs or shell commands. */
class RemoteControlHttpHandler(
    private val token: String,
    private val session: RemoteControlSession,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val onPlay: (RemoteControlContract.Command) -> Unit,
) {
    private var failedAttempts = 0
    private var lockedUntilMillis = 0L

    fun handle(input: InputStream, output: OutputStream) {
        try {
            val requestLine = readLine(input)
            val parts = requestLine.split(' ')
            if (parts.size != 3 || !parts[2].startsWith("HTTP/1.")) {
                writeJson(output, 400, JSONObject().put("error", "请求格式无效"))
                return
            }
            val method = parts[0]
            val target = parts[1]
            val headers = HashMap<String, String>()
            var headerCount = 0
            while (true) {
                val line = readLine(input)
                if (line.isEmpty()) break
                if (++headerCount > MAX_HEADERS) throw IllegalArgumentException("Too many headers")
                val separator = line.indexOf(':')
                if (separator > 0) headers[line.substring(0, separator).lowercase()] =
                    line.substring(separator + 1).trim()
            }
            val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
            if (contentLength !in 0..MAX_BODY_BYTES) {
                writeJson(output, 400, JSONObject().put("error", "请求体过大或长度无效"))
                return
            }
            val body = ByteArray(contentLength)
            var offset = 0
            while (offset < body.size) {
                val count = input.read(body, offset, body.size - offset)
                if (count < 0) throw EOFException()
                offset += count
            }
            val authResult = authenticate(headers["authorization"])
            if (authResult == AuthResult.BLOCKED) {
                writeJson(output, 429, JSONObject().put("error", "配对码尝试过多，请稍后重试"))
                return
            }
            if (authResult != AuthResult.ALLOWED) {
                writeJson(output, 401, JSONObject().put("error", "配对码错误"))
                return
            }
            when {
                method == "GET" && target == "/v1/health" -> writeJson(
                    output,
                    200,
                    JSONObject().put("service", "webtvlive").put("version", 1),
                )
                method == "POST" && target == "/v1/play" -> play(output, body)
                method == "GET" && target.startsWith("/v1/status?commandId=") -> status(
                    output,
                    target.substringAfter("commandId="),
                )
                else -> writeJson(output, 404, JSONObject().put("error", "接口不存在"))
            }
        } catch (_: Exception) {
            writeJson(output, 400, JSONObject().put("error", "请求无效"))
        }
    }

    private fun play(output: OutputStream, body: ByteArray) {
        var acceptedCommandId: String? = null
        try {
            val json = JSONObject(String(body, Charsets.UTF_8))
            val command = RemoteControlContract.parse(
                if (json.has("commandId")) json.getString("commandId") else null,
                if (json.has("channelId")) json.getString("channelId") else null,
            )
            if (command == null) {
                writeJson(output, 400, JSONObject().put("error", "频道或指令 ID 无效"))
                return
            }
            session.accept(command.commandId, command.channelId)
            acceptedCommandId = command.commandId
            onPlay(command)
            writeJson(output, 202, stateJson(session.status(command.commandId)!!))
        } catch (_: JSONException) {
            writeJson(output, 400, JSONObject().put("error", "JSON 无效"))
        } catch (e: RuntimeException) {
            acceptedCommandId?.let { session.fail(it, "无法启动播放器") }
            writeJson(output, 500, JSONObject().put("error", "无法启动播放器"))
        }
    }

    private fun status(output: OutputStream, commandId: String) {
        val state = session.status(commandId)
        if (state == null) writeJson(output, 404, JSONObject().put("error", "指令不存在"))
        else writeJson(output, 200, stateJson(state))
    }

    private fun stateJson(state: RemoteControlSession.State): JSONObject = JSONObject()
        .put("commandId", state.commandId)
        .put("requestedChannelId", state.requestedChannelId)
        .put("phase", state.phase.wireValue)
        .put("actualChannelId", state.actualChannelId ?: JSONObject.NULL)
        .put("error", state.error ?: JSONObject.NULL)

    @Synchronized
    private fun authenticate(header: String?): AuthResult {
        val now = nowMillis()
        if (now < lockedUntilMillis) return AuthResult.BLOCKED
        val supplied = header?.removePrefix("Bearer ")?.toByteArray(Charsets.UTF_8)
        if (supplied != null && MessageDigest.isEqual(token.toByteArray(Charsets.UTF_8), supplied)) {
            failedAttempts = 0
            return AuthResult.ALLOWED
        }
        failedAttempts += 1
        if (failedAttempts >= MAX_AUTH_FAILURES) {
            failedAttempts = 0
            lockedUntilMillis = now + AUTH_LOCKOUT_MS
            return AuthResult.BLOCKED
        }
        return AuthResult.DENIED
    }

    private fun readLine(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        while (bytes.size() <= MAX_LINE_BYTES) {
            val value = input.read()
            if (value < 0) throw EOFException()
            if (value == '\n'.code) {
                val line = bytes.toString(Charsets.ISO_8859_1.name())
                return if (line.endsWith('\r')) line.dropLast(1) else line
            }
            bytes.write(value)
        }
        throw IllegalArgumentException("HTTP line too long")
    }

    private fun writeJson(output: OutputStream, status: Int, json: JSONObject) {
        val body = json.toString().toByteArray(Charsets.UTF_8)
        val reason = when (status) {
            200 -> "OK"
            202 -> "Accepted"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            429 -> "Too Many Requests"
            else -> "Internal Server Error"
        }
        val head = "HTTP/1.1 $status $reason\r\n" +
            "Content-Type: application/json; charset=utf-8\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "X-Content-Type-Options: nosniff\r\n" +
            "Connection: close\r\n\r\n"
        output.write(head.toByteArray(Charsets.ISO_8859_1))
        output.write(body)
        output.flush()
    }

    private companion object {
        const val MAX_AUTH_FAILURES = 10
        const val AUTH_LOCKOUT_MS = 5 * 60 * 1000L
        const val MAX_HEADERS = 64
        const val MAX_LINE_BYTES = 8192
        const val MAX_BODY_BYTES = 4096
    }

    private enum class AuthResult { ALLOWED, DENIED, BLOCKED }
}
