package dev.infinityf4p.tiebapure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadOnlyForkConfigTest {
    @Test
    fun aboutInfoPointsCheckUpdatesAndSourceToIndependentFork() {
        val info = ReadOnlyForkConfig.aboutInfo("1.1.1")

        assertEquals("贴吧Peace", ReadOnlyForkConfig.APP_NAME)
        assertEquals("io.github.ujigami27.tiebapeace", ReadOnlyForkConfig.APPLICATION_ID)
        assertEquals(ReadOnlyForkConfig.APP_NAME, info.appName)
        assertEquals("1.1.1", info.versionName)
        assertEquals("https://github.com/ujigami27-netizen/TiebaPure-Readonly", info.projectUrl)
        assertEquals("https://github.com/ujigami27-netizen/TiebaPure-Readonly/releases", info.releasesUrl)
        assertEquals("ujigami27-netizen", info.authorName)
        assertEquals("https://github.com/ujigami27-netizen", info.authorUrl)
        assertEquals("https://github.com/infinityf4p/TiebaPure-Android", info.upstreamProjectUrl)
        assertEquals("infinityf4p", info.upstreamAuthorName)
        assertTrue(info.projectUrl.startsWith("https://"))
        assertTrue(info.releasesUrl.startsWith("https://"))
        assertTrue(info.releasesUrl.startsWith(ReadOnlyForkConfig.REPOSITORY_URL))
        assertFalse(info.releasesUrl.contains("infinityf4p/TiebaPure-Android"))
    }
}
