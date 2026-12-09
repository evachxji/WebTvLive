package com.lipengzhou.webtvlive

import java.security.SecureRandom
import java.util.Locale

internal object RemoteControlToken {
    private val random = SecureRandom()

    fun generate(): String = format(random.nextInt(1_000_000))

    fun isValid(token: String?): Boolean = token?.matches(Regex("^[0-9]{6}$")) == true

    fun format(value: Int): String = String.format(Locale.ROOT, "%06d", value)
}
