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

/**
 * The "Make my phone safe" checklist and its score out of 100.
 * Each check has a weight; the score is the share of weight that passes.
 */
object SafetyScore {

    enum class Fix {
        TURN_ON,          // start protection
        IN_APP,           // a switch Unseen can flip itself
        ALWAYS_ON,        // Android's Always-on setting
        BATTERY,          // let Unseen run in the background
        APP_LOCK,         // needs fingerprint / PIN
        PRIVATE_DNS,      // Android network settings
        SECURITY_CHECK,   // open the Security check
        UPDATE_LISTS,     // download lists now
        NOTIFICATIONS,    // allow notifications
        PERMISSIONS,      // open the permission clean-up page
        SCAM_WATCH,       // turn on Notification access for scam message warnings
    }

    data class Check(
        val id: String,
        val title: String,
        val why: String,
        val weight: Int,
        val ok: Boolean,
        val fix: Fix,
        /** False when this check doesn't apply to this phone (it is then left out). */
        val applies: Boolean = true,
    )

    data class Inputs(
        val protectionOn: Boolean,
        val alwaysOn: Boolean,
        val batteryFree: Boolean,
        val scams: Boolean,
        val ads: Boolean,
        val gambling: Boolean,
        val makerListExists: Boolean,
        val maker: Boolean,
        val appLock: Boolean,
        val privateDnsStrict: Boolean,
        val riskyApps: Int,
        val listsAgeDays: Int?,
        val notifications: Boolean,
        /** Apps that look like bKash/Nagad/a bank but aren't the real one. */
        val fakeMoneyApps: Int = 0,
        val dohBlocked: Boolean = true,
        val encryptedDns: Boolean = true,
        /** Scam message warnings switched on and allowed to see notifications. */
        val scamWatch: Boolean = true,
        /** Apps unused for 30+ days that still hold camera, location, contacts or SMS; null without usage access. */
        val staleApps: Int? = 0,
        /** False in the Play edition, which has no ad blocking. */
        val adBlockingAvailable: Boolean = true,
    )

    fun checks(i: Inputs): List<Check> = listOf(
        Check("protection", "Protection is on", "Nothing is blocked while it's off.", 20, i.protectionOn, Fix.TURN_ON),
        Check("scams", "Scam site blocking", "Stops fake bKash, Nagad and phishing pages before they open.", 15, i.scams, Fix.IN_APP),
        Check("risky", "No risky apps with powerful access", "Apps that can read your screen or messages can send messages from your account.", 15, i.riskyApps == 0, Fix.SECURITY_CHECK),
        Check("fake", "No fake money apps", "An app pretending to be bKash, Nagad or a bank can steal your PIN and OTP.", 15, i.fakeMoneyApps == 0, Fix.SECURITY_CHECK),
        Check("scamwatch", "Scam message warnings", "Warns you when a message asks for your OTP or has a scam link.", 10, i.scamWatch, Fix.SCAM_WATCH),
        Check("alwayson", "Always-on", "Unseen comes back by itself if your phone closes it.", 10, i.alwaysOn, Fix.ALWAYS_ON),
        Check("privatedns", "Private DNS not set to a provider", "A Private DNS provider sends lookups around Unseen, so nothing gets blocked.", 5, !i.privateDnsStrict, Fix.PRIVATE_DNS),
        Check("battery", "Allowed to run in the background", "Stops your phone from switching protection off to save battery.", 5, i.batteryFree, Fix.BATTERY),
        Check("ads", "Ad blocking", "Fewer ads, less data used, fewer fake ad links.", 5, i.ads, Fix.IN_APP, applies = i.adBlockingAvailable),
        Check("maker", "Phone maker tracking blocked", "Your phone's own apps send usage data to its maker.", 5, i.maker, Fix.IN_APP, applies = i.makerListExists),
        Check("gambling", "Gambling and betting sites blocked", "Betting sites are a common way to lose money and get scammed.", 5, i.gambling, Fix.IN_APP),
        Check("applock", "App lock", "Nobody else can turn protection off on your phone.", 5, i.appLock, Fix.APP_LOCK),
        Check("lists", "Block lists up to date", "New scam sites appear every day.", 5, i.listsAgeDays != null && i.listsAgeDays <= 3, Fix.UPDATE_LISTS),
        Check("doh", "Apps can't go around Unseen", "Some apps use their own private DNS to skip blocking.", 5, i.dohBlocked, Fix.IN_APP),
        Check("encrypted", "Encrypted lookups", "Your operator or Wi-Fi owner can't see which sites you look up.", 5, i.encryptedDns, Fix.IN_APP),
        Check("stale", "No forgotten apps with your camera, location or contacts", "Apps you haven't opened in a month don't need these permissions.", 5, i.staleApps == 0, Fix.PERMISSIONS),
        Check("notifications", "Notifications allowed", "So Unseen can warn you about scam sites and unusual apps.", 5, i.notifications, Fix.NOTIFICATIONS),
    ).filter { it.applies }

    /** 0–100: passing weight over total weight. */
    fun score(checks: List<Check>): Int {
        val total = checks.sumOf { it.weight }
        if (total == 0) return 100
        val ok = checks.filter { it.ok }.sumOf { it.weight }
        return Math.round(ok * 100.0 / total).toInt()
    }

    fun level(score: Int): String = when {
        score >= 90 -> "Well protected"
        score >= 70 -> "Mostly safe"
        score >= 40 -> "Needs attention"
        else -> "At risk"
    }
}
