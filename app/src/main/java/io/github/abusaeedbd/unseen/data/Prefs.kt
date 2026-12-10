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

import android.content.Context
import android.content.SharedPreferences

/** Small settings store: whether protection should be on, and which apps are paused. */
object Prefs {
    private const val FILE = "unseen"
    private const val KEY_WANT_ON = "want_on"
    private const val KEY_PAUSED = "paused_apps"
    private const val KEY_LOCK = "app_lock"
    private const val KEY_ONBOARDED = "onboarded"
    private const val KEY_ADS = "block_ads"
    private const val KEY_SCAMS = "block_scams"
    private const val KEY_GAMBLING = "block_gambling"
    private const val KEY_ALLOWED = "allowed_domains"
    private const val KEY_BLOCKED_APPS = "blocked_apps"
    private const val KEY_LAST_ALIVE = "last_alive"
    private const val KEY_STOPPED_AT = "stopped_by_phone_at"
    private const val KEY_STOPPED_MINUTES = "stopped_by_phone_minutes"
    private const val KEY_PACK_PRICE = "data_pack_price_taka"
    private const val KEY_PACK_GB = "data_pack_gb"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_MAKER = "block_maker_tracking"
    private const val KEY_DOH = "block_doh_bypass"
    private const val KEY_ENCRYPTED = "encrypted_dns"
    private const val KEY_CNAME = "cname_check"
    private const val KEY_FULL_TRAFFIC = "full_traffic"
    private const val KEY_SCAM_WATCH = "scam_watch"
    private const val KEY_FAMILY = "family_mode"
    private const val KEY_NIGHT_ON = "night_on"
    private const val KEY_NIGHT_START = "night_start_min"
    private const val KEY_NIGHT_END = "night_end_min"
    private const val KEY_NIGHT_APPS = "night_blocked_apps"
    private const val KEY_ALERTS = "unusual_alerts"
    private const val KEY_ALERTED = "alerted_app_days"
    private const val KEY_KEEP_RUNNING_DONE = "keep_running_done_at"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** True when the user last turned protection on; used to restart it after a reboot. */
    fun wantOn(context: Context): Boolean = prefs(context).getBoolean(KEY_WANT_ON, false)

    fun setWantOn(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_WANT_ON, on).apply()
    }

    /**
     * Payment apps that refuse to open while any VPN is on. They start paused so they
     * work out of the box; the user can turn protection back on for them.
     */
    private val PAUSED_BY_DEFAULT = setOf(
        "com.bKash.customerapp", // bKash
        "com.konasl.nagad",      // Nagad
        "com.dbbl.mbs.apps.main", // Rocket (DBBL)
    )

    /** Apps whose traffic skips Unseen entirely ("Pause protection for this app"). */
    fun pausedApps(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_PAUSED, null)?.toSet() ?: PAUSED_BY_DEFAULT

    fun setPaused(context: Context, packageName: String, paused: Boolean) {
        val now = pausedApps(context).toMutableSet()
        if (paused) now.add(packageName) else now.remove(packageName)
        prefs(context).edit().putStringSet(KEY_PAUSED, now).apply()
    }

    /** Ask for fingerprint / screen lock before protection can be turned off or apps paused. */
    fun lockEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LOCK, false)

    fun setLockEnabled(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK, on).apply()
    }

    /** True once the welcome screen has been seen. */
    fun onboarded(context: Context): Boolean = prefs(context).getBoolean(KEY_ONBOARDED, false)

    fun setOnboarded(context: Context) {
        prefs(context).edit().putBoolean(KEY_ONBOARDED, true).apply()
    }

    fun blockAds(context: Context): Boolean = Edition.adBlocking && prefs(context).getBoolean(KEY_ADS, true)
    fun blockScams(context: Context): Boolean = prefs(context).getBoolean(KEY_SCAMS, true)
    fun blockGambling(context: Context): Boolean = prefs(context).getBoolean(KEY_GAMBLING, false)

    fun setBlockAds(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_ADS, on).apply()
    fun setBlockScams(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_SCAMS, on).apply()
    fun setBlockGambling(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_GAMBLING, on).apply()

    /** Domains the user chose to let through, e.g. when blocking one broke an app. */
    fun allowedDomains(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_ALLOWED, emptySet())?.toSet() ?: emptySet()

    fun setAllowed(context: Context, domain: String, allowed: Boolean) {
        val now = allowedDomains(context).toMutableSet()
        if (allowed) now.add(domain.lowercase()) else now.remove(domain.lowercase())
        prefs(context).edit().putStringSet(KEY_ALLOWED, now).apply()
    }

    /** Apps whose internet is cut off: every name they look up is answered "not found". */
    fun blockedApps(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_BLOCKED_APPS, emptySet())?.toSet() ?: emptySet()

    fun setInternetBlocked(context: Context, packageName: String, blocked: Boolean) {
        val now = blockedApps(context).toMutableSet()
        if (blocked) now.add(packageName) else now.remove(packageName)
        prefs(context).edit().putStringSet(KEY_BLOCKED_APPS, now).apply()
    }

    /** "en" or "bn". */
    fun language(context: Context): String = prefs(context).getString(KEY_LANGUAGE, "en") ?: "en"
    fun setLanguage(context: Context, lang: String) = prefs(context).edit().putString(KEY_LANGUAGE, lang).apply()

    /** Blocks the phone maker's own tracking (Xiaomi, OPPO/Realme, Vivo, Samsung, Huawei). */
    fun blockMakerTracking(context: Context): Boolean = prefs(context).getBoolean(KEY_MAKER, true)
    fun setBlockMakerTracking(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_MAKER, on).apply()

    /** Stop apps from using their own private DNS servers to go around Unseen. */
    fun blockDoh(context: Context): Boolean = prefs(context).getBoolean(KEY_DOH, true)
    fun setBlockDoh(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_DOH, on).apply()

    /** Send allowed lookups over DNS-over-HTTPS (falls back to plain DNS if it fails). */
    fun encryptedDns(context: Context): Boolean = prefs(context).getBoolean(KEY_ENCRYPTED, true)
    fun setEncryptedDns(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_ENCRYPTED, on).apply()

    /** Look behind a site's own address for a hidden tracker (CNAME cloaking). */
    fun cnameCheck(context: Context): Boolean = prefs(context).getBoolean(KEY_CNAME, true)
    fun setCnameCheck(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_CNAME, on).apply()

    /** Full traffic mode (experimental): every connection goes through Unseen, not only DNS. Off by default. */
    fun fullTraffic(context: Context): Boolean = prefs(context).getBoolean(KEY_FULL_TRAFFIC, false)
    fun setFullTraffic(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_FULL_TRAFFIC, on).apply()

    /** Warn about scam messages in notifications (needs Notification access). */
    fun scamWatch(context: Context): Boolean = prefs(context).getBoolean(KEY_SCAM_WATCH, true)
    fun setScamWatch(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_SCAM_WATCH, on).apply()

    /** The simple, big-button screen for parents and anyone new to phones. */
    fun familyMode(context: Context): Boolean = prefs(context).getBoolean(KEY_FAMILY, false)
    fun setFamilyMode(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_FAMILY, on).apply()

    /** Night block: chosen apps get no internet between start and end (minutes after midnight). */
    fun nightOn(context: Context): Boolean = prefs(context).getBoolean(KEY_NIGHT_ON, false)
    fun nightStart(context: Context): Int = prefs(context).getInt(KEY_NIGHT_START, 0)
    fun nightEnd(context: Context): Int = prefs(context).getInt(KEY_NIGHT_END, 6 * 60)
    fun setNight(context: Context, on: Boolean, start: Int, end: Int) {
        prefs(context).edit().putBoolean(KEY_NIGHT_ON, on).putInt(KEY_NIGHT_START, start).putInt(KEY_NIGHT_END, end).apply()
    }

    fun nightApps(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_NIGHT_APPS, emptySet())?.toSet() ?: emptySet()

    fun setNightBlocked(context: Context, packageName: String, blocked: Boolean) {
        val now = nightApps(context).toMutableSet()
        if (blocked) now.add(packageName) else now.remove(packageName)
        prefs(context).edit().putStringSet(KEY_NIGHT_APPS, now).apply()
    }

    /** Notifications when an app suddenly tries far more than usual. */
    fun alertsOn(context: Context): Boolean = prefs(context).getBoolean(KEY_ALERTS, true)
    fun setAlertsOn(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_ALERTS, on).apply()

    /** Remembers "package|date" so each app is mentioned at most once a day. */
    fun markAlerted(context: Context, key: String): Boolean {
        val today = java.time.LocalDate.now().toString()
        val now = (prefs(context).getStringSet(KEY_ALERTED, emptySet()) ?: emptySet())
            .filter { it.endsWith("|$today") }
            .toMutableSet()
        val entry = "$key|$today"
        if (entry in now) return false
        now.add(entry)
        prefs(context).edit().putStringSet(KEY_ALERTED, now).apply()
        return true
    }

    /** Last time the protection service was seen running (updated every minute). */
    fun lastAlive(context: Context): Long = prefs(context).getLong(KEY_LAST_ALIVE, 0L)

    fun setLastAlive(context: Context, time: Long) {
        prefs(context).edit().putLong(KEY_LAST_ALIVE, time).apply()
    }

    /** When the phone last stopped Unseen by itself (battery saving), and for how long. */
    fun stoppedByPhoneAt(context: Context): Long = prefs(context).getLong(KEY_STOPPED_AT, 0L)
    fun stoppedByPhoneMinutes(context: Context): Long = prefs(context).getLong(KEY_STOPPED_MINUTES, 0L)

    fun setStoppedByPhone(context: Context, at: Long, minutes: Long) {
        prefs(context).edit().putLong(KEY_STOPPED_AT, at).putLong(KEY_STOPPED_MINUTES, minutes).apply()
    }

    /** The user's mobile data pack, to show savings in taka. 0 = not set. */
    fun packPriceTaka(context: Context): Int = prefs(context).getInt(KEY_PACK_PRICE, 0)
    fun packGb(context: Context): Int = prefs(context).getInt(KEY_PACK_GB, 0)

    fun setDataPack(context: Context, priceTaka: Int, gb: Int) {
        prefs(context).edit().putInt(KEY_PACK_PRICE, priceTaka).putInt(KEY_PACK_GB, gb).apply()
    }

    /** "dark", "light" or "system". Unseen starts dark. */
    fun themeMode(context: Context): String = prefs(context).getString(KEY_THEME, "dark") ?: "dark"

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME, mode).apply()
    }

    /** When the user last closed the "keep Unseen running" card. */
    fun keepRunningDoneAt(context: Context): Long = prefs(context).getLong(KEY_KEEP_RUNNING_DONE, 0L)

    fun setKeepRunningDone(context: Context) {
        prefs(context).edit().putLong(KEY_KEEP_RUNNING_DONE, System.currentTimeMillis()).apply()
    }
}
