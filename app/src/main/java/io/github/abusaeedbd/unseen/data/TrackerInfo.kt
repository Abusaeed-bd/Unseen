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

import io.github.abusaeedbd.unseen.dns.Category

/** Who runs a tracker domain and what it does, in plain, neutral words for the user. */
object TrackerInfo {

    /** What kind of service a domain is. Decides the label and the data-saved estimate. */
    enum class Kind {
        /** Serves ads (requests, images, videos). */
        ADS,
        /** Records how the app is used. */
        ANALYTICS,
        /** Tracks which ad made you install or open an app. */
        ATTRIBUTION,
        /** Records the screen and taps. */
        SESSION,
        /** Crash and error reports. */
        CRASH,
        /** The phone maker's own data collection and ads. */
        MAKER,
        /** Anything else that is on a public blocking list. */
        OTHER,
    }

    data class Tracker(val company: String, val purpose: String, val kind: Kind)

    private const val ADS = "Shows ads and records which ads you see"
    private const val ANALYTICS = "Records how you use the app: taps, screens, time spent"
    private const val ATTRIBUTION = "Records which ad made you install or open the app"
    private const val SESSION = "Records your screen and taps inside the app"
    private const val CRASH = "Sends crash reports and app usage data"
    private const val MAKER = "The phone maker's own data collection and ads"

    private fun ads(company: String) = Tracker(company, ADS, Kind.ADS)
    private fun analytics(company: String, purpose: String = ANALYTICS) = Tracker(company, purpose, Kind.ANALYTICS)
    private fun attribution(company: String) = Tracker(company, ATTRIBUTION, Kind.ATTRIBUTION)
    private fun session(company: String) = Tracker(company, SESSION, Kind.SESSION)
    private fun crash(company: String) = Tracker(company, CRASH, Kind.CRASH)
    private fun maker(company: String) = Tracker(company, MAKER, Kind.MAKER)

    private val bySuffix: Map<String, Tracker> = mapOf(
        // Google
        "google-analytics.com" to analytics("Google Analytics"),
        "analytics.google.com" to analytics("Google Analytics"),
        "app-measurement.com" to analytics("Google Firebase Analytics"),
        "firebaselogging-pa.googleapis.com" to analytics("Google Firebase"),
        "firebaselogging.googleapis.com" to analytics("Google Firebase"),
        "googletagmanager.com" to analytics("Google Tag Manager"),
        "gvt2.com" to analytics("Google (Chrome)", "Sends Chrome's connection and network reports to Google"),
        "crashlytics.com" to crash("Google Crashlytics"),
        "crashlyticsreports-pa.googleapis.com" to crash("Google Crashlytics"),
        "googleadservices.com" to ads("Google Ads"),
        "googlesyndication.com" to ads("Google AdSense"),
        "googletagservices.com" to ads("Google Ad Manager"),
        "doubleclick.net" to ads("Google DoubleClick"),
        "2mdn.net" to ads("Google DoubleClick"),
        "liftoff-creatives.io" to ads("Liftoff"),
        "adsmoloco.com" to ads("Moloco"),
        "beacon.qq.com" to analytics("Tencent Beacon"),
        "stats.wp.com" to analytics("WordPress.com Stats"),
        "pixel.wp.com" to analytics("WordPress.com Stats"),
        "quantcount.com" to ads("Quantcast"),
        "go-mpulse.net" to analytics("Akamai mPulse"),
        "buysellads.net" to ads("BuySellAds"),
        "conductrics.com" to analytics("Conductrics (A/B testing)"),
        "cquotient.com" to analytics("Salesforce Commerce Cloud"),
        "vidoomy.com" to ads("Vidoomy"),
        "pixel.spotify.com" to Tracker("Spotify Pixel", "Spotify's ad-measurement pixel on websites", Kind.ATTRIBUTION),
        "pixel-static.spotify.com" to Tracker("Spotify Pixel", "Spotify's ad-measurement pixel on websites", Kind.ATTRIBUTION),
        "sstats.adobe.com" to analytics("Adobe Analytics"),
        "zenmxapps.com" to Tracker("MX Player", "Ad and feature settings server for MX Player", Kind.ADS),
        "adservice.google.com" to ads("Google Ads"),
        "ogads-pa.googleapis.com" to ads("Google Ads"),
        "fundingchoicesmessages.google.com" to ads("Google Ads"),
        "admob.com" to ads("Google AdMob"),
        // Meta, TikTok / ByteDance
        "an.facebook.com" to ads("Meta Audience Network"),
        "connect.facebook.net" to analytics("Meta Pixel"),
        "pixel.facebook.com" to analytics("Meta Pixel"),
        "analytics.tiktok.com" to analytics("TikTok Analytics"),
        "analytics-sg.tiktok.com" to analytics("TikTok Analytics"),
        "ads.tiktok.com" to ads("TikTok Ads"),
        "pangleglobal.com" to ads("Pangle (ByteDance)"),
        "pangle.io" to ads("Pangle (ByteDance)"),
        "tiktokpangle.us" to ads("Pangle (ByteDance)"),
        "isnssdk.com" to analytics("ByteDance"),
        // Install and ad attribution
        "appsflyer.com" to attribution("AppsFlyer"),
        "appsflyersdk.com" to attribution("AppsFlyer"),
        "adjust.com" to attribution("Adjust"),
        "adjust.net.in" to attribution("Adjust"),
        "kochava.com" to attribution("Kochava"),
        "singular.net" to attribution("Singular"),
        "branch.io" to attribution("Branch"),
        "trk.pinterest.com" to attribution("Pinterest"),
        // Analytics
        "mixpanel.com" to analytics("Mixpanel"),
        "amplitude.com" to analytics("Amplitude"),
        "segment.io" to analytics("Segment"),
        "mparticle.com" to analytics("mParticle"),
        "flurry.com" to analytics("Flurry (Yahoo)"),
        "appmetrica.yandex.net" to analytics("Yandex AppMetrica"),
        "mc.yandex.ru" to analytics("Yandex Metrica"),
        "mobile.yandex.net" to ads("Yandex"),
        "clevertap-prod.com" to analytics("CleverTap"),
        "wzrkt.com" to analytics("CleverTap"),
        "moengage.com" to analytics("MoEngage"),
        "webengage.com" to analytics("WebEngage"),
        "hansel.io" to analytics("Hansel"),
        "onesignal.com" to analytics("OneSignal"),
        "pushengage.com" to analytics("PushEngage", "Sends website notifications and records who reads them"),
        "newrelic.com" to analytics("New Relic"),
        "nr-data.net" to analytics("New Relic"),
        "scorecardresearch.com" to analytics("Comscore"),
        "chartbeat.com" to analytics("Chartbeat"),
        "cloudflareinsights.com" to analytics("Cloudflare Web Analytics"),
        "sharethis.com" to analytics("ShareThis"),
        "moatads.com" to analytics("Moat (Oracle)"),
        "siftscience.com" to analytics("Sift", "Checks your device and behaviour to detect fraud"),
        "cookielaw.org" to Tracker("OneTrust", "Cookie-consent banner service", Kind.OTHER),
        "global.telemetry.insights.video.a2z.com" to analytics("Amazon", "Sends video playback data to Amazon"),
        // Session recording
        "hotjar.com" to session("Hotjar"),
        "hotjar.io" to session("Hotjar"),
        "smartlook.com" to session("Smartlook"),
        "uxcam.com" to session("UXCam"),
        "clarity.ms" to session("Microsoft Clarity"),
        // Microsoft
        "appcenter.ms" to analytics("Microsoft App Center"),
        "aria.microsoft.com" to analytics("Microsoft telemetry"),
        "events.data.microsoft.com" to analytics("Microsoft telemetry"),
        "vortex.data.microsoft.com" to analytics("Microsoft telemetry"),
        "telemetry.microsoft.com" to analytics("Microsoft telemetry"),
        "exp-tas.com" to analytics("Microsoft", "Tests app features on users and records results"),
        // X
        "ads-twitter.com" to ads("X (Twitter) Ads"),
        "ads-api.twitter.com" to ads("X (Twitter) Ads"),
        "analytics.twitter.com" to analytics("X (Twitter) Analytics"),
        // Crash reporting
        "bugsnag.com" to crash("Bugsnag"),
        "sentry.io" to crash("Sentry"),
        // Ad networks
        "applovin.com" to ads("AppLovin"),
        "applvn.com" to ads("AppLovin"),
        "unity3d.com" to ads("Unity Ads"),
        "ironsrc.com" to ads("ironSource"),
        "ironsrc.mobi" to ads("ironSource"),
        "supersonicads.com" to ads("ironSource"),
        "vungle.com" to ads("Vungle (Liftoff)"),
        "liftoff.io" to ads("Liftoff"),
        "chartboost.com" to ads("Chartboost"),
        "adcolony.com" to ads("AdColony"),
        "inmobi.com" to ads("InMobi"),
        "startapp.com" to ads("Start.io"),
        "start.io" to ads("Start.io"),
        "startappservice.com" to ads("Start.io"),
        "mintegral.com" to ads("Mintegral"),
        "mintegral.net" to ads("Mintegral"),
        "rayjump.com" to ads("Mintegral"),
        "smaato.net" to ads("Smaato"),
        "fyber.com" to ads("Fyber (DT Exchange)"),
        "inner-active.mobi" to ads("Fyber (DT Exchange)"),
        "tapjoy.com" to ads("Tapjoy"),
        "tapjoyads.com" to ads("Tapjoy"),
        "mopub.com" to ads("MoPub"),
        "bidmachine.io" to ads("BidMachine"),
        "yandexadexchange.net" to ads("Yandex Ads"),
        "adnxs.com" to ads("Xandr (Microsoft)"),
        "amazon-adsystem.com" to ads("Amazon Ads"),
        "criteo.com" to ads("Criteo"),
        "criteo.net" to ads("Criteo"),
        "pubmatic.com" to ads("PubMatic"),
        "rubiconproject.com" to ads("Magnite"),
        "openx.net" to ads("OpenX"),
        "taboola.com" to ads("Taboola"),
        "outbrain.com" to ads("Outbrain"),
        "quantserve.com" to ads("Quantcast"),
        "adsrvr.org" to ads("The Trade Desk"),
        "bidswitch.net" to ads("BidSwitch"),
        "casalemedia.com" to ads("Index Exchange"),
        "media.net" to ads("Media.net"),
        "yieldmo.com" to ads("Yieldmo"),
        "3lift.com" to ads("TripleLift"),
        "sharethrough.com" to ads("Sharethrough"),
        "teads.tv" to ads("Teads"),
        "anymind360.com" to ads("AnyMind"),
        "btloader.com" to ads("Blockthrough"),
        "id5-sync.com" to ads("ID5"),
        "tsyndicate.com" to ads("TrafficStars"),
        "adx.opera.com" to ads("Opera Ads"),
        "op-mobile.opera.com" to ads("Opera Ads"),
        // Phone makers
        "heytapmobi.com" to maker("OPPO / OnePlus / Realme (HeyTap)"),
        "allawnos.com" to maker("OPPO / OnePlus / Realme (ColorOS cloud)"),
        "heytapmobile.com" to maker("OPPO / OnePlus / Realme (HeyTap)"),
        "heytapdl.com" to maker("OPPO / OnePlus / Realme (HeyTap)"),
        "ad.intl.xiaomi.com" to maker("Xiaomi"),
        "adv.sec.intl.miui.com" to maker("Xiaomi"),
        "tracking.intl.miui.com" to maker("Xiaomi"),
        "data.mistat.intl.xiaomi.com" to maker("Xiaomi"),
        "samsungads.com" to maker("Samsung"),
    )

    /** What to tell the user about a blocked domain, using why it was blocked. */
    fun describe(domain: String, category: Category?): Tracker {
        val known = lookup(domain)
        return when (category) {
            Category.SCAM -> Tracker("Dangerous site", "Known scam, phishing or malware site", Kind.OTHER)
            Category.GAMBLING -> Tracker("Gambling site", "Betting or casino site", Kind.OTHER)
            Category.AD ->
                if (known !== UNKNOWN) known
                else Tracker("Ad or tracking server", "On public ad-blocking lists: shows ads or collects data about you", Kind.OTHER)
            else ->
                if (known === UNKNOWN && io.github.abusaeedbd.unseen.dns.Blocklist.isMakerTracker(domain)) {
                    Tracker("Phone maker", "Your phone's maker collects usage data through its own apps", Kind.MAKER)
                } else known
        }
    }

    private val UNKNOWN = Tracker("Tracker", "Collects data about you for ads or analytics", Kind.OTHER)

    /** True when we know which company runs this domain. */
    fun isKnown(domain: String): Boolean = lookup(domain) !== UNKNOWN

    /** The kind of a known domain, or null when we don't know who runs it. */
    fun kindOf(domain: String): Kind? = lookup(domain).takeIf { it !== UNKNOWN }?.kind

    fun lookup(domain: String): Tracker {
        var d = domain.lowercase().trimEnd('.')
        while (d.isNotEmpty()) {
            bySuffix[d]?.let { return it }
            val dot = d.indexOf('.')
            if (dot < 0) break
            d = d.substring(dot + 1)
        }
        return UNKNOWN
    }

    /**
     * A careful estimate of data a blocked request would have used. Ad servers send pictures
     * and videos; everything else is a small report. Kept low on purpose.
     */
    fun estimatedBytes(domain: String, category: Category): Long = when (category) {
        Category.AD -> if (kindOf(domain) == Kind.ADS) AD_SERVER_BYTES else SMALL_BYTES * 2
        Category.TRACKER -> if (kindOf(domain) == Kind.ADS) AD_SERVER_BYTES else SMALL_BYTES
        Category.SCAM, Category.GAMBLING -> 0L
    }

    const val AD_SERVER_BYTES = 20_000L
    const val SMALL_BYTES = 1_000L
}
