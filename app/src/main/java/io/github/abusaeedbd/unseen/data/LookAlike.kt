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
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * Finds apps that look like a money app (bKash, Nagad, Rocket, a bank) but are not the
 * real one. Fake copies are a common way to steal PINs and OTPs in Bangladesh.
 *
 * Two signs, both read on the phone:
 *  - the name says bKash/Nagad/… but the package is not the official one, or
 *  - it is the official package but was not installed from a store (could be a modified copy).
 */
object LookAlike {

    data class Brand(val name: String, val words: List<String>, val official: Set<String>)

    /** Only packages confirmed as the real apps are listed as official. */
    val BRANDS = listOf(
        Brand("bKash", listOf("bkash", "বিকাশ"), setOf("com.bKash.customerapp")),
        Brand("Nagad", listOf("nagad", "নগদ"), setOf("com.konasl.nagad")),
        Brand("Rocket", listOf("dbbl", "রকেট", "rocket wallet", "rocket pay"), setOf("com.dbbl.mbs.apps.main")),
        Brand("City Bank", listOf("citytouch", "city bank"), setOf("com.thecitybank.citytouch")),
        Brand("Upay", listOf("upay", "উপায়"), emptySet()),
        Brand("Tap", listOf("trust axiata pay", "tap wallet"), emptySet()),
    )

    enum class Level { FAKE_LIKELY, NOT_FROM_STORE, UNKNOWN_SAME_NAME }

    data class Finding(
        val packageName: String,
        val label: String,
        val brand: String,
        val level: Level,
    ) {
        val reason: String get() = when (level) {
            Level.FAKE_LIKELY -> "Calls itself $brand but is not the official $brand app and wasn't installed from a store. Don't enter your PIN or OTP here."
            Level.NOT_FROM_STORE -> "This is $brand's package name, but it wasn't installed from Play Store. A modified copy can steal your PIN. Reinstall it from Play Store."
            Level.UNKNOWN_SAME_NAME -> "Has $brand in its name and came from a store. It may be a merchant or helper app; check that you know it."
        }
    }

    /** Pure check, kept separate so it can be tested without a phone. */
    fun judge(pkg: String, label: String, fromStore: Boolean, isSystem: Boolean): Finding? {
        if (isSystem) return null
        val lower = label.lowercase()
        val brand = BRANDS.firstOrNull { pkg in it.official }
            ?: BRANDS.firstOrNull { b -> b.words.any { lower.contains(it) } }
            ?: return null
        return when {
            pkg in brand.official && fromStore -> null
            pkg in brand.official -> Finding(pkg, label, brand.name, Level.NOT_FROM_STORE)
            !fromStore -> Finding(pkg, label, brand.name, Level.FAKE_LIKELY)
            brand.official.isNotEmpty() -> Finding(pkg, label, brand.name, Level.UNKNOWN_SAME_NAME)
            else -> null
        }
    }

    fun run(context: Context): List<Finding> {
        val pm = context.packageManager
        val apps = try {
            pm.getInstalledApplications(0)
        } catch (e: Exception) {
            return emptyList()
        }
        return apps.mapNotNull { info ->
            if (info.packageName == context.packageName) return@mapNotNull null
            val label = try { pm.getApplicationLabel(info).toString() } catch (e: Exception) { info.packageName }
            val installer = SecurityCheck.installer(pm, info.packageName)
            val fromStore = installer == "com.android.vending" || installer in SecurityCheck.STORES
            val system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            judge(info.packageName, label, fromStore, system)
        }.sortedBy { it.level.ordinal }
    }

    @Suppress("unused")
    private fun PackageManager.safeLabel(pkg: String): String = try {
        getApplicationLabel(getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
}
