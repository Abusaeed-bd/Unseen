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

/**
 * Spots the common scam messages in Bangladesh in a notification's text: someone asking for
 * your OTP or PIN, "money sent by mistake", fake account-block threats, prize and job bait,
 * and scam links. Pure Kotlin, unit-tested. Bengali and English.
 *
 * Real OTP messages from bKash, Nagad and banks say "never share" — those are not flagged.
 */
object ScamText {

    enum class Kind { OTP_REQUEST, SENT_BY_MISTAKE, ACCOUNT_THREAT, PRIZE, JOB_OR_INVESTMENT, BAD_LINK }

    data class Warning(val kinds: Set<Kind>, val linkVerdict: LinkChecker.Verdict?) {
        val titleEn: String get() = when {
            Kind.BAD_LINK in kinds -> "Scam link in a message"
            Kind.OTP_REQUEST in kinds -> "Someone is asking for your code"
            Kind.SENT_BY_MISTAKE in kinds -> "\"Sent by mistake\" — a common trick"
            Kind.ACCOUNT_THREAT in kinds -> "Fake account warning?"
            Kind.PRIZE in kinds -> "Prize or free money offer"
            else -> "Too-good-to-be-true offer"
        }
        val titleBn: String get() = when {
            Kind.BAD_LINK in kinds -> "মেসেজে প্রতারণার লিংক"
            Kind.OTP_REQUEST in kinds -> "কেউ আপনার কোড চাইছে"
            Kind.SENT_BY_MISTAKE in kinds -> "\"ভুল করে পাঠিয়েছি\" — পরিচিত কৌশল"
            Kind.ACCOUNT_THREAT in kinds -> "ভুয়া অ্যাকাউন্ট সতর্কতা?"
            Kind.PRIZE in kinds -> "পুরস্কার বা ফ্রি টাকার অফার"
            else -> "অবিশ্বাস্য অফার"
        }
        val adviceEn: String get() = when {
            Kind.BAD_LINK in kinds -> "Don't open the link. It is on a scam list or looks like a fake page."
            Kind.OTP_REQUEST in kinds -> "Never share an OTP or PIN with anyone, even if they say they're from bKash, Nagad or your bank."
            Kind.SENT_BY_MISTAKE in kinds -> "Open your bKash/Nagad app and check your real balance before sending anything back."
            Kind.ACCOUNT_THREAT in kinds -> "Real companies don't close accounts over SMS. Call the number printed on your card or in the official app."
            Kind.PRIZE in kinds -> "Nobody gives free money for a fee or your login. Ignore it."
            else -> "Jobs and investments that ask for money first are scams."
        }
        val adviceBn: String get() = when {
            Kind.BAD_LINK in kinds -> "লিংকটা খুলবেন না। এটা প্রতারণার তালিকায় আছে বা ভুয়া পেজের মতো দেখায়।"
            Kind.OTP_REQUEST in kinds -> "OTP বা PIN কাউকে দেবেন না, বিকাশ, নগদ বা ব্যাংক থেকে বললেও না।"
            Kind.SENT_BY_MISTAKE in kinds -> "কিছু ফেরত পাঠানোর আগে বিকাশ/নগদ অ্যাপ খুলে আসল ব্যালান্স দেখুন।"
            Kind.ACCOUNT_THREAT in kinds -> "আসল কোম্পানি SMS-এ অ্যাকাউন্ট বন্ধ করে না। কার্ডে বা অফিসিয়াল অ্যাপে দেওয়া নম্বরে ফোন করুন।"
            Kind.PRIZE in kinds -> "ফি বা লগইনের বদলে কেউ ফ্রি টাকা দেয় না। এড়িয়ে যান।"
            else -> "আগে টাকা চায় এমন চাকরি বা বিনিয়োগ প্রতারণা।"
        }
    }

    /** Latin words must stand alone ("pin" isn't in "shopping"); Bengali is matched as written. */
    private fun has(t: String, words: List<String>) = words.any { w ->
        if (w.any { it in 'a'..'z' }) Regex("(?<![a-z])" + Regex.escape(w) + "(?![a-z])").containsMatchIn(t) else t.contains(w)
    }

    /** Words that always mean a one-time code or PIN. */
    private val STRONG_CODE = listOf("otp", "pin", "verification code", "security code", "ওটিপি", "পিন", "ভেরিফিকেশন কোড", "গোপন কোড")
    /** "code" alone is everyday talk (programming, promo codes); it counts only next to these. */
    private val WEAK_CODE = listOf("code", "কোড")
    private val CODE_CONTEXT = listOf(
        "sms", "message", "phone", "number", "bkash", "nagad", "rocket", "account", "digit",
        "মেসেজ", "এসএমএস", "ফোনে", "নম্বরে", "বিকাশ", "নগদ", "রকেট", "অ্যাকাউন্ট", "একাউন্ট", "সংখ্যার",
    )
    /** True when a word from [a] and a word from [b] appear within [window] characters. */
    private fun near(t: String, a: List<String>, b: List<String>, window: Int = 60): Boolean {
        fun positions(words: List<String>): List<Int> = words.flatMap { w ->
            val r = if (w.any { it in 'a'..'z' }) Regex("(?<![a-z])" + Regex.escape(w) + "(?![a-z])") else Regex(Regex.escape(w))
            r.findAll(t).map { it.range.first }.toList()
        }
        val pa = positions(a)
        if (pa.isEmpty()) return false
        val pb = positions(b)
        return pa.any { x -> pb.any { y -> kotlin.math.abs(x - y) <= window } }
    }

    private val ASK = listOf(
        "send me", "share the", "share your", "tell me", "give me", "forward", "reply with", "send the code",
        "বলুন", "বলেন", "দিন", "দেন", "পাঠান", "পাঠিয়ে দিন", "জানান", "শেয়ার করুন",
    )
    private val SAFE_OTP = listOf(
        "never share", "do not share", "don't share", "dont share", "will never ask", "never ask",
        "কাউকে দিবেন না", "কাউকে দেবেন না", "কাউকে বলবেন না", "শেয়ার করবেন না", "কখনো চাইবে না", "কখনোই",
    )
    private val MISTAKE = listOf(
        "by mistake", "wrong number", "sent wrongly", "mistakenly",
        "ভুল করে", "ভুলে চলে", "ভুল নম্বরে", "ভুলবশত",
    )
    private val MONEY = listOf("bkash", "nagad", "rocket", "taka", "tk", "৳", "টাকা", "বিকাশ", "নগদ", "রকেট")
    private val THREAT = listOf(
        "account will be blocked", "account has been blocked", "account will be closed", "account suspended", "verify your account",
        "অ্যাকাউন্ট বন্ধ", "একাউন্ট বন্ধ", "অ্যাকাউন্ট ব্লক", "একাউন্ট ব্লক", "সিম বন্ধ",
    )
    private val PRIZE = listOf(
        "congratulations", "you have won", "you won", "lottery", "jackpot", "free money", "casino", "bonus",
        "অভিনন্দন", "জিতেছেন", "লটারি", "পুরস্কার", "ফ্রি টাকা", "বোনাস",
    )
    private val JOB = listOf(
        "earn daily", "daily income", "work from home", "investment", "double your", "part time job", "like and earn",
        "ঘরে বসে আয়", "দৈনিক আয়", "বিনিয়োগ", "ইনকাম করুন", "লাইক দিয়ে আয়",
    )

    /** A warning for [text], or null if it looks fine. [classify] checks a link's host against the lists. */
    fun check(text: String, classify: (String) -> Category?): Warning? {
        val t = text.lowercase()
        if (t.length < 8) return null
        val kinds = mutableSetOf<Kind>()
        val codeAsked = (near(t, STRONG_CODE, ASK) || (near(t, WEAK_CODE, ASK) && has(t, CODE_CONTEXT)))
        if (codeAsked && !has(t, SAFE_OTP)) kinds.add(Kind.OTP_REQUEST)
        if (has(t, MISTAKE) && has(t, MONEY)) kinds.add(Kind.SENT_BY_MISTAKE)
        if (has(t, THREAT)) kinds.add(Kind.ACCOUNT_THREAT)
        if (has(t, PRIZE) && (has(t, MONEY) || t.contains("http") || t.contains("claim") || t.contains("দাবি"))) kinds.add(Kind.PRIZE)
        if (has(t, JOB) && (has(t, MONEY) || t.contains("http"))) kinds.add(Kind.JOB_OR_INVESTMENT)

        val verdict = LinkChecker.checkPassive(text, classify)
        if (verdict != null) kinds.add(Kind.BAD_LINK)
        return if (kinds.isEmpty()) null else Warning(kinds, verdict)
    }
}
