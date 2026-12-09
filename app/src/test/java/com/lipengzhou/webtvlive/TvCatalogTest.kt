package com.lipengzhou.webtvlive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TvCatalogTest {
    @Test
    fun pageUrl_pointsToOfficialChannelPage() {
        val cctv13 = TvCatalog.flatChannels.first { it.siteName == "CCTV13" }

        assertEquals(
            "https://www.yangshipin.cn/tv/home?pid=600001811",
            TvCatalog.pageUrl(cctv13),
        )
    }

    @Test
    fun everyChannelHasUniqueSiteNameAndPid() {
        val channels = TvCatalog.flatChannels

        assertTrue(channels.all { it.siteName.isNotBlank() && it.pid.isNotBlank() })
        assertEquals(channels.size, channels.map { it.siteName }.toSet().size)
        assertEquals(channels.size, channels.map { it.pid }.toSet().size)
    }

    @Test
    fun indexOfSiteName_findsStableFallback() {
        val index = TvCatalog.indexOfSiteName("CCTV9")

        assertTrue(index in TvCatalog.flatChannels.indices)
        assertEquals("CCTV-9 纪录", TvCatalog.flatChannels[index].name)
    }

    @Test
    fun remoteCctvIds_matchAutoPlayContract() {
        val expected = listOf(
            "cctv1", "cctv2", "cctv3", "cctv4", "cctv5", "cctv5plus",
            "cctv6", "cctv7", "cctv8", "cctv9", "cctv10", "cctv11",
            "cctv12", "cctv13", "cctv14", "cctv15", "cctv16", "cctv17",
        )

        assertEquals(expected, TvCatalog.remoteChannels.map { it.remoteId })
        assertEquals(expected.size, TvCatalog.remoteChannels.map { it.remoteId }.toSet().size)
        expected.forEachIndexed { index, id ->
            assertEquals(TvCatalog.remoteChannels[index], TvCatalog.flatChannels[TvCatalog.indexOfRemoteId(id)])
        }
    }

    @Test
    fun indexOfRemoteId_rejectsUnknownAndNonRemoteChannels() {
        assertEquals(-1, TvCatalog.indexOfRemoteId("cctv16_4k"))
        assertEquals(-1, TvCatalog.indexOfRemoteId("cgtn"))
        assertEquals(-1, TvCatalog.indexOfRemoteId(""))
    }
}
