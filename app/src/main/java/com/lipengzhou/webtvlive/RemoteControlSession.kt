package com.lipengzhou.webtvlive

/** Thread-safe state for the most recent phone command; process restarts intentionally clear it. */
class RemoteControlSession {
    enum class Phase(val wireValue: String) {
        LOADING("loading"),
        PLAYING("playing"),
        FAILED("failed"),
    }

    data class State(
        val commandId: String,
        val requestedChannelId: String,
        val phase: Phase,
        val actualChannelId: String? = null,
        val error: String? = null,
    )

    private var current: State? = null

    @Synchronized
    fun accept(commandId: String, channelId: String) {
        current = State(commandId, channelId, Phase.LOADING)
    }

    @Synchronized
    fun complete(commandId: String, actualChannelId: String) {
        val state = current ?: return
        if (state.commandId != commandId) return
        current = if (state.requestedChannelId == actualChannelId) {
            state.copy(phase = Phase.PLAYING, actualChannelId = actualChannelId)
        } else {
            state.copy(
                phase = Phase.FAILED,
                actualChannelId = actualChannelId,
                error = "目标频道播放失败，已回退到其他频道",
            )
        }
    }

    @Synchronized
    fun fail(commandId: String, error: String) {
        val state = current ?: return
        if (state.commandId != commandId) return
        current = state.copy(phase = Phase.FAILED, error = error)
    }

    @Synchronized
    fun status(commandId: String): State? = current?.takeIf { it.commandId == commandId }
}
