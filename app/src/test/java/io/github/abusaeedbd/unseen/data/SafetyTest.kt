package io.github.abusaeedbd.unseen.data

import io.github.abusaeedbd.unseen.dns.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkCheckerTest {

    private val scams = setOf("fearwin.com")
    private val trackers = setOf("doubleclick.net")

    /** A tiny stand-in for Unseen's lists. */
    private fun classify(host: String): Category? = when {
        scams.any { host == it || host.endsWith(".$it") } -> Category.SCAM
        trackers.any { host == it || host.endsWith(".$it") } -> Category.TRACKER
        else -> null
    }

    private fun check(text: String) = LinkChecker.check(text, ::classify)

    @Test
    fun knownScamIsDangerous() {
        val v = check("Enter promo code FIRE at fearwin.com and get \$2,500!")
        assertEquals(LinkChecker.Level.DANGEROUS, v.level)
        assertEquals("fearwin.com", v.host)
    }

    @Test
    fun subdomainOfScamIsDangerous() {
        assertEquals(LinkChecker.Level.DANGEROUS, check("https://www.fearwin.com/profile/bonuses").level)
    }

    @Test
    fun cryptoBonusIsSuspicious() {
        val v = check("Claim your USDT bonus now: https://beast-giveaway.top/claim")
        assertEquals(LinkChecker.Level.SUSPICIOUS, v.level)
    }

    @Test
    fun fakeBkashNameIsSuspicious() {
        val v = check("http://bkash-offer-bd.xyz/login")
        assertEquals(LinkChecker.Level.SUSPICIOUS, v.level)
        assertTrue(v.reasons.any { "bkash" in it })
    }

    @Test
    fun realBkashIsNotListed() {
        assertEquals(LinkChecker.Level.NOT_LISTED, check("https://www.bkash.com/en/help").level)
    }

    @Test
    fun shortLinkIsSuspicious() {
        assertEquals(LinkChecker.Level.SUSPICIOUS, check("see bit.ly/3xYz").level)
    }

    @Test
    fun trackerLink() {
        assertEquals(LinkChecker.Level.TRACKING, check("https://googleads.g.doubleclick.net/pagead").level)
    }

    @Test
    fun noLink() {
        assertEquals(LinkChecker.Level.NOT_A_LINK, check("hello, how are you").level)
    }

    @Test
    fun hostIgnoresUserAndPort() {
        assertEquals("evil.com", LinkChecker.hostOf("https://user@evil.com:8080/x"))
        assertNull(LinkChecker.hostOf("localhost"))
    }
}

class TrackerInfoTest {

    @Test
    fun kinds() {
        assertEquals(TrackerInfo.Kind.MAKER, TrackerInfo.kindOf("cl-data-sg.ads.heytapmobi.com"))
        assertEquals(TrackerInfo.Kind.CRASH, TrackerInfo.kindOf("firebase-settings.crashlytics.com"))
        assertEquals(TrackerInfo.Kind.ADS, TrackerInfo.kindOf("rt.applovin.com"))
        assertEquals(TrackerInfo.Kind.ANALYTICS, TrackerInfo.kindOf("beacons4.gvt2.com"))
        assertNull(TrackerInfo.kindOf("example.org"))
    }

    @Test
    fun carefulDataEstimate() {
        assertEquals(TrackerInfo.AD_SERVER_BYTES, TrackerInfo.estimatedBytes("pagead2.googlesyndication.com", Category.AD))
        assertEquals(TrackerInfo.SMALL_BYTES * 2, TrackerInfo.estimatedBytes("unknown-ads.example", Category.AD))
        assertEquals(TrackerInfo.SMALL_BYTES, TrackerInfo.estimatedBytes("app-measurement.com", Category.TRACKER))
        assertEquals(0L, TrackerInfo.estimatedBytes("fearwin.com", Category.SCAM))
    }
}

class SavingsAndSetupTest {

    @Test
    fun takaFromPack() {
        // ৳499 for 30 GB: 1 GB saved is about ৳16.63
        val taka = Savings.taka(Savings.BYTES_PER_GB.toLong(), 499, 30)!!
        assertEquals(16.63, taka, 0.01)
        assertNull(Savings.taka(1_000_000, 0, 30))
    }

    @Test
    fun takaFormat() {
        assertEquals("৳0.40", Savings.format(0.4))
        assertEquals("৳17", Savings.format(16.63))
    }

    @Test
    fun durations() {
        assertEquals("45 minutes", SetupHelp.duration(45))
        assertEquals("2 h", SetupHelp.duration(120))
        assertEquals("3 h 10 min", SetupHelp.duration(190))
        assertEquals("1 day", SetupHelp.duration(24 * 60))
    }
}
