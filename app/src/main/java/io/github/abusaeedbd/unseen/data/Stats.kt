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
import io.github.abusaeedbd.unseen.dns.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Counts for one day, by reason, plus a careful estimate of the data that blocking saved:
 * [savedBytes] on any connection and [mobileBytes] on mobile data only.
 */
data class DayCounts(
    val trackers: Int = 0,
    val ads: Int = 0,
    val scams: Int = 0,
    val gambling: Int = 0,
    val savedBytes: Long = 0,
    val mobileBytes: Long = 0,
) {
    val total: Int get() = trackers + ads + scams + gambling

    /** Kept for the screens: the estimate of data saved on any connection. */
    val dataSavedBytes: Long get() = savedBytes

    fun add(category: Category, bytes: Long, onMobile: Boolean): DayCounts {
        val counted = when (category) {
            Category.TRACKER -> copy(trackers = trackers + 1)
            Category.AD -> copy(ads = ads + 1)
            Category.SCAM -> copy(scams = scams + 1)
            Category.GAMBLING -> copy(gambling = gambling + 1)
        }
        return counted.copy(
            savedBytes = savedBytes + bytes,
            mobileBytes = mobileBytes + if (onMobile) bytes else 0L,
        )
    }

    operator fun plus(other: DayCounts) = DayCounts(
        trackers + other.trackers, ads + other.ads, scams + other.scams, gambling + other.gambling,
        savedBytes + other.savedBytes, mobileBytes + other.mobileBytes,
    )
}

/** A summary of the last 7 days, for the weekly report and the share card. */
data class WeekSummary(
    val counts: DayCounts,
    val topApps: List<Pair<String, Int>>,
    val companies: Int,
)

/**
 * Today's and recent counts. Everything is stored on the phone only, and saved
 * a few seconds after changes so blocking never waits on disk.
 *
 * Counting is honest: when an app keeps retrying the same blocked server, the retries
 * within [REPEAT_WINDOW_MS] count once. The raw number of attempts is kept separately.
 */
object Stats {
    private const val FILE = "unseen_stats"
    private const val KEY_DAYS = "days"               // date \t trackers \t ads \t scams \t gambling \t savedBytes \t mobileBytes
    private const val KEY_APPS = "apps"               // date \t package \t count
    private const val KEY_DOMAINS = "domains"         // date \t package \t domain \t count
    private const val KEY_HOURS = "hours"             // date \t hour \t count
    private const val KEY_EXTRA = "extra"             // date \t attempts \t protectedMinutes \t unattributed \t guessed
    private const val KEEP_DAYS = 60L
    private const val KEEP_APP_DAYS = 7L

    /** Repeats of the same app + server within this time count once. */
    const val UNUSUAL_MIN = 40
    const val UNUSUAL_HISTORY_DAYS = 3
    const val REPEAT_WINDOW_MS = 60_000L

    /** Per-day numbers that are not shown as "blocked" but help explain the day. */
    data class Extra(
        val attempts: Int = 0,          // every blocked request, including retries
        val protectedMinutes: Int = 0,  // minutes protection was actually running
        val unattributed: Int = 0,      // blocked requests whose app Android didn't name
        val guessed: Int = 0,           // of those, how many were credited as "probably" an app
        val dohBlocked: Int = 0,        // lookups of private DNS servers that would go around Unseen
        val cloaked: Int = 0,           // trackers hidden behind a site's own address (CNAME)
    )

    private lateinit var prefs: SharedPreferences
    private val saver = Executors.newSingleThreadScheduledExecutor()
    @Volatile private var saveScheduled = false

    private val days = HashMap<String, DayCounts>()
    private val apps = HashMap<String, HashMap<String, Int>>()                       // date -> pkg -> n
    private val domains = HashMap<String, HashMap<String, HashMap<String, Int>>>()  // date -> pkg -> domain -> n
    private val hours = HashMap<String, IntArray>()                                  // date -> blocks per hour (0..23)
    private val extras = HashMap<String, Extra>()
    private val lastCounted = HashMap<String, Long>()                                // "pkg|domain" -> time

    private val _today = MutableStateFlow(DayCounts())
    val today: StateFlow<DayCounts> = _today.asStateFlow()

    /** package -> blocked today */
    private val _perApp = MutableStateFlow<Map<String, Int>>(emptyMap())
    val perApp: StateFlow<Map<String, Int>> = _perApp.asStateFlow()

    /** package -> (domain -> blocked today) */
    private val _perAppDomains = MutableStateFlow<Map<String, Map<String, Int>>>(emptyMap())
    val perAppDomains: StateFlow<Map<String, Map<String, Int>>> = _perAppDomains.asStateFlow()

    /** Changes every time anything is recorded, so screens can refresh week figures. */
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs.getString(KEY_DAYS, "")!!.lines().forEach { line ->
            val p = line.split('\t')
            when (p.size) {
                // Before 0.3.4 there was no byte count: estimate it the new, careful way.
                5 -> days[p[0]] = DayCounts(
                    n(p[1]), n(p[2]), n(p[3]), n(p[4]),
                    savedBytes = n(p[1]) * TrackerInfo.SMALL_BYTES + n(p[2]) * TrackerInfo.SMALL_BYTES * 2,
                    mobileBytes = 0,
                )
                7 -> days[p[0]] = DayCounts(n(p[1]), n(p[2]), n(p[3]), n(p[4]), l(p[5]), l(p[6]))
            }
        }
        prefs.getString(KEY_APPS, "")!!.lines().forEach { line ->
            val p = line.split('\t')
            if (p.size == 3) apps.getOrPut(p[0]) { HashMap() }[p[1]] = n(p[2])
        }
        prefs.getString(KEY_DOMAINS, "")!!.lines().forEach { line ->
            val p = line.split('\t')
            if (p.size == 4) domains.getOrPut(p[0]) { HashMap() }.getOrPut(p[1]) { HashMap() }[p[2]] = n(p[3])
        }
        prefs.getString(KEY_HOURS, "")!!.lines().forEach { line ->
            val p = line.split('\t')
            val hour = p.getOrNull(1)?.toIntOrNull()
            if (p.size == 3 && hour != null && hour in 0..23) hours.getOrPut(p[0]) { IntArray(24) }[hour] = n(p[2])
        }
        prefs.getString(KEY_EXTRA, "")!!.lines().forEach { line ->
            val p = line.split('\t')
            if (p.size >= 5) extras[p[0]] = Extra(n(p[1]), n(p[2]), n(p[3]), n(p[4]), if (p.size >= 6) n(p[5]) else 0, if (p.size >= 7) n(p[6]) else 0)
        }
        publish()
    }

    /**
     * Records one blocked request. Returns false when it was a quick repeat of the same
     * app and server, which is kept as an attempt but not counted as a new block.
     */
    @Synchronized
    fun recordBlocked(appKey: String, domain: String, category: Category, onMobile: Boolean): Boolean {
        val day = todayKey()
        val extra = extras[day] ?: Extra()
        extras[day] = extra.copy(attempts = extra.attempts + 1)

        val now = System.currentTimeMillis()
        val key = "$appKey|$domain"
        val last = lastCounted[key]
        // Scam sites always count and always alert; only quiet background repeats are merged.
        if (category != Category.SCAM && last != null && now - last < REPEAT_WINDOW_MS) {
            scheduleSave()
            return false
        }
        lastCounted[key] = now
        if (lastCounted.size > 5_000) lastCounted.entries.removeAll { now - it.value > REPEAT_WINDOW_MS }

        val bytes = TrackerInfo.estimatedBytes(domain, category)
        days[day] = (days[day] ?: DayCounts()).add(category, bytes, onMobile)
        val appsToday = apps.getOrPut(day) { HashMap() }
        appsToday[appKey] = (appsToday[appKey] ?: 0) + 1
        val forApp = domains.getOrPut(day) { HashMap() }.getOrPut(appKey) { HashMap() }
        forApp[domain] = (forApp[domain] ?: 0) + 1
        hours.getOrPut(day) { IntArray(24) }[java.time.LocalTime.now().hour]++
        publish()
        scheduleSave()
        return true
    }

    /**
     * Today's count for [appKey] when it is far above that app's usual day: at least
     * [UNUSUAL_MIN] blocked tries and four times its average over the last week. An app with
     * no history needs twice the minimum. Returns null when nothing is unusual.
     */
    @Synchronized
    fun unusualCount(appKey: String): Int? {
        val today = LocalDate.now()
        val count = apps[today.toString()]?.get(appKey) ?: return null
        if (count < UNUSUAL_MIN) return null
        // Only days Unseen was actually running count as history. Until there are
        // UNUSUAL_HISTORY_DAYS of them, nothing is "unusual" yet: every app looks new.
        val history = (1..7).map { today.minusDays(it.toLong()).toString() }.filter { it in days }
        if (history.size < UNUSUAL_HISTORY_DAYS) return null
        val past = history.map { apps[it]?.get(appKey) ?: 0 }
        val average = past.sum().toDouble() / history.size
        if (average < 1.0) return if (count >= UNUSUAL_MIN * 2) count else null
        return if (count >= average * 4) count else null
    }

    /** Called once a minute while protection is running. */
    @Synchronized
    fun addProtectedMinute() = addProtectedMinutes(1)

    /**
     * Adds [minutes] of protection that just ended now. Minutes from before midnight go to
     * yesterday, so a night-long stretch isn't all credited to today.
     */
    @Synchronized
    fun addProtectedMinutes(minutes: Int) {
        if (minutes <= 0) return
        val now = java.time.LocalTime.now()
        val sinceMidnight = now.hour * 60 + now.minute
        val forToday = minutes.coerceAtMost(sinceMidnight.coerceAtLeast(1))
        val forYesterday = (minutes - forToday).coerceAtMost(24 * 60)
        fun add(day: String, n: Int) {
            if (n <= 0) return
            val extra = extras[day] ?: Extra()
            extras[day] = extra.copy(protectedMinutes = (extra.protectedMinutes + n).coerceAtMost(24 * 60))
        }
        add(todayKey(), forToday)
        add(LocalDate.now().minusDays(1).toString(), forYesterday)
        scheduleSave()
    }

    /** A tracker hidden behind another name was blocked (already counted as blocked too). */
    @Synchronized
    fun recordCloaked() {
        val day = todayKey()
        val extra = extras[day] ?: Extra()
        extras[day] = extra.copy(cloaked = extra.cloaked + 1)
        scheduleSave()
    }

    /** Today's cloaked trackers. */
    @Synchronized
    fun cloakedToday(): Int = extras[todayKey()]?.cloaked ?: 0

    /** A private DNS server lookup was refused (not counted as a tracker). */
    @Synchronized
    fun recordDohBlocked() {
        val day = todayKey()
        val extra = extras[day] ?: Extra()
        extras[day] = extra.copy(dohBlocked = extra.dohBlocked + 1)
        scheduleSave()
    }

    /** Android could not say which app made a blocked request; [guessed] if one was credited anyway. */
    @Synchronized
    fun recordUnattributed(guessed: Boolean) {
        val day = todayKey()
        val extra = extras[day] ?: Extra()
        extras[day] = extra.copy(
            unattributed = extra.unattributed + 1,
            guessed = extra.guessed + if (guessed) 1 else 0,
        )
        scheduleSave()
    }

    /**
     * The only app that contacted [domain] today, if exactly one did. Used to name the app
     * behind a request Android couldn't attribute, marked as "probably".
     */
    @Synchronized
    fun onlyAppFor(domain: String): String? {
        val byApp = domains[todayKey()] ?: return null
        val seen = byApp.entries.filter { (pkg, m) -> domain in m && isRealPackage(pkg) }.map { it.key }
        return seen.singleOrNull()
    }

    private fun isRealPackage(pkg: String) =
        pkg != "unknown" && pkg != "android" && !pkg.startsWith("uid:") && !pkg.startsWith(AppNames.PROBABLY)

    /** Totals for the last [n] days including today. */
    @Synchronized
    fun lastDays(n: Int): DayCounts {
        val today = LocalDate.now()
        return (0 until n).fold(DayCounts()) { acc, i -> acc + (days[today.minusDays(i.toLong()).toString()] ?: DayCounts()) }
    }

    /** Mobile data saved since the first day of this month. */
    @Synchronized
    fun mobileBytesThisMonth(): Long {
        val today = LocalDate.now()
        return (0 until today.dayOfMonth).sumOf { days[today.minusDays(it.toLong()).toString()]?.mobileBytes ?: 0L }
    }

    @Synchronized
    fun week(): WeekSummary {
        val keys = lastDayKeys(7)
        val appTotals = HashMap<String, Int>()
        val companyNames = HashSet<String>()
        for (k in keys) {
            apps[k]?.forEach { (pkg, n) -> appTotals[pkg] = (appTotals[pkg] ?: 0) + n }
            domains[k]?.values?.forEach { m ->
                m.keys.forEach { d -> companyNames.add(if (TrackerInfo.isKnown(d)) TrackerInfo.lookup(d).company else d) }
            }
        }
        return WeekSummary(
            counts = lastDays(7),
            topApps = appTotals.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
            companies = companyNames.size,
        )
    }

    /** Last 7 days of blocked requests, by what the server is for (ads, usage reports, ...). */
    @Synchronized
    fun weekKinds(): Map<TrackerInfo.Kind, Int> {
        val out = HashMap<TrackerInfo.Kind, Int>()
        for (k in lastDayKeys(7)) {
            domains[k]?.values?.forEach { m ->
                m.forEach { (d, n) ->
                    val kind = TrackerInfo.kindOf(d) ?: TrackerInfo.Kind.OTHER
                    out[kind] = (out[kind] ?: 0) + n
                }
            }
        }
        return out
    }

    /** Every tracker domain [packageName] tried to reach in the last 7 days. */
    @Synchronized
    fun weekDomains(packageName: String): Set<String> =
        lastDayKeys(7).flatMap { domains[it]?.get(packageName)?.keys ?: emptySet() }.toSet()

    private fun lastDayKeys(n: Int): List<String> {
        val today = LocalDate.now()
        return (0 until n).map { today.minusDays(it.toLong()).toString() }
    }

    private fun publish() {
        val day = todayKey()
        _today.value = days[day] ?: DayCounts()
        _perApp.value = HashMap(apps[day] ?: emptyMap<String, Int>())
        _perAppDomains.value = (domains[day] ?: emptyMap<String, Map<String, Int>>())
            .mapValues { HashMap(it.value) }
        _version.value = _version.value + 1
    }

    private fun scheduleSave() {
        if (saveScheduled) return
        saveScheduled = true
        saver.schedule({ save() }, 5, TimeUnit.SECONDS)
    }

    @Synchronized
    private fun save() {
        saveScheduled = false
        val today = LocalDate.now()
        val oldest = today.minusDays(KEEP_DAYS).toString()
        val oldestApp = today.minusDays(KEEP_APP_DAYS).toString()
        days.keys.removeAll { it < oldest }
        extras.keys.removeAll { it < oldest }
        apps.keys.removeAll { it < oldestApp }
        domains.keys.removeAll { it < oldestApp }
        hours.keys.removeAll { it < oldestApp }
        prefs.edit()
            .putString(KEY_DAYS, days.entries.joinToString("\n") { (d, c) ->
                "$d\t${c.trackers}\t${c.ads}\t${c.scams}\t${c.gambling}\t${c.savedBytes}\t${c.mobileBytes}"
            })
            .putString(KEY_APPS, apps.entries.joinToString("\n") { (d, m) ->
                m.entries.joinToString("\n") { (pkg, n) -> "$d\t$pkg\t$n" }
            })
            .putString(KEY_DOMAINS, domains.entries.joinToString("\n") { (d, byApp) ->
                byApp.entries.joinToString("\n") { (pkg, m) ->
                    m.entries.joinToString("\n") { (dom, n) -> "$d\t$pkg\t$dom\t$n" }
                }
            })
            .putString(KEY_HOURS, hours.entries.joinToString("\n") { (d, h) ->
                h.indices.filter { h[it] > 0 }.joinToString("\n") { hour -> "$d\t$hour\t${h[hour]}" }
            })
            .putString(KEY_EXTRA, extras.entries.joinToString("\n") { (d, e) ->
                "$d\t${e.attempts}\t${e.protectedMinutes}\t${e.unattributed}\t${e.guessed}\t${e.dohBlocked}\t${e.cloaked}"
            })
            .apply()
    }

    /** Copies of everything kept, newest dates first, for the export report. */
    data class Snapshot(
        val days: Map<String, DayCounts>,
        val apps: Map<String, Map<String, Int>>,
        val domains: Map<String, Map<String, Map<String, Int>>>,
        val hours: Map<String, List<Int>>,
        val extras: Map<String, Extra>,
    )

    @Synchronized
    fun snapshot(): Snapshot = Snapshot(
        days = days.toSortedMap(compareByDescending<String> { it }),
        apps = apps.mapValues { HashMap(it.value) }.toSortedMap(compareByDescending<String> { it }),
        domains = domains.mapValues { (_, byApp) -> byApp.mapValues { HashMap(it.value) } }.toSortedMap(compareByDescending<String> { it }),
        hours = hours.mapValues { it.value.toList() }.toSortedMap(compareByDescending<String> { it }),
        extras = HashMap(extras),
    )

    /** Minutes protection actually ran today. */
    @Synchronized
    fun protectedMinutesToday(): Int = extras[todayKey()]?.protectedMinutes ?: 0

    /** Re-reads "today" (after midnight the screens should start from zero). */
    @Synchronized
    fun refresh() = publish()

    private fun n(text: String): Int = text.toIntOrNull() ?: 0
    private fun l(text: String): Long = text.toLongOrNull() ?: 0L

    private fun todayKey(): String = LocalDate.now().toString()
}
