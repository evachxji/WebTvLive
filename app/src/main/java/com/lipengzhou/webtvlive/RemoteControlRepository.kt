package com.lipengzhou.webtvlive

import android.content.Context
import androidx.core.content.edit

/** Process-local bridge between the foreground service and the existing playback controller. */
object RemoteControlRepository {
    val session = RemoteControlSession()
    private var cachedToken: String? = null

    @Synchronized
    fun token(context: Context): String {
        cachedToken?.let { return it }
        val preferences = AppPreferences.of(context)
        val existing = preferences.getString(AppPreferences.KEY_REMOTE_CONTROL_TOKEN, null)
        val token = if (RemoteControlToken.isValid(existing)) {
            existing!!
        } else {
            RemoteControlToken.generate()
        }
        if (existing != token) {
            preferences.edit { putString(AppPreferences.KEY_REMOTE_CONTROL_TOKEN, token) }
        }
        cachedToken = token
        return token
    }

    fun play(context: Context, command: RemoteControlContract.Command) {
        context.startActivity(RemoteControlContract.playIntent(context, command))
    }
}
