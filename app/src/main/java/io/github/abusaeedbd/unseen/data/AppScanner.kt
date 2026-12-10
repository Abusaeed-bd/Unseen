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
import java.io.File
import java.util.zip.ZipFile

/**
 * Looks inside an installed app for tracker and ad SDKs, without running it.
 *
 * An app's code (classes.dex) keeps the names of the libraries it was built with, such as
 * "Lcom/appsflyer/". Finding one means the SDK is built in; it doesn't prove it is used every
 * time. Read on the phone only.
 */
object AppScanner {

    data class Sdk(val name: String, val kind: TrackerInfo.Kind, val signatures: List<String>)

    val SDKS = listOf(
        Sdk("Google Firebase Analytics", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/google/firebase/analytics/")),
        Sdk("Google Crashlytics", TrackerInfo.Kind.CRASH, listOf("Lcom/google/firebase/crashlytics/", "Lcom/crashlytics/")),
        Sdk("Google AdMob", TrackerInfo.Kind.ADS, listOf("Lcom/google/android/gms/ads/")),
        Sdk("Meta (Facebook) SDK", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/facebook/appevents/")),
        Sdk("Meta Audience Network", TrackerInfo.Kind.ADS, listOf("Lcom/facebook/ads/")),
        Sdk("AppsFlyer", TrackerInfo.Kind.ATTRIBUTION, listOf("Lcom/appsflyer/")),
        Sdk("Adjust", TrackerInfo.Kind.ATTRIBUTION, listOf("Lcom/adjust/sdk/")),
        Sdk("Branch", TrackerInfo.Kind.ATTRIBUTION, listOf("Lio/branch/")),
        Sdk("Singular", TrackerInfo.Kind.ATTRIBUTION, listOf("Lcom/singular/sdk/")),
        Sdk("Kochava", TrackerInfo.Kind.ATTRIBUTION, listOf("Lcom/kochava/")),
        Sdk("Mixpanel", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/mixpanel/")),
        Sdk("Amplitude", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/amplitude/")),
        Sdk("Flurry", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/flurry/")),
        Sdk("CleverTap", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/clevertap/")),
        Sdk("MoEngage", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/moengage/")),
        Sdk("OneSignal", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/onesignal/")),
        Sdk("Microsoft App Center", TrackerInfo.Kind.ANALYTICS, listOf("Lcom/microsoft/appcenter/")),
        Sdk("Bugsnag", TrackerInfo.Kind.CRASH, listOf("Lcom/bugsnag/")),
        Sdk("Sentry", TrackerInfo.Kind.CRASH, listOf("Lio/sentry/")),
        Sdk("Unity Ads", TrackerInfo.Kind.ADS, listOf("Lcom/unity3d/ads/", "Lcom/unity3d/services/")),
        Sdk("AppLovin", TrackerInfo.Kind.ADS, listOf("Lcom/applovin/")),
        Sdk("ironSource", TrackerInfo.Kind.ADS, listOf("Lcom/ironsource/")),
        Sdk("InMobi", TrackerInfo.Kind.ADS, listOf("Lcom/inmobi/")),
        Sdk("Mintegral", TrackerInfo.Kind.ADS, listOf("Lcom/mbridge/")),
        Sdk("Pangle (TikTok ads)", TrackerInfo.Kind.ADS, listOf("Lcom/bytedance/sdk/openadsdk/")),
        Sdk("Vungle / Liftoff", TrackerInfo.Kind.ADS, listOf("Lcom/vungle/")),
        Sdk("Chartboost", TrackerInfo.Kind.ADS, listOf("Lcom/chartboost/")),
        Sdk("StartApp", TrackerInfo.Kind.ADS, listOf("Lcom/startapp/")),
        Sdk("Yandex Ads", TrackerInfo.Kind.ADS, listOf("Lcom/yandex/mobile/ads/")),
        Sdk("myTarget", TrackerInfo.Kind.ADS, listOf("Lcom/my/target/")),
        Sdk("Huawei Ads", TrackerInfo.Kind.ADS, listOf("Lcom/huawei/hms/ads/")),
    )

    /** Which SDKs appear in [dex]. Pure, for tests. */
    fun findIn(dex: ByteArray, found: MutableSet<Sdk> = mutableSetOf()): Set<Sdk> {
        for (sdk in SDKS) {
            if (sdk in found) continue
            if (sdk.signatures.any { contains(dex, it.toByteArray(Charsets.US_ASCII)) }) found.add(sdk)
        }
        return found
    }

    /** Scans every classes*.dex in the app's APK files. Empty if it can't be read. */
    fun scan(context: Context, packageName: String): Set<Sdk> {
        val info = try {
            context.packageManager.getApplicationInfo(packageName, 0)
        } catch (e: Exception) {
            return emptySet()
        }
        val files = listOfNotNull(info.sourceDir) + (info.splitSourceDirs?.toList() ?: emptyList())
        val found = mutableSetOf<Sdk>()
        for (path in files) {
            try {
                ZipFile(File(path)).use { zip ->
                    zip.entries().asSequence()
                        .filter { it.name.startsWith("classes") && it.name.endsWith(".dex") }
                        .forEach { entry ->
                            if (entry.size in 1..MAX_DEX_BYTES || entry.size < 0) {
                                val bytes = zip.getInputStream(entry).use { it.readBytes() }
                                findIn(bytes, found)
                            }
                        }
                }
            } catch (e: Exception) {
                // Unreadable split: skip it.
            }
            if (found.size == SDKS.size) break
        }
        return found
    }

    private const val MAX_DEX_BYTES = 64L * 1024 * 1024

    /** Simple byte search; dex files are a few MB, fine on a background thread. */
    internal fun contains(haystack: ByteArray, needle: ByteArray): Boolean {
        if (needle.isEmpty() || haystack.size < needle.size) return false
        val first = needle[0]
        val last = haystack.size - needle.size
        var i = 0
        while (i <= last) {
            if (haystack[i] == first) {
                var j = 1
                while (j < needle.size && haystack[i + j] == needle[j]) j++
                if (j == needle.size) return true
            }
            i++
        }
        return false
    }
}
