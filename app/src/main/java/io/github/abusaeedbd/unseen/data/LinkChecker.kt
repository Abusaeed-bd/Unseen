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
import java.net.IDN

/**
 * Checks a link someone sent you, on the phone, before you open it. It looks the site up in
 * Unseen's lists and looks for common tricks. It never opens the link.
 */
object LinkChecker {

    enum class Level { DANGEROUS, SUSPICIOUS, TRACKING, NOT_LISTED, NOT_A_LINK }

    data class Verdict(val level: Level, val host: String?, val title: String, val reasons: List<String>)

    private val URL = Regex("""(?i)\b((?:https?://)?(?:[a-z0-9\-¡-￿]+\.)+[a-z¡-￿]{2,}(?::\d+)?(?:[/?#][^\s]*)?)""")
    private val IPV4_HOST = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    private val SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "cutt.ly", "is.gd", "rb.gy", "ow.ly", "shorturl.at",
        "tiny.cc", "s.id", "rebrand.ly", "t.ly", "shorturl.com",
    )

    /** Endings that cost almost nothing to register and are common in scam pages. */
    private val CHEAP_ENDINGS = setOf(
        "top", "xyz", "click", "live", "buzz", "icu", "cyou", "rest", "monster", "sbs", "cfd", "lol", "shop", "online", "site",
    )

    private val MONEY_BAIT = listOf(
        "bonus", "gift", "reward", "prize", "lottery", "giveaway", "claim", "airdrop", "promo", "cashback", "freemoney",
    )
    private val CASINO_CRYPTO = listOf("casino", "betting", "crypto", "usdt", "bitcoin", "btc", "invest", "trading")
    private val BRANDS = listOf("bkash", "nagad", "facebook", "paypal", "binance", "grameenphone", "banglalink")

    /**
     * Words that look like a web address but are code or file names, which chat apps, AI replies
     * and work messages are full of: app packages (com.bkash.customerapp, app.revanced.android.youtube)
     * and files (Blocklist.kt, report.json, Unseen-v0.6.1-changed.zip). Only skipped when written
     * without http:// or www., so a real link is still checked.
     */
    private val PACKAGE_STARTS = setOf("com", "org", "net", "io", "app", "dev", "android", "androidx", "java", "kotlin", "me")
    private val FILE_ENDINGS = setOf(
        "kt", "kts", "java", "json", "xml", "gradle", "md", "txt", "csv", "py", "js", "ts", "html", "css",
        "png", "jpg", "jpeg", "gif", "svg", "pdf", "zip", "apk", "jks", "yml", "yaml", "sh", "mov", "mp4", "docx", "xlsx",
    )

    fun looksLikeCodeOrFile(url: String, host: String): Boolean {
        val lower = url.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.")) return false
        val labels = host.split('.')
        return labels.size >= 3 && labels.first() in PACKAGE_STARTS || labels.last() in FILE_ENDINGS
    }

    /** Every link in [text] (up to [max]), with its host. */
    fun allLinks(text: String, max: Int = 8): List<Pair<String, String>> =
        URL.findAll(text).mapNotNull { m ->
            val url = m.value.trimEnd('.', ',', ')', ']', '"', '\'', '`')
            hostOf(url)?.let { url to it }
        }.take(max).toList()

    /** The first link in [text], with its host, or null. */
    fun firstLink(text: String): Pair<String, String>? {
        val match = URL.find(text) ?: return null
        val url = match.value.trimEnd('.', ',', ')', ']', '"', '\'')
        val host = hostOf(url) ?: return null
        return url to host
    }

    fun hostOf(url: String): String? {
        val withoutScheme = url.substringAfter("://", url)
        val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
            .substringAfterLast('@').substringBefore(':').lowercase().trimEnd('.')
        return host.takeIf { it.contains('.') }
    }

    /**
     * [classify] is Unseen's list lookup (scam, tracker, ad, gambling or nothing).
     * Pass it in so this can be tested without the lists.
     */
    fun check(text: String, classify: (String) -> Category?): Verdict {
        val (url, host) = firstLink(text)
            ?: return Verdict(Level.NOT_A_LINK, null, "No link found", listOf("Paste or share a message that contains a link."))
        return checkLink(url, host, classify, passive = false)
    }

    /**
     * For messages Unseen reads by itself (notifications): checks every link, skips code and file
     * names, and doesn't count "many parts" alone, since normal service addresses
     * (mobile.pipe.aria.microsoft.com) have many parts too. Returns the worst verdict, or null.
     */
    fun checkPassive(text: String, classify: (String) -> Category?): Verdict? {
        var worst: Verdict? = null
        for ((url, host) in allLinks(text)) {
            if (looksLikeCodeOrFile(url, host)) continue
            val v = checkLink(url, host, classify, passive = true)
            if (v.level == Level.DANGEROUS) return v
            if (v.level == Level.SUSPICIOUS && worst == null) worst = v
        }
        return worst
    }

    private fun checkLink(url: String, host: String, classify: (String) -> Category?, passive: Boolean): Verdict {

        when (classify(host)) {
            Category.SCAM -> return Verdict(
                Level.DANGEROUS, host, "Dangerous: don't open this",
                listOf(
                    "This site is on a list of scam, phishing or malware sites.",
                    "Don't enter your PIN, password or OTP, and don't send money.",
                ),
            )
            Category.GAMBLING -> return Verdict(
                Level.SUSPICIOUS, host, "Gambling site",
                listOf("This is a betting or casino site. Many of them never pay out."),
            )
            Category.TRACKER, Category.AD -> return Verdict(
                Level.TRACKING, host, "Ad or tracking link",
                listOf("This link goes through an ad or tracking server. It is not on the scam lists."),
            )
            null -> {}
        }

        val reasons = mutableListOf<String>()
        val ascii = try { IDN.toASCII(host) } catch (e: Exception) { host }
        val labels = host.split('.')
        val ending = labels.last()
        val lowerUrl = url.lowercase()

        if (IPV4_HOST.matches(host)) reasons += "The link is a bare number address instead of a website name."
        if (ascii.contains("xn--")) reasons += "The name uses look-alike letters from other alphabets."
        if (host in SHORTENERS) reasons += "It's a short link: you can't see where it really goes."
        if (labels.size >= 5 && !passive) reasons += "The address has many parts, a common trick to hide the real site."
        BRANDS.firstOrNull { it in host }?.let { brand ->
            if (!isOfficial(host, brand)) reasons += "It uses the name \"$brand\" but is not that company's real website."
        }
        val bait = MONEY_BAIT.any { it in lowerUrl }
        val casino = CASINO_CRYPTO.any { it in lowerUrl }
        if (bait && casino) {
            reasons += "It promises a bonus or free money with crypto or a casino. Real companies and famous people don't give money away like this."
        } else if (bait && ending in CHEAP_ENDINGS) {
            reasons += "It promises a prize or free money on a cheap web address."
        }

        return if (reasons.isNotEmpty()) {
            Verdict(Level.SUSPICIOUS, host, "Be careful with this link", reasons)
        } else {
            Verdict(
                Level.NOT_LISTED, host, "Not on any danger list",
                listOf(
                    "Unseen found no known problem with this site.",
                    "That doesn't prove it's safe: new scam sites appear every day. Never share your PIN or OTP.",
                ),
            )
        }
    }

    private val OFFICIAL = mapOf(
        "bkash" to listOf("bkash.com"),
        "nagad" to listOf("nagad.com.bd"),
        "facebook" to listOf("facebook.com", "facebook.net", "fb.com", "fb.me", "fbcdn.net"),
        "paypal" to listOf("paypal.com"),
        "binance" to listOf("binance.com"),
        "grameenphone" to listOf("grameenphone.com"),
        "banglalink" to listOf("banglalink.net"),
    )

    private fun isOfficial(host: String, brand: String): Boolean =
        OFFICIAL[brand].orEmpty().any { host == it || host.endsWith(".$it") }
}
