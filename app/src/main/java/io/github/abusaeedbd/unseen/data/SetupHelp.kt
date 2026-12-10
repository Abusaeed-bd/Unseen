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

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Some phones (Xiaomi, OPPO, Realme, Vivo, Tecno, Infinix…) stop apps in the background to
 * save battery, which also stops protection. This knows how to ask each of them to keep
 * Unseen running.
 */
object SetupHelp {

    enum class Brand(val title: String) {
        XIAOMI("Xiaomi, Redmi or POCO"),
        OPPO("OPPO, OnePlus or Realme"),
        VIVO("Vivo or iQOO"),
        TRANSSION("Tecno, Infinix or itel"),
        SAMSUNG("Samsung"),
        HUAWEI("Huawei or Honor"),
        OTHER("your phone"),
    }

    fun brand(): Brand {
        val m = (Build.MANUFACTURER + " " + Build.BRAND).lowercase()
        return when {
            listOf("xiaomi", "redmi", "poco").any { it in m } -> Brand.XIAOMI
            listOf("oppo", "oneplus", "realme").any { it in m } -> Brand.OPPO
            listOf("vivo", "iqoo").any { it in m } -> Brand.VIVO
            listOf("tecno", "infinix", "itel", "transsion").any { it in m } -> Brand.TRANSSION
            "samsung" in m -> Brand.SAMSUNG
            listOf("huawei", "honor").any { it in m } -> Brand.HUAWEI
            else -> Brand.OTHER
        }
    }

    /** Phones known to stop background apps on their own. */
    fun brandStopsApps(): Boolean = brand() != Brand.OTHER

    /** True when Android's own battery optimisation leaves Unseen alone. */
    fun ignoresBatteryOptimizations(context: Context): Boolean = try {
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
    } catch (e: Exception) {
        false
    }

    /** Asks Android to let Unseen run in the background (one tap: "Allow"). */
    @SuppressLint("BatteryLife") // A filter that must stay on is exactly the case this is for.
    fun batteryIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))

    /** The phone maker's own "auto start" / "background activity" screen, best first. */
    fun autoStartIntents(context: Context): List<Intent> {
        val list = mutableListOf<Intent>()
        fun component(pkg: String, cls: String) {
            list += Intent().setComponent(ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        when (brand()) {
            Brand.XIAOMI -> component("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
            Brand.OPPO -> {
                component("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
                component("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")
                component("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity")
                component("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
            }
            Brand.VIVO -> {
                component("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
                component("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")
            }
            Brand.TRANSSION -> component("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")
            Brand.HUAWEI -> component("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
            Brand.SAMSUNG, Brand.OTHER -> {}
        }
        // Always works: Unseen's own App info page (Battery → No restrictions / Allow background activity).
        list += appInfoIntent(context)
        return list
    }

    fun appInfoIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** The steps to show, in the words each phone uses. */
    fun steps(): List<String> = when (brand()) {
        Brand.XIAOMI -> listOf(
            "Turn on Autostart for Unseen",
            "Battery saver → No restrictions",
            "In Recent apps, hold Unseen and tap the lock",
        )
        Brand.OPPO -> listOf(
            "Allow Auto launch for Unseen",
            "Battery → Allow background activity",
            "In Recent apps, lock Unseen",
        )
        Brand.VIVO -> listOf(
            "Allow Unseen to run in the background",
            "Battery → High background power use: allow",
            "In Recent apps, lock Unseen",
        )
        Brand.TRANSSION -> listOf(
            "Phone Master → Auto-start: allow Unseen",
            "Battery → Unseen: No restrictions",
            "In Recent apps, lock Unseen",
        )
        Brand.SAMSUNG -> listOf(
            "Battery → Unrestricted",
            "Make sure Unseen is not in \"Sleeping apps\"",
        )
        Brand.HUAWEI -> listOf(
            "App launch → Unseen: Manage manually, all on",
            "Battery → allow running in the background",
        )
        Brand.OTHER -> listOf("Battery → Unrestricted / No restrictions")
    }

    /** "45 minutes", "3 h 10 min", "2 days". */
    fun duration(minutes: Long): String = when {
        minutes < 60 -> "$minutes minutes"
        minutes < 24 * 60 -> if (minutes % 60 == 0L) "${minutes / 60} h" else "${minutes / 60} h ${minutes % 60} min"
        else -> {
            val days = minutes / (24 * 60)
            if (days == 1L) "1 day" else "$days days"
        }
    }
}
