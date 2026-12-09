package com.lipengzhou.webtvlive

import android.content.Context
import android.content.Intent

/** Versioned boundary shared by the LAN service, Activity and ADB smoke tests. */
object RemoteControlContract {
    const val ACTION_PLAY = "com.lipengzhou.webtvlive.action.PLAY_CHANNEL"
    const val EXTRA_COMMAND_ID = "command_id"
    const val EXTRA_CHANNEL_ID = "channel_id"
    const val PORT = 43827

    data class Command(val commandId: String, val channelId: String, val channelIndex: Int)

    fun parse(commandId: String?, channelId: String?): Command? {
        if (commandId == null || channelId == null) return null
        if (!COMMAND_ID_PATTERN.matches(commandId)) return null
        val channelIndex = TvCatalog.indexOfRemoteId(channelId)
        if (channelIndex < 0) return null
        return Command(commandId, channelId, channelIndex)
    }

    fun fromIntent(intent: Intent?): Command? {
        if (intent?.action != ACTION_PLAY) return null
        return parse(
            intent.getStringExtra(EXTRA_COMMAND_ID),
            intent.getStringExtra(EXTRA_CHANNEL_ID),
        )
    }

    fun playIntent(context: Context, command: Command): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(ACTION_PLAY)
            .putExtra(EXTRA_COMMAND_ID, command.commandId)
            .putExtra(EXTRA_CHANNEL_ID, command.channelId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    private val COMMAND_ID_PATTERN = Regex("[A-Za-z0-9._-]{1,64}")
}
