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

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Process

/**
 * Which apps hold camera, microphone, location, contacts or SMS permission, and which of
 * them you haven't opened for a long time. Those are the easy ones to take back.
 */
object PermissionAudit {

    enum class Sensitive(val title: String, val permissions: List<String>) {
        CAMERA("Camera", listOf(Manifest.permission.CAMERA)),
        MICROPHONE("Microphone", listOf(Manifest.permission.RECORD_AUDIO)),
        LOCATION("Location", listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)),
        CONTACTS("Contacts", listOf(Manifest.permission.READ_CONTACTS)),
        SMS("SMS", listOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)),
        CALL_LOG("Call log", listOf(Manifest.permission.READ_CALL_LOG)),
    }

    data class AppPermissions(
        val packageName: String,
        val label: String,
        val granted: Set<Sensitive>,
        /** Days since you last opened it, or null if Unseen can't tell (no usage access). */
        val daysUnused: Int?,
    ) {
        val unusedLong: Boolean get() = (daysUnused ?: 0) >= UNUSED_DAYS
    }

    const val UNUSED_DAYS = 30

    /** True when Unseen may read app usage (Settings → Usage access). */
    fun hasUsageAccess(context: Context): Boolean = try {
        val ops = context.getSystemService(AppOpsManager::class.java)
        ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) ==
            AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) {
        false
    }

    @Suppress("DEPRECATION")
    fun run(context: Context): List<AppPermissions> {
        val pm = context.packageManager
        val packages: List<PackageInfo> = try {
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        } catch (e: Exception) {
            return emptyList()
        }
        val lastUsed: Map<String, Long> = if (hasUsageAccess(context)) lastUsedTimes(context) else emptyMap()
        val now = System.currentTimeMillis()
        val usage = hasUsageAccess(context)

        return packages.mapNotNull { info ->
            val app = info.applicationInfo ?: return@mapNotNull null
            if ((app.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@mapNotNull null
            if (info.packageName == context.packageName) return@mapNotNull null
            val requested = info.requestedPermissions ?: return@mapNotNull null
            val flags = info.requestedPermissionsFlags ?: return@mapNotNull null
            val grantedNames = requested.filterIndexed { i, _ ->
                i < flags.size && (flags[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            }.toSet()
            val granted = Sensitive.entries.filter { s -> s.permissions.any { it in grantedNames } }.toSet()
            if (granted.isEmpty()) return@mapNotNull null
            val label = try { pm.getApplicationLabel(app).toString() } catch (e: Exception) { info.packageName }
            val days = if (usage) {
                val last = lastUsed[info.packageName] ?: info.firstInstallTime
                ((now - last) / 86_400_000L).toInt()
            } else null
            AppPermissions(info.packageName, label, granted, days)
        }.sortedWith(compareByDescending<AppPermissions> { it.unusedLong }.thenByDescending { it.granted.size }.thenBy { it.label.lowercase() })
    }

    private fun lastUsedTimes(context: Context): Map<String, Long> = try {
        val usm = context.getSystemService(UsageStatsManager::class.java)
        val end = System.currentTimeMillis()
        val start = end - 180L * 86_400_000L
        usm.queryAndAggregateUsageStats(start, end).mapValues { it.value.lastTimeUsed }
    } catch (e: Exception) {
        emptyMap()
    }
}
