/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen.dns

import android.content.Context
import android.util.Log
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.TrackerInfo
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Why a domain was blocked. */
enum class Category { SCAM, TRACKER, AD, GAMBLING }

/** Matches a domain and all its subdomains: "ads.example.com" blocks "x.ads.example.com". */
class DomainMatcher(domains: Collection<String>) {
    private val set: Set<String> = domains.mapTo(HashSet(domains.size * 2)) { it.trim().lowercase().trimEnd('.') }

    val size: Int get() = set.size

    fun matches(name: String): Boolean {
        var n = name.lowercase().trimEnd('.')
        while (n.isNotEmpty()) {
            if (n in set) return true
            val dot = n.indexOf('.')
            if (dot < 0) return false
            n = n.substring(dot + 1)
        }
        return false
    }

    companion object {
        private val NOT_DOMAINS = setOf("localhost", "localhost.localdomain", "broadcasthost", "local", "0.0.0.0")

        /**
         * Accepts plain domain lines and hosts-file lines ("0.0.0.0 domain"); # starts a comment.
         * Entries that are IP addresses or local names are skipped.
         */
        fun parse(lines: Sequence<String>): DomainMatcher = DomainMatcher(
            lines.map { it.substringBefore('#').trim() }
                .filter { it.isNotEmpty() }
                .map { it.split(' ', '\t').last { part -> part.isNotEmpty() } }
                .filter { it.contains('.') && it !in NOT_DOMAINS && !it.all { c -> c.isDigit() || c == '.' } }
                .toList()
        )
    }
}

/**
 * Spots fake bKash / Nagad pages, a common scam in Bangladesh, even before they reach any
 * public list: "bkash-bonus-offer.xyz", "nagad-gift.top" and the like.
 */
object Lookalike {
    private val OFFICIAL = listOf("bkash.com", "nagad.com.bd")
    private val BAIT = listOf("bonus", "offer", "gift", "reward", "cashback", "prize", "lottery", "free", "verify", "login")

    fun isScam(name: String): Boolean {
        val n = name.lowercase().trimEnd('.')
        if (OFFICIAL.any { n == it || n.endsWith(".$it") }) return false
        if ("bkash" in n) return true
        if ("nagad" in n && BAIT.any { it in n }) return true
        return false
    }
}

/**
 * All the lists in use. Trackers ship inside the app; ads, scams and gambling lists are
 * downloaded and refreshed daily by [io.github.abusaeedbd.unseen.data.ListUpdater].
 */
object Blocklist {
    private val empty = DomainMatcher(emptyList())

    @Volatile private var trackers = empty
    @Volatile private var ads = empty
    @Volatile private var scams = empty
    @Volatile private var gambling = empty
    /** The phone maker's own trackers (downloaded for this phone's brand only). */
    @Volatile private var maker = empty
    @Volatile private var makerOn = true
    @Volatile private var dohOn = true

    /**
     * Public DNS-over-HTTPS servers. Chrome, some games and "secure DNS" settings use these
     * to look up names privately, which also skips Unseen. Only names are listed: a server
     * reached by a bare IP address can't be stopped this way.
     */
    private val DOH_HOSTS = setOf(
        "dns.google", "dns.google.com", "dns64.dns.google",
        "cloudflare-dns.com", "mozilla.cloudflare-dns.com", "chrome.cloudflare-dns.com", "one.one.one.one",
        "security.cloudflare-dns.com", "family.cloudflare-dns.com",
        "dns.quad9.net", "dns9.quad9.net", "dns10.quad9.net", "dns11.quad9.net",
        "doh.opendns.com", "doh.familyshield.opendns.com",
        "dns.adguard.com", "dns.adguard-dns.com", "unfiltered.adguard-dns.com", "family.adguard-dns.com",
        "dns.nextdns.io", "doh.cleanbrowsing.org", "doh.dns.sb", "dns.alidns.com", "doh.pub", "dns.controld.com",
        "freedns.controld.com", "doh.mullvad.net", "dns.mullvad.net", "base.dns.mullvad.net",
    )

    /** True for a DoH server name when "stop apps going around Unseen" is on. */
    fun isDohBypass(name: String): Boolean {
        if (!dohOn) return false
        val n = name.lowercase().trimEnd('.')
        return n in DOH_HOSTS || DOH_HOSTS.any { n.endsWith(".$it") }
    }
    @Volatile private var allowed: Set<String> = emptySet()

    /** Unseen's own scam list, shipped in the app: sites seen in scams in Bangladesh. */
    @Volatile private var bundledScams = empty

    private val loadedLatch = CountDownLatch(1)

    /**
     * Never blocked: services the phone needs for its own security (the built-in virus
     * scanner, the permission manager). Blocking them would make the phone less safe.
     */
    private val NEVER_BLOCK = setOf(
        "shepherd.ff.avast.com",      // virus scanner inside OPPO / OnePlus / Realme Phone Manager
        "authbe.sec.intl.miui.com",   // Xiaomi's permission and security manager
    )

    @Volatile private var adsOn = true
    @Volatile private var scamsOn = true
    @Volatile private var gamblingOn = false

    fun sizeOf(category: Category): Int = when (category) {
        Category.TRACKER -> trackers.size
        Category.AD -> ads.size
        Category.SCAM -> scams.size
        Category.GAMBLING -> gambling.size
    }

    fun listFile(context: Context, category: Category): File =
        File(File(context.filesDir, "lists"), "${category.name.lowercase()}.txt")

    fun makerFile(context: Context): File = File(File(context.filesDir, "lists"), "maker.txt")

    val makerSize: Int get() = maker.size

    /** True if [name] is on this phone maker's tracking list. */
    fun isMakerTracker(name: String): Boolean = maker.matches(name)

    fun reloadMaker(context: Context) {
        val file = makerFile(context)
        maker = if (file.exists()) {
            try {
                file.bufferedReader().useLines { DomainMatcher.parse(it) }
            } catch (e: Exception) {
                Log.e("Unseen", "Could not read maker.txt", e)
                empty
            }
        } else empty
    }

    /** Loads everything. Can take a second with the big lists: call it off the main thread. */
    fun load(context: Context) {
        trackers = try {
            context.assets.open("blocklist.txt").bufferedReader().useLines { DomainMatcher.parse(it) }
        } catch (e: java.io.IOException) {
            Log.e("Unseen", "blocklist.txt missing from assets", e)
            empty
        }
        bundledScams = try {
            context.assets.open("scamlist.txt").bufferedReader().useLines { DomainMatcher.parse(it) }
        } catch (e: java.io.IOException) {
            empty
        }
        for (category in listOf(Category.AD, Category.SCAM, Category.GAMBLING)) reload(context, category)
        reloadMaker(context)
        applySettings(context)
        loadedLatch.countDown()
    }

    /** Waits (off the main thread) until the lists are read, for at most [seconds]. */
    fun awaitLoaded(seconds: Long = 10): Boolean = loadedLatch.await(seconds, TimeUnit.SECONDS)

    /** True for the few services the phone needs for its own safety. */
    fun isNeverBlocked(name: String): Boolean {
        val n = name.lowercase().trimEnd('.')
        return n in NEVER_BLOCK || NEVER_BLOCK_PATTERNS.any { it.matches(n) }
    }

    /**
     * Phone-maker servers that deliver software updates. The maker's tracking lists sometimes
     * include them; blocking them would stop security updates, so they always go through.
     */
    private val NEVER_BLOCK_PATTERNS = listOf(
        Regex("^sau-server(-[a-z0-9]+)?\\.allawnos\\.com$"), // OPPO / OnePlus / Realme app and system updates
        Regex("^component-ota(-[a-z0-9]+)?\\.(allawnos|coloros)\\.com$"),
        Regex("^ota(-[a-z0-9]+)?\\.(coloros|oppomobile|allawnos)\\.com$"),
    )

    private fun isScam(name: String): Boolean =
        scams.matches(name) || bundledScams.matches(name) || Lookalike.isScam(name)

    /**
     * Public ad lists also hold analytics and crash-report servers. Those are counted as
     * trackers, so "ads blocked" only counts real ad servers and unknown entries.
     */
    private fun adOrTracker(name: String): Category {
        val kind = TrackerInfo.kindOf(name)
        return if (kind == null || kind == TrackerInfo.Kind.ADS || kind == TrackerInfo.Kind.OTHER) Category.AD else Category.TRACKER
    }

    /** A domain from the tracker list that is really an ad server (Google Ads, DoubleClick) counts as an ad. */
    private fun trackerOrAd(name: String): Category =
        if (TrackerInfo.kindOf(name) == TrackerInfo.Kind.ADS) Category.AD else Category.TRACKER

    /** Reads one downloaded list again after an update. */
    fun reload(context: Context, category: Category) {
        val file = listFile(context, category)
        val matcher = if (file.exists()) {
            try {
                file.bufferedReader().useLines { DomainMatcher.parse(it) }
            } catch (e: Exception) {
                Log.e("Unseen", "Could not read ${file.name}", e)
                empty
            }
        } else empty
        when (category) {
            Category.AD -> ads = matcher
            Category.SCAM -> scams = matcher
            Category.GAMBLING -> gambling = matcher
            Category.TRACKER -> trackers = matcher
        }
    }

    /** Picks up switches from Settings (block ads, scam protection, gambling, allowed sites). */
    fun applySettings(context: Context) {
        adsOn = Prefs.blockAds(context)
        scamsOn = Prefs.blockScams(context)
        gamblingOn = Prefs.blockGambling(context)
        makerOn = Prefs.blockMakerTracking(context)
        dohOn = Prefs.blockDoh(context)
        allowed = Prefs.allowedDomains(context)
    }

    /** Returns why [name] should be blocked, or null to let it through. */
    fun classify(name: String): Category? {
        val c = classifyAll(name)
        // The Play edition never blocks ad servers, including ones on the tracker list.
        return if (c == Category.AD && !io.github.abusaeedbd.unseen.data.Edition.adBlocking) null else c
    }

    private fun classifyAll(name: String): Category? {
        if (isNeverBlocked(name)) return null
        if (allowed.isNotEmpty() && isAllowed(name)) return null
        if (scamsOn && isScam(name)) return Category.SCAM
        if (trackers.matches(name)) return trackerOrAd(name)
        if (makerOn && maker.matches(name)) return trackerOrAd(name)
        if (adsOn && ads.matches(name)) return adOrTracker(name)
        if (gamblingOn && gambling.matches(name)) return Category.GAMBLING
        return null
    }

    /** The category a domain belongs to, ignoring switches and allowed sites (for showing details). */
    fun categoryOf(name: String): Category? = when {
        isNeverBlocked(name) -> null
        isScam(name) -> Category.SCAM
        trackers.matches(name) -> trackerOrAd(name)
        maker.matches(name) -> trackerOrAd(name)
        ads.matches(name) -> adOrTracker(name)
        gambling.matches(name) -> Category.GAMBLING
        else -> null
    }

    fun isAllowed(name: String): Boolean {
        var n = name.lowercase().trimEnd('.')
        while (n.isNotEmpty()) {
            if (n in allowed) return true
            val dot = n.indexOf('.')
            if (dot < 0) return false
            n = n.substring(dot + 1)
        }
        return false
    }
}
