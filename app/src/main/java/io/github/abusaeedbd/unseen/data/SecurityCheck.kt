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

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import androidx.core.app.NotificationManagerCompat

/**
 * Finds apps that hold powerful access on this phone and marks the ones worth a look.
 * Everything is read on the phone; nothing is sent anywhere.
 *
 * The words are neutral on purpose: having this access is not proof of anything bad,
 * it is what an app *could* do.
 */
object SecurityCheck {

    enum class Access(val title: String, val canDo: String) {
        ACCESSIBILITY("Accessibility", "Can read your screen and tap for you, including sending messages"),
        DEVICE_ADMIN("Device admin", "Can lock the phone and stop itself from being uninstalled"),
        NOTIFICATIONS("Notification access", "Can read every notification, including OTP codes and bKash messages"),
        KEYBOARD("Keyboard", "Sees everything you type"),
    }

    enum class Risk { HIGH, CHECK, OK }

    data class Finding(
        val packageName: String,
        val label: String,
        val access: Set<Access>,
        val risk: Risk,
        val reasons: List<String>,
    )

    /** Phone makers' and well-known trusted packages that commonly hold this access. */
    private val TRUSTED_PREFIXES = listOf(
        "com.google.", "com.android.", "android", "com.samsung.", "com.sec.", "com.miui.", "com.xiaomi.",
        "com.coloros.", "com.oplus.", "com.oppo.", "com.heytap.", "com.oneplus.", "com.realme.", "com.vivo.", "com.iqoo.",
        "com.transsion.", "com.huawei.", "com.hihonor.", "com.nothing.", "com.motorola.", "com.microsoft.",
        "com.x8bit.bitwarden", "com.lastpass.", "com.agilebits.", "com.dashlane", "com.kpcrypto.", "keepass2android.",
        "net.dinglisch.android.tasker", "com.arlosoft.macrodroid",
    )

    private val SUSPICIOUS_WORDS = listOf(
        "flashlight", "torch", "cleaner", "booster", "battery saver", "wallpaper", "player", "free vpn",
        "system service", "system update", "update service", "security service", "google service",
    )

    /** Keyboards that sent requests to ad or analytics companies in the last 7 days. */
    private fun keyboardTalksToAds(pkg: String): Boolean =
        Stats.weekDomains(pkg).any {
            val kind = TrackerInfo.kindOf(it)
            kind == TrackerInfo.Kind.ADS || kind == TrackerInfo.Kind.ANALYTICS || kind == TrackerInfo.Kind.ATTRIBUTION
        }

    fun run(context: Context): List<Finding> {
        val pm = context.packageManager
        val access = HashMap<String, MutableSet<Access>>()
        fun add(pkg: String, a: Access) {
            if (pkg != context.packageName) access.getOrPut(pkg) { mutableSetOf() }.add(a)
        }

        try {
            context.getSystemService(AccessibilityManager::class.java)
                ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.forEach { add(it.resolveInfo.serviceInfo.packageName, Access.ACCESSIBILITY) }
        } catch (e: Exception) { }

        try {
            context.getSystemService(DevicePolicyManager::class.java)?.activeAdmins
                ?.forEach { add(it.packageName, Access.DEVICE_ADMIN) }
        } catch (e: Exception) { }

        try {
            NotificationManagerCompat.getEnabledListenerPackages(context).forEach { add(it, Access.NOTIFICATIONS) }
        } catch (e: Exception) { }

        try {
            context.getSystemService(InputMethodManager::class.java)?.enabledInputMethodList
                ?.forEach { add(it.packageName, Access.KEYBOARD) }
        } catch (e: Exception) { }

        val launchable = launchablePackages(context)
        return access.map { (pkg, set) -> judge(context, pm, pkg, set, pkg in launchable) }
            .sortedWith(compareBy<Finding> { it.risk.ordinal }.thenBy { it.label.lowercase() })
    }

    private fun judge(context: Context, pm: PackageManager, pkg: String, set: Set<Access>, hasIcon: Boolean): Finding {
        val label = AppNames.label(context, pkg)
        val info = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { null }
        val system = info != null && (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val trusted = system || TRUSTED_PREFIXES.any { pkg == it || pkg.startsWith(it) }
        val fromStore = installer(pm, pkg)?.let { it == "com.android.vending" || it in STORES } == true
        val name = label.lowercase()

        val reasons = mutableListOf<String>()
        var risk = Risk.OK
        val powerful = set.any { it != Access.KEYBOARD }

        if (!trusted) {
            if (powerful) {
                risk = Risk.CHECK
                reasons += "Make sure you know this app and why it needs this."
            }
            if (powerful && !fromStore) {
                risk = Risk.HIGH
                reasons += "Installed from outside the app store."
            }
            if (powerful && !hasIcon) {
                risk = Risk.HIGH
                reasons += "It has no icon on your home screen, so it is easy to miss."
            }
            if (powerful && SUSPICIOUS_WORDS.any { it in name }) {
                risk = Risk.HIGH
                reasons += "This kind of app doesn't normally need this access."
            }
            if (Access.KEYBOARD in set && keyboardTalksToAds(pkg)) {
                if (risk == Risk.OK) risk = Risk.CHECK
                reasons += "This keyboard contains ad and analytics services (seen by Unseen this week)."
            }
        }
        return Finding(pkg, label, set, risk, reasons)
    }

    /** Other app stores whose installs count as "from a store". */
    internal val STORES = setOf(
        "com.sec.android.app.samsungapps", "com.xiaomi.mipicks", "com.xiaomi.market", "com.heytap.market",
        "com.oppo.market", "com.vivo.appstore", "com.huawei.appmarket", "com.transsion.phonemaster",
        "com.amazon.venezia", "org.fdroid.fdroid",
    )

    @Suppress("DEPRECATION")
    internal fun installer(pm: PackageManager, pkg: String): String? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) pm.getInstallSourceInfo(pkg).installingPackageName
        else pm.getInstallerPackageName(pkg)
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun launchablePackages(context: Context): Set<String> = try {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        context.packageManager.queryIntentActivities(launcher, 0).map { it.activityInfo.packageName }.toSet()
    } catch (e: Exception) {
        emptySet()
    }
}
