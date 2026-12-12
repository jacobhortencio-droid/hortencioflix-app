package com.hortencioflix.tv

import com.hortencioflix.tv.data.FileName
import com.hortencioflix.tv.data.Iptv
import com.hortencioflix.tv.data.Xtream
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ParsersTest {
    @Test fun seriesFileName() {
        val p = FileName.parse("MobLand.S02E03.2160p.HDR10Plus.DV.WEBRip.6CH.x265.HEVC-PSA")
        assertNotNull(p)
        assertEquals("MobLand", p!!.title)
        assertEquals(2, p.season)
        assertEquals(3, p.episode)
        assertEquals("4K", p.quality)
    }

    @Test fun movieWithSitePrefix() {
        val p = FileName.parse("www.UIndex.org    -    Best.of.the.Best.2026.iTA-ENG.WEBDL.2160p.HEVC.HDR.x265-CYBER.mkv")
        assertNotNull(p)
        assertEquals("Best of the Best", p!!.title)
        assertEquals(2026, p.year)
        assertNull(p.season)
    }

    @Test fun movieMulti() {
        val p = FileName.parse("Coyote.vs.Acme.2026.MULTI.VFQ.2160p.WEB.DV.HDR.H265-BOUBA.mkv")
        assertEquals("Coyote vs Acme", p!!.title)
        assertEquals(2026, p.year)
    }

    @Test fun m3uParsing() {
        val text = """#EXTM3U url-tvg="http://epg.example/guide.xml.gz"
#EXTINF:-1 tvg-id="rtp1.pt" tvg-logo="http://l/rtp1.png" group-title="Generalistas",RTP 1
http://s/rtp1.m3u8
#EXTINF:-1 tvg-id="sic.pt" group-title="Generalistas",SIC
http://s/sic.m3u8
#EXTINF:-1 group-title="Notícias",CNN Portugal
http://s/cnn.m3u8
"""
        val (groups, epgUrl) = Iptv.parse(text)
        assertEquals("http://epg.example/guide.xml.gz", epgUrl)
        assertEquals("Todos", groups[0].title)
        assertEquals(3, groups[0].channels.size)
        val gen = groups.first { it.title == "Generalistas" }
        assertEquals(2, gen.channels.size)
        assertEquals("rtp1.pt", gen.channels[0].tvgId)
    }

    @Test fun m3uKeepsEachGuideWithItsOwnPlaylist() {
        val first = Iptv.parse("#EXTM3U x-tvg-url=\"https://first.example/guide.xml\"\n#EXTINF:-1,RTP\nhttps://first.example/live")
        val second = Iptv.parse("#EXTM3U url-tvg=\"https://second.example/guide.xml,https://fallback.example/xml\"\n#EXTINF:-1,SIC\nhttps://second.example/live")
        val withoutGuide = Iptv.parse("#EXTM3U\n#EXTINF:-1,Canal\nhttps://third.example/live")
        assertEquals("https://first.example/guide.xml", first.epgUrl)
        assertEquals("https://second.example/guide.xml", second.epgUrl)
        assertEquals("", withoutGuide.epgUrl)
        assertEquals("RTP", first.groups.single().channels.single().name)
        assertEquals("SIC", second.groups.single().channels.single().name)
    }

    @Test fun xtreamEpgUrl() {
        assertEquals("http://srv:8080/xmltv.php?username=u&password=p",
            Iptv.xtreamEpg("http://srv:8080/get.php?username=u&password=p&type=m3u_plus&output=ts"))
    }

    @Test fun xtreamVodPreservesServerPrefixAndEscapesCredentials() {
        val input = "https://fixture.test:8443/panel/Get.Php?username=a%2Fb&password=c%3F%23%2Bd"
        val account = Xtream.fromListUrl(input)!!
        val movie = account.streamFor("xtv:17:mp4")!!.url.toHttpUrl()
        assertEquals(8443, movie.port)
        assertEquals(listOf("panel", "movie", "a/b", "c?#+d", "17.mp4"), movie.pathSegments)
        assertNull(movie.query)
        assertEquals("/panel/series/a%2Fb/c%3F%23+d/21.mkv", account.streamFor("xte:21:mkv")!!.url.toHttpUrl().encodedPath)
        val xmltv = Iptv.xtreamEpg(input).toHttpUrl()
        assertEquals("/panel/xmltv.php", xmltv.encodedPath)
        assertEquals("c?#+d", xmltv.queryParameter("password"))
        val (liveAccount, streamId) = Xtream.fromLiveUrl(account.liveUrl("32", "ts"))!!
        val guide = liveAccount.api("get_short_epg", "stream_id", streamId).toHttpUrl()
        assertEquals("/panel/player_api.php", guide.encodedPath)
        assertEquals("a/b", guide.queryParameter("username"))
        assertEquals("c?#+d", guide.queryParameter("password"))
        assertEquals("32", guide.queryParameter("stream_id"))
        assertNull(account.streamFor("xtv::mp4"))
    }

    @Test fun xtreamRequiresAListEndpointAndCredentials() {
        assertNull(Xtream.fromListUrl("https://fixture.test/list?username=u&password=p&file=get.php"))
        assertNull(Xtream.fromListUrl("https://fixture.test/get.php?username=u"))
    }
}
