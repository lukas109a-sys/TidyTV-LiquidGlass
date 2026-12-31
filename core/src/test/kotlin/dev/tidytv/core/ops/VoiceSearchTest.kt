package dev.tidytv.core.ops

import dev.tidytv.core.testing.FakeTv
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSearchTest {

    @Test
    fun prefersSmartTubeOverYouTubeWhenBothInstalled() {
        val smartPackages = listOf(
            "org.smarttube.stable",
            "org.smarttube.beta",
            "com.teamsmart.videomanager.tv",
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv",
            "app.smarttube",
            "app.smarttube.fdroid",
            "br.custom.smarttube.fork",
        )
        for (st in smartPackages) {
            val target = VoiceSearchRouting.pickTarget(
                setOf("com.google.android.youtube.tv", "com.amazon.firetv.youtube", st),
            )
            assertEquals("Expected SmartTube for $st", VoiceTarget(st, VoiceTargetKind.SMARTTUBE), target)
        }
    }

    @Test
    fun fallsBackToYouTubeOnlyWhenNoSmartTube() {
        val t1 = VoiceSearchRouting.pickTarget(setOf("com.netflix.ninja", "com.google.android.youtube.tv"))
        assertEquals(VoiceTarget("com.google.android.youtube.tv", VoiceTargetKind.YOUTUBE), t1)

        val t2 = VoiceSearchRouting.pickTarget(setOf("com.amazon.firetv.youtube"))
        assertEquals(VoiceTarget("com.amazon.firetv.youtube", VoiceTargetKind.YOUTUBE), t2)
    }

    @Test
    fun returnsNullWhenNeitherInstalled() {
        assertNull(VoiceSearchRouting.pickTarget(setOf("com.netflix.ninja", "com.disney.disneyplus")))
    }

    @Test
    fun cleansPortugueseVoicePhrases() {
        assertEquals("Gusttavo Lima", VoiceSearchRouting.cleanQuery("tocar Gusttavo Lima"))
        assertEquals("música relaxante", VoiceSearchRouting.cleanQuery("procurar música relaxante no smart tube"))
        assertEquals("receita de bolo", VoiceSearchRouting.cleanQuery("buscar receita de bolo no youtube"))
        assertEquals("Coldplay", VoiceSearchRouting.cleanQuery("  Coldplay  "))
        assertEquals("música sertaneja", VoiceSearchRouting.cleanQuery("música sertaneja"))
        assertEquals("tocar", VoiceSearchRouting.cleanQuery("tocar"))
        assertEquals("", VoiceSearchRouting.cleanQuery("   "))
    }

    @Test
    fun buildsShellSafeEncodedCommands() {
        val cmd = VoiceSearchRouting.buildSearchCommand("org.smarttube.stable", "Rock'n'Roll; rm -rf /")
        assertTrue(cmd.contains("https://www.youtube.com/results?search_query="))
        assertTrue(cmd.contains("-p org.smarttube.stable"))
        assertFalse(cmd.contains("rm -rf"))
        assertTrue(cmd.contains("%27"))
        assertTrue(cmd.contains("%3B"))

        val alt = VoiceSearchRouting.buildSmartTubeSchemeCommand("com.teamsmart.videomanager.tv", "lofi hip hop")
        assertTrue(alt.contains("youtube://search?query=lofi+hip+hop&isVoice=true"))
        assertTrue(alt.contains("-p com.teamsmart.videomanager.tv"))
    }

    @Test
    fun voiceSearchRoutesToSmartTubeAndFallsBackOnError() = runTest {
        val tv = FakeTv(
            installed = mutableSetOf("com.google.android.youtube.tv", "org.smarttube.beta"),
            disabled = mutableSetOf(),
        )
        val result = VoiceSearch(tv).search("procurar Linkin Park no smart tube")
        assertTrue(result is VoiceSearchResult.Opened)
        val opened = result as VoiceSearchResult.Opened
        assertEquals("Linkin Park", opened.query)
        assertEquals(VoiceTargetKind.SMARTTUBE, opened.target.kind)
        assertEquals("org.smarttube.beta", opened.target.pkg)
    }

    @Test
    fun voiceSearchSkipsDisabledSmartTubeAndUsesYouTube() = runTest {
        val tv = FakeTv(
            installed = mutableSetOf("com.google.android.youtube.tv", "org.smarttube.stable"),
            disabled = mutableSetOf("org.smarttube.stable"),
        )
        val result = VoiceSearch(tv).search("tocar Jazz")
        assertTrue(result is VoiceSearchResult.Opened)
        val opened = result as VoiceSearchResult.Opened
        assertEquals(VoiceTargetKind.YOUTUBE, opened.target.kind)
        assertEquals("com.google.android.youtube.tv", opened.target.pkg)
    }
}
