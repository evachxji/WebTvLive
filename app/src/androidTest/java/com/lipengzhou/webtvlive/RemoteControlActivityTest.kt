package com.lipengzhou.webtvlive

import android.content.Intent
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RemoteControlActivityTest {
    @Test
    fun playIntentSelectsChannelOnColdAndWarmStart() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val coldIntent = playIntent("instrumentation-cold", "cctv13")
        ActivityScenario.launch<MainActivity>(coldIntent).use { scenario ->
            assertChannel(scenario, "CCTV-13 新闻")

            scenario.onActivity { activity ->
                activity.startActivity(playIntent("instrumentation-warm", "cctv6"))
            }
            assertChannel(scenario, "CCTV-6 电影")
        }
    }

    private fun playIntent(commandId: String, channelId: String): Intent {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        return Intent(context, MainActivity::class.java)
            .setAction(RemoteControlContract.ACTION_PLAY)
            .putExtra(RemoteControlContract.EXTRA_COMMAND_ID, commandId)
            .putExtra(RemoteControlContract.EXTRA_CHANNEL_ID, channelId)
    }

    private fun assertChannel(scenario: ActivityScenario<MainActivity>, expected: String) {
        var actual = ""
        repeat(50) {
            scenario.onActivity { activity ->
                actual = activity.findViewById<TextView>(R.id.channelName).text.toString()
            }
            if (actual == expected) return
            Thread.sleep(100)
        }
        assertEquals(expected, actual)
    }
}
