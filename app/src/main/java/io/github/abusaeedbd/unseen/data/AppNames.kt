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
import android.content.pm.PackageManager
import android.os.Process
import java.util.concurrent.ConcurrentHashMap

/** Turns the Linux user id that owns a connection into a package name and a readable label. */
object AppNames {
    /**
     * Prefix for requests Android could not attribute, credited to the only app that
     * contacted the same server today. Shown as "Probably <app>".
     */
    const val PROBABLY = "probably:"

    private val packageByUid = ConcurrentHashMap<Int, String>()
    private val labelByPackage = ConcurrentHashMap<String, String>()

    /** Friendly names for well-known apps, used when they are not installed on this phone. */
    private val KNOWN = mapOf(
        "com.bKash.customerapp" to "bKash",
        "com.konasl.nagad" to "Nagad",
        "com.dbbl.mbs.apps.main" to "Rocket",
        "com.snaptube.premium" to "Snaptube",
    )

    fun packageFor(context: Context, uid: Int): String {
        if (uid < 0) return "unknown"
        return packageByUid.getOrPut(uid) {
            when (uid) {
                Process.SYSTEM_UID -> "android"
                else -> packagesFor(context, uid)
                    // A cloned / dual app (second "user", e.g. user 999) has the same app id as
                    // the original, but Android won't let us ask about that user directly.
                    ?: packagesFor(context, uid % PER_USER_RANGE)
                    ?: "uid:$uid"
            }
        }
    }

    /** Linux uids are userId * 100000 + appId. */
    private const val PER_USER_RANGE = 100_000

    /**
     * Several Google packages share one uid (Play services, Services Framework and others).
     * Android lists them in no useful order, so name the one people know.
     */
    private val PREFERRED_IN_SHARED_UID = listOf("com.google.android.gms")

    private fun packagesFor(context: Context, uid: Int): String? = try {
        val all = context.packageManager.getPackagesForUid(uid)
        all?.firstOrNull { it in PREFERRED_IN_SHARED_UID } ?: all?.firstOrNull()
    } catch (e: SecurityException) {
        null
    } catch (e: RuntimeException) {
        null
    }

    /** The real package behind a key, without the "probably" prefix. */
    fun realPackage(key: String): String = key.removePrefix(PROBABLY)

    fun isGuess(key: String): Boolean = key.startsWith(PROBABLY)

    fun label(context: Context, packageName: String): String = labelByPackage.getOrPut(packageName) {
        when {
            packageName.startsWith(PROBABLY) -> "Probably ${label(context, realPackage(packageName))}"
            packageName == "android" -> "Android system"
            packageName == "uid:1051" -> "Android DNS service"
            packageName == "unknown" || packageName.startsWith("uid:") -> "Unknown app"
            else -> try {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            } catch (e: PackageManager.NameNotFoundException) {
                KNOWN[packageName] ?: packageName
            }
        }
    }

    /** True when the app is installed on this phone. */
    fun isInstalled(context: Context, packageName: String): Boolean = try {
        context.packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }
}
