package com.lipengzhou.webtvlive

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import java.io.Closeable
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.Executors

/** Owns one bounded local HTTP listener; request parsing is covered by local JVM tests. */
class RemoteControlServer(
    private val port: Int,
    private val handler: RemoteControlHttpHandler,
) : Closeable {
    private val executor = Executors.newCachedThreadPool()
    @Volatile private var serverSocket: ServerSocket? = null

    fun start() {
        executor.execute {
            try {
                ServerSocket(port).use { server ->
                    serverSocket = server
                    while (!server.isClosed) {
                        val socket = server.accept()
                        executor.execute { handle(socket) }
                    }
                }
            } catch (_: SocketException) {
                // close() is the normal shutdown path.
            } catch (e: Exception) {
                Log.e(TAG, "LAN control server stopped", e)
            }
        }
    }

    private fun handle(socket: Socket) {
        socket.use {
            it.soTimeout = SOCKET_TIMEOUT_MS
            it.tcpNoDelay = true
            handler.handle(it.getInputStream(), it.getOutputStream())
        }
    }

    override fun close() {
        serverSocket?.close()
        serverSocket = null
        executor.shutdownNow()
    }

    private companion object {
        const val TAG = "WebTvLiveRemote"
        const val SOCKET_TIMEOUT_MS = 5_000
    }
}
