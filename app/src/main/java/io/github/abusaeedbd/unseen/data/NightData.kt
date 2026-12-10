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

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * How much data each app used while you were asleep (the night-block hours, or 12–6 AM),
 * from Android's own per-app data counters. Needs Usage access. Read on the phone only.
 */
object NightData {

    data class AppUse(val packageName: String, val label: String, val bytes: Long)

    data class Night(val startMillis: Long, val endMillis: Long, val apps: List<AppUse>) {
        val totalBytes: Long get() = apps.sumOf { it.bytes }
    }

    /** Below this, an app's night use isn't worth showing. */
    private const val MIN_BYTES = 200L * 1024

    /** The most recent finished night window, from the night-block hours. */
    fun lastWindow(context: Context, now: java.time.LocalDateTime = java.time.LocalDateTime.now()): Pair<Long, Long> {
        val startMin = Prefs.nightStart(context)
        val endMin = Prefs.nightEnd(context)
        val zone = ZoneId.systemDefault()
        val endTime = LocalTime.of(endMin / 60 % 24, endMin % 60)
        val startTime = LocalTime.of(startMin / 60 % 24, startMin % 60)
        // The window ends today at endTime if that has passed, otherwise yesterday.
        var endDate: LocalDate = now.toLocalDate()
        if (now.toLocalTime().isBefore(endTime)) endDate = endDate.minusDays(1)
        val end = endDate.atTime(endTime)
        val start = if (startMin <= endMin) endDate.atTime(startTime) else endDate.minusDays(1).atTime(startTime)
        return start.atZone(zone).toInstant().toEpochMilli() to end.atZone(zone).toInstant().toEpochMilli()
    }

    fun lastNight(context: Context): Night? {
        if (!PermissionAudit.hasUsageAccess(context)) return null
        val (start, end) = lastWindow(context)
        val nsm = context.getSystemService(NetworkStatsManager::class.java) ?: return null
        val perUid = HashMap<Int, Long>()
        for (type in listOf(ConnectivityManager.TYPE_WIFI, ConnectivityManager.TYPE_MOBILE)) {
            try {
                @Suppress("DEPRECATION")
                val stats = nsm.querySummary(type, null, start, end)
                val bucket = NetworkStats.Bucket()
                while (stats.hasNextBucket()) {
                    stats.getNextBucket(bucket)
                    val uid = bucket.uid
                    if (uid < 10_000) continue // system services
                    perUid[uid] = (perUid[uid] ?: 0L) + bucket.rxBytes + bucket.txBytes
                }
                stats.close()
            } catch (e: Exception) {
                // No access for this network type; skip it.
            }
        }
        val apps = perUid.mapNotNull { (uid, bytes) ->
            if (bytes < MIN_BYTES) return@mapNotNull null
            val pkg = AppNames.packageFor(context, uid)
            if (pkg.startsWith("uid:") || pkg == "unknown" || pkg == context.packageName) return@mapNotNull null
            AppUse(pkg, AppNames.label(context, pkg), bytes)
        }.sortedByDescending { it.bytes }
        return Night(start, end, apps)
    }
}
