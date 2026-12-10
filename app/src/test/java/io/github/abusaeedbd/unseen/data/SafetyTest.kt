/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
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

class SafetyScoreTest {
    private fun inputs(all: Boolean) = SafetyScore.Inputs(
        protectionOn = all, alwaysOn = all, batteryFree = all, scams = all, ads = all, gambling = all,
        makerListExists = true, maker = all, appLock = all, privateDnsStrict = !all, riskyApps = if (all) 0 else 2,
        listsAgeDays = if (all) 0 else null, notifications = all,
        fakeMoneyApps = if (all) 0 else 1, dohBlocked = all, encryptedDns = all, scamWatch = all, staleApps = if (all) 0 else 3,
    )

    @org.junit.Test
    fun allGoodIsHundred() {
        org.junit.Assert.assertEquals(100, SafetyScore.score(SafetyScore.checks(inputs(true))))
    }

    @org.junit.Test
    fun nothingIsZero() {
        org.junit.Assert.assertEquals(0, SafetyScore.score(SafetyScore.checks(inputs(false))))
    }

    @org.junit.Test
    fun makerCheckLeftOutWhenNoList() {
        val checks = SafetyScore.checks(inputs(true).copy(makerListExists = false, maker = false))
        org.junit.Assert.assertTrue(checks.none { it.id == "maker" })
        org.junit.Assert.assertEquals(100, SafetyScore.score(checks))
    }

    @org.junit.Test
    fun protectionOffCostsMost() {
        val score = SafetyScore.score(SafetyScore.checks(inputs(true).copy(protectionOn = false)))
        org.junit.Assert.assertEquals(86, score) // 20 of 140
    }
}

class LookAlikeTest {
    @org.junit.Test
    fun realBkashFromStoreIsFine() {
        org.junit.Assert.assertNull(LookAlike.judge("com.bKash.customerapp", "bKash", fromStore = true, isSystem = false))
    }

    @org.junit.Test
    fun bkashNamedSideloadIsFake() {
        val f = LookAlike.judge("com.bkash.update.free", "bKash Update", fromStore = false, isSystem = false)
        org.junit.Assert.assertEquals(LookAlike.Level.FAKE_LIKELY, f?.level)
    }

    @org.junit.Test
    fun realPackageSideloadedIsFlagged() {
        val f = LookAlike.judge("com.konasl.nagad", "Nagad", fromStore = false, isSystem = false)
        org.junit.Assert.assertEquals(LookAlike.Level.NOT_FROM_STORE, f?.level)
    }

    @org.junit.Test
    fun unrelatedAppIgnored() {
        org.junit.Assert.assertNull(LookAlike.judge("com.spotify.music", "Spotify", fromStore = false, isSystem = false))
    }
}

class AppScannerTest {
    @org.junit.Test
    fun findsSdkNamesInDexBytes() {
        val fake = "xxLcom/appsflyer/AppsFlyerLib;yyLcom/unity3d/ads/UnityAds;zz".toByteArray()
        val names = AppScanner.findIn(fake).map { it.name }.toSet()
        org.junit.Assert.assertEquals(setOf("AppsFlyer", "Unity Ads"), names)
    }

    @org.junit.Test
    fun cleanCodeFindsNothing() {
        org.junit.Assert.assertTrue(AppScanner.findIn("Lcom/example/MyApp;".toByteArray()).isEmpty())
    }
}

class ScamTextTest {
    private val none: (String) -> io.github.abusaeedbd.unseen.dns.Category? = { null }

    @org.junit.Test
    fun realBkashOtpIsFine() {
        org.junit.Assert.assertNull(ScamText.check("Your bKash verification code is 482913. Never share this code with anyone.", none))
        org.junit.Assert.assertNull(ScamText.check("আপনার বিকাশ ভেরিফিকেশন কোড 482913। কোডটি কাউকে দিবেন না।", none))
    }

    @org.junit.Test
    fun askingForOtpIsFlagged() {
        val w = ScamText.check("Bhai ami bKash office theke bolchi, apnar mobile e ekta OTP gese, oita amake send me koren", none)
        org.junit.Assert.assertTrue(ScamText.Kind.OTP_REQUEST in w!!.kinds)
        val bn = ScamText.check("আপনার ফোনে একটা কোড গেছে, কোডটা আমাকে বলুন", none)
        org.junit.Assert.assertTrue(ScamText.Kind.OTP_REQUEST in bn!!.kinds)
    }

    @org.junit.Test
    fun sentByMistakeIsFlagged() {
        val w = ScamText.check("ভাই ভুল করে আপনার নম্বরে ৫০০০ টাকা চলে গেছে, প্লিজ ফেরত দিন", none)
        org.junit.Assert.assertTrue(ScamText.Kind.SENT_BY_MISTAKE in w!!.kinds)
    }

    @org.junit.Test
    fun shoppingIsNotPin() {
        org.junit.Assert.assertNull(ScamText.check("Your shopping order has shipped. Give me a rating later!", none))
    }

    @org.junit.Test
    fun ordinaryChatIsFine() {
        org.junit.Assert.assertNull(ScamText.check("কাল সকালে অফিসে দেখা হবে, খাবার নিয়ে আসিস", none))
    }
}

class ScamTextChatTest {
    private val none: (String) -> io.github.abusaeedbd.unseen.dns.Category? = { null }

    @org.junit.Test
    fun everydayCodeTalkIsFine() {
        org.junit.Assert.assertNull(ScamText.check("ভাই কোডটা GitHub-এ দিয়ে দিন, আমি রাতে দেখব", none))
        org.junit.Assert.assertNull(ScamText.check("Send me the code for the app when you're done, then tell me if it builds", none))
        org.junit.Assert.assertNull(ScamText.check("দোকানের ডিসকাউন্ট কোড টা দাও তো", none))
    }

    @org.junit.Test
    fun codeFromSmsIsStillFlagged() {
        val w = ScamText.check("আপনার ফোনে একটা মেসেজ গেছে, ওই কোডটা আমাকে বলুন", none)
        org.junit.Assert.assertTrue(ScamText.Kind.OTP_REQUEST in w!!.kinds)
        val en = ScamText.check("I sent a 6 digit code to your number by mistake, please send me the code", none)
        org.junit.Assert.assertTrue(ScamText.Kind.OTP_REQUEST in en!!.kinds)
    }
}

class PassiveLinkTest {
    private val scams = setOf("fearwin.com")
    private fun classify(host: String): io.github.abusaeedbd.unseen.dns.Category? =
        if (scams.any { host == it || host.endsWith(".$it") }) io.github.abusaeedbd.unseen.dns.Category.SCAM else null

    private fun warn(text: String) = ScamText.check(text, ::classify)

    @org.junit.Test
    fun techChatIsNotAScamLink() {
        // A normal AI or work reply full of servers, packages and file names.
        assertNull(warn("Authenticator sent 80 a day to mobile.pipe.aria.microsoft.com and in.appcenter.ms"))
        assertNull(warn("Paused: com.bKash.customerapp and app.revanced.android.youtube"))
        assertNull(warn("Upload Unseen-v0.6.1-changed.zip, then check Blocklist.kt and report.json"))
        assertNull(warn("cl-data-sg.ads.heytapmobi.com was blocked 173 times"))
    }

    @org.junit.Test
    fun realScamLinksStillWarn() {
        assertTrue(warn("Your parcel is waiting: fearwin.com/track")!!.kinds.contains(ScamText.Kind.BAD_LINK))
        // A scam link later in the message, after a harmless one.
        assertTrue(warn("See google.com or claim at https://www.fearwin.com/bonus")!!.kinds.contains(ScamText.Kind.BAD_LINK))
        assertTrue(warn("Verify now https://bkash-verify.help.top/login")!!.kinds.contains(ScamText.Kind.BAD_LINK))
        // A file-looking name is still checked when written as a real link.
        assertTrue(warn("download https://fearwin.com/app.apk")!!.kinds.contains(ScamText.Kind.BAD_LINK))
    }
}
