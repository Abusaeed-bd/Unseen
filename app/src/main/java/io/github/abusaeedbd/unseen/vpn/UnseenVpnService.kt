/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.service.quicksettings.TileService
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import androidx.core.content.ContextCompat
import io.github.abusaeedbd.unseen.R
import io.github.abusaeedbd.unseen.data.AppNames
import io.github.abusaeedbd.unseen.data.EventLog
import io.github.abusaeedbd.unseen.data.AppScanner
import io.github.abusaeedbd.unseen.data.TrackerInfo
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.SetupHelp
import io.github.abusaeedbd.unseen.data.Stats
import io.github.abusaeedbd.unseen.dns.Blocklist
import io.github.abusaeedbd.unseen.dns.DohClient
import io.github.abusaeedbd.unseen.dns.DnsAnswer
import io.github.abusaeedbd.unseen.dns.Category
import io.github.abusaeedbd.unseen.dns.DnsMessage
import io.github.abusaeedbd.unseen.dns.IpUdpPacket
import io.github.abusaeedbd.unseen.traffic.Connections
import io.github.abusaeedbd.unseen.traffic.Packets
import io.github.abusaeedbd.unseen.traffic.TrafficEngine
import io.github.abusaeedbd.unseen.ui.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

enum class Protection { OFF, ON, PAUSED }

/**
 * An on-device VPN that only sees DNS. Android is told the phone's DNS server is
 * 10.111.222.1, and only that address is routed into this VPN, so all other
 * traffic goes straight out as usual. Each DNS question is either answered
 * "blocked" (trackers, ads, scam sites) or passed on to a real DNS server.
 */
class UnseenVpnService : VpnService() {

    companion object {
        private const val TAG = "UnseenVpn"
        private const val ACTION_START = "io.github.abusaeedbd.unseen.START"
        private const val ACTION_STOP = "io.github.abusaeedbd.unseen.STOP"
        private const val ACTION_PAUSE = "io.github.abusaeedbd.unseen.PAUSE"
        private const val ACTION_RESUME = "io.github.abusaeedbd.unseen.RESUME"
        private const val EXTRA_MINUTES = "minutes"
        private const val EXTRA_AFTER_BOOT = "after_boot"

        private const val CHANNEL_STATUS = "shield"
        private const val OLD_CHANNEL_STATUS = "protection"
        private const val CHANNEL_ALERTS = "alerts"
        private const val NOTIFICATION_STATUS = 1
        private const val NOTIFICATION_TURNED_OFF = 2
        private const val NOTIFICATION_SCAM = 3
        private const val NOTIFICATION_STOPPED_BY_PHONE = 4
        private const val NOTIFICATION_UNUSUAL_BASE = 1000
        private const val NOTIFICATION_NEW_APP_BASE = 6000

        /** Browsers whose own "secure DNS" setting is respected (they break instead of falling back). */
        private val BROWSERS = setOf(
            "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary",
            "com.brave.browser", "org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.focus",
            "com.microsoft.emmx", "com.sec.android.app.sbrowser", "com.opera.browser", "com.opera.mini.native",
            "com.vivaldi.browser", "com.duckduckgo.mobile.android", "com.kiwibrowser.browser",
        )

        /** A gap longer than this between "still running" marks means the phone stopped Unseen. */
        private const val STOPPED_GAP_MS = 3 * 60_000L
        private const val HEARTBEAT_MS = 60_000L
        /** Longest gap between ticks still counted as protected (beyond this, something else happened). */
        private const val MAX_GAP_MS = 12 * 60 * 60_000L

        private const val TUN_ADDRESS = "10.111.222.2"
        private const val DNS_ADDRESS = "10.111.222.1"
        // Private (fd00::/8) IPv6 address for the interface in full traffic mode.
        private const val TUN_ADDRESS6 = "fd5e:7e1d:4c2a:1::2"
        private val UPSTREAM_DNS = listOf("1.1.1.1", "8.8.8.8")
        private const val UPSTREAM_TIMEOUT_MS = 4000

        private val _state = MutableStateFlow(Protection.OFF)
        val state: StateFlow<Protection> = _state.asStateFlow()

        /** When a pause ends (epoch millis), or 0. */
        private val _pausedUntil = MutableStateFlow(0L)
        val pausedUntil: StateFlow<Long> = _pausedUntil.asStateFlow()

        /** Android's "Always-on VPN" for Unseen, and its "Block connections without VPN" switch. */
        private val _alwaysOn = MutableStateFlow(false)
        val alwaysOn: StateFlow<Boolean> = _alwaysOn.asStateFlow()
        private val _lockdown = MutableStateFlow(false)
        val lockdown: StateFlow<Boolean> = _lockdown.asStateFlow()

        /** The running service, so the app can re-read Always-on when the user comes back from Settings. */
        @Volatile private var running: UnseenVpnService? = null

        /** Full traffic mode numbers while it runs, for the Export report; null when off. */
        fun trafficStats(): Map<String, Any?>? = running?.trafficStats()

        /** Re-reads Always-on and lockdown now (they can change in Android settings at any time). */
        fun refreshAlwaysOn() {
            running?.readAlwaysOn()
        }

        /** Starts protection, or re-applies settings (paused apps) if it is already on. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, intent(context, ACTION_START))
        }

        /** Started again after the phone restarted: a gap here is not the phone stopping Unseen. */
        fun startAfterBoot(context: Context) {
            ContextCompat.startForegroundService(context, intent(context, ACTION_START).putExtra(EXTRA_AFTER_BOOT, true))
        }

        fun stop(context: Context) {
            context.startService(intent(context, ACTION_STOP))
        }

        fun pause(context: Context, minutes: Int) {
            context.startService(intent(context, ACTION_PAUSE).putExtra(EXTRA_MINUTES, minutes))
        }

        fun resume(context: Context) {
            ContextCompat.startForegroundService(context, intent(context, ACTION_RESUME))
        }

        private fun intent(context: Context, action: String) =
            Intent(context, UnseenVpnService::class.java).setAction(action)
    }

    @Volatile
    private var tun: ParcelFileDescriptor? = null
    private var reader: Thread? = null
    private val workers: ExecutorService = Executors.newFixedThreadPool(16)
    private val handler = Handler(Looper.getMainLooper())
    private val autoResume = Runnable { resumeNow() }
    private val lastScamAlert = ConcurrentHashMap<String, Long>()

    /** Apps whose internet is cut off (read again whenever protection restarts). */
    @Volatile private var blockedApps: Set<String> = emptySet()

    /** Night block: these apps get no internet between [nightStart] and [nightEnd]. */
    @Volatile private var nightApps: Set<String> = emptySet()
    @Volatile private var nightStart = 0
    @Volatile private var nightEnd = 6 * 60
    @Volatile private var alertsOn = true
    @Volatile private var encryptedDns = true
    @Volatile private var cnameCheck = true
    /** Full traffic mode (experimental): every IPv4 connection comes through [engine]. */
    @Volatile private var fullTraffic = false
    @Volatile private var engine: TrafficEngine? = null
    private var watchOpened = 0
    private var watchConnected = 0
    private var badMinutes = 0
    private var lastTrafficRestart = 0L

    private fun isNight(): Boolean {
        val now = java.time.LocalTime.now()
        val m = now.hour * 60 + now.minute
        return if (nightStart <= nightEnd) m in nightStart until nightEnd else m >= nightStart || m < nightEnd
    }

    /**
     * Marks "still running" about every minute and counts protected minutes.
     *
     * While the screen is off Android delays these ticks (Doze), sometimes by hours, but the
     * filter keeps working the whole time. So each tick counts the real time since the last
     * one instead of a fixed minute.
     */
    @Volatile private var lastBeatAt = 0L
    private var carriedMs = 0L

    private val heartbeat = object : Runnable {
        override fun run() {
            val now = System.currentTimeMillis()
            Prefs.setLastAlive(this@UnseenVpnService, now)
            readAlwaysOn()
            if (fullTraffic) watchFullTraffic()
            val since = if (lastBeatAt == 0L) HEARTBEAT_MS else (now - lastBeatAt).coerceIn(0L, MAX_GAP_MS)
            lastBeatAt = now
            if (_state.value == Protection.ON) {
                carriedMs += since
                val minutes = (carriedMs / 60_000L).toInt()
                carriedMs -= minutes * 60_000L
                Stats.addProtectedMinutes(minutes)
            } else {
                carriedMs = 0L
            }
            handler.postDelayed(this, HEARTBEAT_MS)
        }
    }

    @Volatile private var mobileCheckedAt = 0L
    @Volatile private var onMobileCached = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                if (_state.value != Protection.OFF) EventLog.add(this, "Protection turned off")
                Prefs.setWantOn(this, false)
                shutDown()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                if (_state.value == Protection.OFF) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                pauseFor(intent?.getIntExtra(EXTRA_MINUTES, 10) ?: 10)
                return START_STICKY
            }
            ACTION_RESUME -> {
                showStatus()
                if (!resumeNow()) return START_NOT_STICKY
                return START_STICKY
            }
            else -> {
                // ACTION_START, or Android restarting the service (intent == null)
                val wasOff = _state.value == Protection.OFF
                val afterBoot = intent?.getBooleanExtra(EXTRA_AFTER_BOOT, false) == true
                if (wasOff && !afterBoot) checkStoppedByPhone()
                showStatus()
                handler.removeCallbacks(autoResume)
                if (!establish()) {
                    shutDown()
                    return START_NOT_STICKY
                }
                if (wasOff) {
                    EventLog.add(
                        this,
                        when {
                            afterBoot -> "Protection turned on after the phone restarted"
                            intent == null -> "Protection turned on (restarted by Android)"
                            else -> "Protection turned on"
                        },
                    )
                }
                Prefs.setWantOn(this, true)
                startHeartbeat()
                showStatus()
                return START_STICKY
            }
        }
    }

    /** User switched the VPN off in phone settings, or another VPN app took over. */
    override fun onRevoke() {
        EventLog.add(this, "Protection turned off from phone settings or by another app", warning = true)
        Prefs.setWantOn(this, false)
        alertTurnedOff()
        shutDown()
    }

    private fun readAlwaysOn() {
        try {
            _alwaysOn.value = isAlwaysOn
            _lockdown.value = isLockdownEnabled
        } catch (e: Exception) {
            // Some phones don't answer; keep the last value.
        }
    }

    /** Scans each newly installed app for tracker SDKs and says what it found. */
    private var installWatcher: android.content.BroadcastReceiver? = null

    private fun registerInstallWatcher() {
        if (installWatcher != null) return
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return // updates, not new installs
                val pkg = intent.data?.schemeSpecificPart ?: return
                workers.execute {
                    try {
                        reportNewApp(pkg)
                    } catch (e: Exception) {
                        android.util.Log.w("Unseen", "Could not scan $pkg", e)
                    }
                }
            }
        }
        val filter = android.content.IntentFilter(Intent.ACTION_PACKAGE_ADDED).apply { addDataScheme("package") }
        try {
            ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            installWatcher = receiver
        } catch (e: Exception) {
            android.util.Log.w("Unseen", "Install watcher not registered", e)
        }
    }

    private fun reportNewApp(pkg: String) {
        if (pkg == packageName) return
        val sdks = AppScanner.scan(this, pkg)
        val name = AppNames.label(this, pkg)
        val bn = Prefs.language(this) == "bn"
        val nm = getSystemService(NotificationManager::class.java) ?: return
        alertChannel(nm)
        val title: String
        val text: String
        if (sdks.isEmpty()) {
            title = if (bn) "$name: কোনো পরিচিত ট্র্যাকার পাওয়া যায়নি" else "$name: no known trackers found"
            text = if (bn) "নতুন অ্যাপটার ভেতরে Unseen পরিচিত কোনো ট্র্যাকার বা বিজ্ঞাপন SDK পায়নি।"
            else "Unseen looked inside the new app and found no known tracker or ad SDKs."
        } else {
            val ads = sdks.count { it.kind == TrackerInfo.Kind.ADS }
            val list = sdks.joinToString(", ") { it.name }
            title = if (bn) "$name-এর ভেতরে ${sdks.size}টা ট্র্যাকার/বিজ্ঞাপন SDK" else "$name has ${sdks.size} tracker and ad SDKs built in"
            text = (if (bn) "পাওয়া গেছে: $list। " else "Found: $list. ") +
                (if (bn) "Unseen চালু থাকলে এগুলোর বেশিরভাগ আটকানো হবে।" else "Unseen blocks most of them while it's on.") +
                (if (ads >= 3) (if (bn) " অনেক বিজ্ঞাপন নেটওয়ার্ক আছে।" else " Lots of ad networks.") else "")
        }
        val open = PendingIntent.getActivity(
            this, 6,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIFICATION_NEW_APP_BASE + (pkg.hashCode() and 0xFFF), n)
        } catch (e: SecurityException) { }
        EventLog.add(this, "New app $name: ${if (sdks.isEmpty()) "no known trackers" else "${sdks.size} tracker/ad SDKs"}")
    }

    override fun onDestroy() {
        installWatcher?.let {
            try { unregisterReceiver(it) } catch (e: Exception) { }
        }
        installWatcher = null
        if (running === this) running = null
        handler.removeCallbacksAndMessages(null)
        // A normal stop: don't let the next start think the phone stopped Unseen.
        if (!Prefs.wantOn(this)) Prefs.setLastAlive(this, 0L)
        closeTun()
        workers.shutdownNow()
        setState(Protection.OFF)
        super.onDestroy()
    }

    private fun shutDown() {
        handler.removeCallbacks(autoResume)
        handler.removeCallbacks(heartbeat)
        Prefs.setLastAlive(this, 0L)
        closeTun()
        _pausedUntil.value = 0L
        setState(Protection.OFF)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun pauseFor(minutes: Int) {
        handler.removeCallbacks(autoResume)
        closeTun()
        _pausedUntil.value = System.currentTimeMillis() + minutes * 60_000L
        setState(Protection.PAUSED)
        showStatus()
        handler.postDelayed(autoResume, minutes * 60_000L)
        EventLog.add(this, "Protection paused for $minutes minutes")
    }

    private fun resumeNow(): Boolean {
        handler.removeCallbacks(autoResume)
        if (!establish()) {
            shutDown()
            return false
        }
        _pausedUntil.value = 0L
        showStatus()
        EventLog.add(this, "Protection resumed")
        return true
    }

    private fun setState(state: Protection) {
        _state.value = state
        try {
            TileService.requestListeningState(this, ComponentName(this, ProtectionTileService::class.java))
        } catch (e: Exception) {
            // Tile not added; nothing to refresh.
        }
    }

    @Synchronized
    private fun establish(): Boolean {
        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .addAddress(TUN_ADDRESS, 32)
            .addRoute(DNS_ADDRESS, 32)
            .addDnsServer(DNS_ADDRESS)
            .setBlocking(false)
            .setMetered(false)
            .setMtu(1500)

        blockedApps = Prefs.blockedApps(this)
        nightApps = if (Prefs.nightOn(this)) Prefs.nightApps(this) else emptySet()
        nightStart = Prefs.nightStart(this)
        nightEnd = Prefs.nightEnd(this)
        alertsOn = Prefs.alertsOn(this)
        encryptedDns = Prefs.encryptedDns(this)
        cnameCheck = Prefs.cnameCheck(this)
        fullTraffic = Prefs.fullTraffic(this)
        // Full traffic mode: all IPv4 traffic comes in, and IPv6 too when the network has it.
        // (On a network without IPv6, giving apps an IPv6 route would only make them wait.)
        if (fullTraffic) {
            builder.addRoute("0.0.0.0", 0)
            if (underlyingHasIpv6()) {
                try {
                    builder.addAddress(TUN_ADDRESS6, 64)
                    builder.addRoute("::", 0)
                } catch (e: IllegalArgumentException) {
                    // Some phones refuse IPv6 on the interface; IPv6 then goes out directly.
                }
            }
        }

        // Our own traffic (list downloads, upstream DNS) must not loop back into the VPN.
        val skip = Prefs.pausedApps(this) + packageName
        for (pkg in skip) {
            try {
                builder.addDisallowedApplication(pkg)
            } catch (e: PackageManager.NameNotFoundException) {
                // App is not installed; nothing to skip.
            }
        }

        val newTun = try {
            builder.establish()
        } catch (e: Exception) {
            Log.e(TAG, "Could not start VPN", e)
            null
        } ?: return false

        // Swap in the new interface first, then close the old one, so there is no gap.
        val oldTun = tun
        tun = newTun
        reader = Thread({ readLoop(newTun) }, "unseen-tun").apply { start() }
        try {
            oldTun?.close()
        } catch (e: IOException) {
            // ignore
        }
        running = this
        registerInstallWatcher()
        readAlwaysOn()
        setState(Protection.ON)
        return true
    }

    @Synchronized
    private fun closeTun() {
        try {
            tun?.close()
        } catch (e: IOException) {
            // ignore
        }
        tun = null
        reader?.interrupt()
        reader = null
    }

    private fun showStatus() {
        val nm = getSystemService(NotificationManager::class.java)
        // A minimum-importance channel: Android keeps the notification (required while
        // protecting) but folds it away and shows no extra icon in the status bar.
        nm?.deleteNotificationChannel(OLD_CHANNEL_STATUS)
        nm?.createNotificationChannel(
            NotificationChannel(CHANNEL_STATUS, "Shield status", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
            }
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val builder = Notification.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentIntent(open)
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
        if (_state.value == Protection.PAUSED) {
            val until = DateTimeFormatter.ofPattern("h:mm a")
                .format(Instant.ofEpochMilli(_pausedUntil.value).atZone(ZoneId.systemDefault()))
            val resume = PendingIntent.getForegroundService(
                this, 1, intent(this, ACTION_RESUME), PendingIntent.FLAG_IMMUTABLE
            )
            builder.setContentTitle("Unseen is paused")
                .setContentText("Protection comes back at $until")
                .addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(this, R.drawable.ic_stat_unseen), "Resume now", resume
                    ).build()
                )
        } else {
            builder.setContentTitle("Unseen is on")
                .setContentText("Blocking trackers, ads and scam sites on this phone")
        }
        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_STATUS, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_STATUS, notification)
        }
    }

    private fun alertChannel(nm: NotificationManager) {
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, "Alerts", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    private fun alertTurnedOff() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        alertChannel(nm)
        val open = PendingIntent.getActivity(
            this, 2, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentTitle("Unseen protection was turned off")
            .setContentText("Trackers are no longer blocked. Tap to turn it back on.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIFICATION_TURNED_OFF, n)
        } catch (e: SecurityException) {
            // Notifications not allowed.
        }
    }

    /** Tells the user why a page did not open: it was a scam or malware site. */
    private fun alertScam(domain: String, app: String) {
        val now = System.currentTimeMillis()
        val last = lastScamAlert[domain] ?: 0L
        if (now - last < 10 * 60_000L) return
        lastScamAlert[domain] = now
        val nm = getSystemService(NotificationManager::class.java) ?: return
        alertChannel(nm)
        val text = "Unseen blocked $domain in ${AppNames.label(this, app)}. " +
            "It is a known scam, phishing or malware site. Don't enter your PIN or password there."
        val n = Notification.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentTitle("Dangerous site blocked")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIFICATION_SCAM, n)
        } catch (e: SecurityException) {
            // Notifications not allowed.
        }
        EventLog.add(this, "Blocked dangerous site $domain", warning = true)
    }

    private fun isBrowser(uid: Int): Boolean {
        if (uid < 0) return false
        val pkg = AppNames.packageFor(this, uid)
        return pkg in BROWSERS
    }

    /** Tells the user once a day when an app suddenly tries far more than it usually does. */
    private fun checkUnusual(app: String) {
        if (!AppNames.isInstalled(this, AppNames.realPackage(app))) return
        val count = Stats.unusualCount(app) ?: return
        if (!Prefs.markAlerted(this, app)) return
        val nm = getSystemService(NotificationManager::class.java) ?: return
        alertChannel(nm)
        val name = AppNames.label(this, app)
        val bn = Prefs.language(this) == "bn"
        val title = if (bn) "$name অস্বাভাবিক বেশি চেষ্টা করছে" else "$name is unusually busy"
        val text = if (bn) {
            "আজ $name ${count} বার ট্র্যাকারে তথ্য পাঠানোর চেষ্টা করেছে, যা স্বাভাবিকের চেয়ে অনেক বেশি। " +
                "সব আটকানো হয়েছে। অ্যাপটা আপনি নিজে ইনস্টল না করে থাকলে বা চেনা না লাগলে আনইনস্টল করার কথা ভাবুন।"
        } else {
            "$name tried to reach trackers $count times today, far more than usual. Unseen blocked them all. " +
                "If you don't recognise this app or don't use it, consider uninstalling it."
        }
        val open = PendingIntent.getActivity(
            this, 5,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = Notification.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIFICATION_UNUSUAL_BASE + (app.hashCode() and 0xFFF), n)
        } catch (e: SecurityException) {
            // Notifications not allowed.
        }
        EventLog.add(this, "$name tried $count times today, far more than usual", warning = true)
    }

    private fun readLoop(pfd: ParcelFileDescriptor) {
        val input = FileInputStream(pfd.fileDescriptor)
        val output = FileOutputStream(pfd.fileDescriptor)
        val buf = ByteArray(32767)
        val poll = StructPollfd().apply {
            fd = pfd.fileDescriptor
            events = OsConstants.POLLIN.toShort()
        }
        val eng = if (fullTraffic) startEngine(output) else null
        try {
            // Stop when this interface is no longer the current one (closed or replaced).
            while (!Thread.currentThread().isInterrupted && tun === pfd) {
                // Wait up to 1 s for packets, so a closed or restarted interface is noticed quickly.
                if (Os.poll(arrayOf(poll), 1000) <= 0) continue
                if (poll.revents.toInt() and OsConstants.POLLNVAL != 0) return
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    val packet = IpUdpPacket.parse(buf, n)
                    if (packet != null && packet.dstPort == 53) {
                        // DNS, to Unseen or (in full traffic mode) to any server an app picked itself.
                        val query = buf.copyOfRange(packet.payloadOffset, packet.payloadOffset + packet.payloadLength)
                        handleQuery(packet, query, output)
                    } else {
                        eng?.handle(buf, n)
                    }
                }
            }
        } catch (e: Exception) {
            // The interface was closed: protection stopped or restarted.
        } finally {
            if (eng != null) {
                eng.stop()
                if (engine === eng) engine = null
            }
        }
    }

    private fun handleQuery(packet: IpUdpPacket.Udp, query: ByteArray, output: FileOutputStream) {
        val question = DnsMessage.parseQuery(query) ?: return
        try {
            // Apps that look up a private DNS-over-HTTPS server would send every later lookup
            // around Unseen. Saying "no such server" makes them fall back to normal DNS.
            // Browsers are left alone: Chrome only uses its own secure DNS when the person chose
            // a provider in its settings, and then it shows an error page instead of falling back.
            if (Blocklist.isDohBypass(question.name) && !isBrowser(ownerUid(packet))) {
                reply(packet, DnsMessage.blockedResponse(query, question), output)
                Stats.recordDohBlocked()
                return
            }
            val category = Blocklist.classify(question.name)
            if (category != null) {
                // Find the app first: once it gets the answer it closes its socket and
                // Android can no longer say who it was.
                val uid = ownerUid(packet)
                reply(packet, DnsMessage.blockedResponse(query, question), output)
                workers.execute {
                    // Counting must never take protection down with it.
                    try {
                        val app = appKey(uid, question.name)
                        val counted = Stats.recordBlocked(app, question.name, category, isOnMobile())
                        if (counted && category == Category.SCAM) alertScam(question.name, app)
                        if (counted && alertsOn) checkUnusual(app)
                    } catch (e: Exception) {
                        android.util.Log.w("Unseen", "Could not count a blocked request", e)
                    }
                }
                return
            }
            val night = nightApps
            val cutOff = if (night.isNotEmpty() && isNight()) blockedApps + night else blockedApps
            if (cutOff.isNotEmpty()) {
                val uid = ownerUid(packet)
                if (uid >= 0 && AppNames.packageFor(this, uid) in cutOff) {
                    // "Block internet" for this app: nothing it looks up can be found.
                    reply(packet, DnsMessage.blockedResponse(query, question), output)
                    return
                }
            }
            workers.execute { forward(packet, query, output) }
        } catch (e: RejectedExecutionException) {
            // Service is shutting down.
        }
    }

    private fun forward(packet: IpUdpPacket.Udp, query: ByteArray, output: FileOutputStream) {
        if (encryptedDns) {
            val answer = DohClient.resolve(query)
            if (answer != null) {
                // The answer's id must match the question's; DoH servers keep it, but be sure.
                answer[0] = query[0]
                answer[1] = query[1]
                if (!blockedAsCloaked(packet, query, answer, output)) {
                    rememberLookup(query, answer)
                    reply(packet, answer, output)
                }
                return
            }
        }
        for (server in UPSTREAM_DNS) {
            try {
                DatagramSocket().use { socket ->
                    protect(socket)
                    socket.soTimeout = UPSTREAM_TIMEOUT_MS
                    socket.send(DatagramPacket(query, query.size, InetAddress.getByName(server), 53))
                    val answer = ByteArray(4096)
                    val received = DatagramPacket(answer, answer.size)
                    socket.receive(received)
                    val bytes = answer.copyOf(received.length)
                    if (!blockedAsCloaked(packet, query, bytes, output)) {
                        rememberLookup(query, bytes)
                        reply(packet, bytes, output)
                    }
                }
                return
            } catch (e: IOException) {
                // Try the next server.
            }
        }
    }

    /**
     * Cloaked trackers: the name looked harmless, but the answer says it is an alias (CNAME)
     * for a tracker or ad server. Then the app gets a blocked answer instead. True if blocked.
     */
    private fun blockedAsCloaked(packet: IpUdpPacket.Udp, query: ByteArray, answer: ByteArray, output: FileOutputStream): Boolean {
        if (!cnameCheck) return false
        val targets = try { DnsAnswer.cnameTargets(answer) } catch (e: Exception) { return false }
        if (targets.isEmpty()) return false
        val question = DnsMessage.parseQuery(query) ?: return false
        if (Blocklist.isAllowed(question.name)) return false
        for (target in targets) {
            val category = Blocklist.classify(target) ?: continue
            val uid = ownerUid(packet)
            reply(packet, DnsMessage.blockedResponse(query, question), output)
            try {
                val app = appKey(uid, target)
                Stats.recordBlocked(app, target, category, isOnMobile())
                Stats.recordCloaked()
            } catch (e: Exception) {
                android.util.Log.w("Unseen", "Could not count a cloaked tracker", e)
            }
            return true
        }
        return false
    }

    private fun reply(packet: IpUdpPacket.Udp, payload: ByteArray, output: FileOutputStream) {
        val response = IpUdpPacket.build(
            srcIp = packet.dstIp, dstIp = packet.srcIp,
            srcPort = packet.dstPort, dstPort = packet.srcPort,
            payload = payload,
        )
        try {
            synchronized(output) { output.write(response) }
        } catch (e: IOException) {
            // Interface closed meanwhile.
        }
    }

    /** Full traffic mode: which address belongs to which name, so connections show names. */
    private fun rememberLookup(query: ByteArray, answer: ByteArray) {
        if (!fullTraffic) return
        try {
            val name = DnsMessage.parseQuery(query)?.name ?: return
            Connections.rememberLookup(name, DnsAnswer.addresses(answer).filter { it != "0.0.0.0" && it != "0:0:0:0:0:0:0:0" })
        } catch (e: Exception) {
            // Only for display.
        }
    }

    private fun startEngine(output: FileOutputStream): TrafficEngine {
        val eng = TrafficEngine(object : TrafficEngine.Host {
            override fun protect(socket: java.net.Socket) = this@UnseenVpnService.protect(socket)
            override fun protect(socket: DatagramSocket) = this@UnseenVpnService.protect(socket)

            override fun write(packet: ByteArray) {
                try {
                    synchronized(output) { output.write(packet) }
                } catch (e: IOException) {
                    // Interface closed meanwhile.
                }
            }

            override fun opened(flow: TrafficEngine.Flow): Boolean {
                val uid = connectionOwner(flow)
                flow.uid = uid
                val pkg = AppNames.packageFor(this@UnseenVpnService, uid)
                flow.app = pkg
                val name = Connections.nameFor(flow.dstIp)
                flow.name = name
                flow.lookedUp = name != null
                // "Block internet" and night block also stop connections made without a lookup.
                val night = nightApps
                val cutOff = if (night.isNotEmpty() && isNight()) blockedApps + night else blockedApps
                if (pkg in cutOff) return false
                if (flow.name != null) {
                    Connections.opened(flow, lookedUp = true)
                    flow.counted = true
                }
                return true
            }

            override fun named(flow: TrafficEngine.Flow, name: String): Boolean {
                val category = Blocklist.classify(name) ?: return true
                // A tracker reached without a lookup Unseen could block: cut it here instead.
                val app = flow.app
                val uid = flow.uid
                workers.execute {
                    try {
                        Stats.recordBlocked(if (app != "unknown") app else appKey(uid, name), name, category, isOnMobile())
                    } catch (e: Exception) {
                        android.util.Log.w("Unseen", "Could not count a cut connection", e)
                    }
                }
                return false
            }

            override fun closed(flow: TrafficEngine.Flow) {
                Connections.closed(flow, flow.lookedUp, flow.counted, flow.cut)
            }
        })
        engine = eng
        watchOpened = 0
        watchConnected = 0
        eng.start()
        return eng
    }

    private fun connectionOwner(flow: TrafficEngine.Flow): Int {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return -1
        val protocol = if (flow.protocol == Packets.TCP) OsConstants.IPPROTO_TCP else OsConstants.IPPROTO_UDP
        return try {
            cm.getConnectionOwnerUid(
                protocol,
                InetSocketAddress(InetAddress.getByAddress(flow.src), flow.srcPort),
                InetSocketAddress(InetAddress.getByAddress(flow.dst), flow.dstPort),
            )
        } catch (e: Exception) {
            -1
        }
    }

    /**
     * Safety net for the experimental mode: if apps keep trying to connect but nothing gets
     * through while the phone itself is online, go back to the normal DNS-only mode.
     */
    private fun watchFullTraffic() {
        val eng = engine ?: return
        val opened = eng.tcpOpened.get()
        val connected = eng.tcpConnected.get()
        val newOpened = opened - watchOpened
        val newConnected = connected - watchConnected
        val distinct = eng.takeDistinctDestinations()
        watchOpened = opened
        watchConnected = connected
        // Several different servers must all fail: one app retrying one dead server (common at
        // night, when little else is running) is not a reason to switch the mode off.
        if (newOpened < 15 || distinct < 4 || newConnected > 0 || !underlyingNetworkWorks()) {
            badMinutes = 0
            return
        }
        // Two bad minutes in a row, and then only if Unseen itself can still reach the
        // internet. If it can't either, the network is down (Wi-Fi without internet, for
        // example) and turning the mode off would not help.
        if (++badMinutes < 2) return
        badMinutes = 0
        val details = "${newOpened} tried to ${distinct} servers, ${eng.tcpFailed.get()} failed in total" +
            (eng.lastError?.let { ", last error: " + it.take(80) } ?: "")
        workers.execute {
            if (!internetReachableDirectly()) return@execute
            handler.post {
                if (!fullTraffic || engine !== eng) return@post
                val now = System.currentTimeMillis()
                if (now - lastTrafficRestart > 30 * 60_000L) {
                    // First time: start the mode afresh once, which often clears it.
                    lastTrafficRestart = now
                    EventLog.add(this, "Full traffic mode restarted: connections weren't getting through ($details)", warning = false)
                } else {
                    Prefs.setFullTraffic(this, false)
                    EventLog.add(this, "Full traffic mode turned itself off: connections weren't getting through ($details)", warning = true)
                }
                establish()
            }
        }
    }

    /** Unseen's own connections skip the filter, so this tests the network itself. */
    private fun internetReachableDirectly(): Boolean {
        for (host in listOf("1.1.1.1", "8.8.8.8", "9.9.9.9")) {
            try {
                java.net.Socket().use { s ->
                    s.connect(InetSocketAddress(InetAddress.getByName(host), 443), 3000)
                    return true
                }
            } catch (e: IOException) {
                // Try the next one.
            }
        }
        return false
    }

    /** True when the network the phone uses has a public IPv6 address. */
    @Suppress("DEPRECATION")
    private fun underlyingHasIpv6(): Boolean = try {
        val cm = getSystemService(ConnectivityManager::class.java)
        cm.allNetworks.any { n ->
            val c = cm.getNetworkCapabilities(n) ?: return@any false
            if (c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return@any false
            cm.getLinkProperties(n)?.linkAddresses?.any { la ->
                val a = la.address
                a is java.net.Inet6Address && !a.isLinkLocalAddress && !a.isSiteLocalAddress && !a.isLoopbackAddress &&
                    (a.address[0].toInt() and 0xFE) != 0xFC   // not a private fd00::/8 address
            } == true
        }
    } catch (e: Exception) {
        false
    }

    @Suppress("DEPRECATION")
    private fun underlyingNetworkWorks(): Boolean = try {
        val cm = getSystemService(ConnectivityManager::class.java)
        cm.allNetworks.any { n ->
            val c = cm.getNetworkCapabilities(n) ?: return@any false
            !c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) && c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    } catch (e: Exception) {
        false
    }

    /** Numbers for the Export report. */
    fun trafficStats(): Map<String, Any?>? {
        val eng = engine ?: return null
        return mapOf(
            "tcpOpened" to eng.tcpOpened.get(),
            "tcpConnected" to eng.tcpConnected.get(),
            "tcpFailed" to eng.tcpFailed.get(),
            "udpFlows" to eng.udpFlows.get(),
            "refused" to eng.refused.get(),
            "cutByName" to eng.cutByName.get(),
            "openNow" to eng.sessionsNow,
            "lastError" to eng.lastError,
        )
    }

    /**
     * Which app asked: Android attributes DNS sockets to the app they were made for.
     * Some phones (seen on OPPO) sometimes don't answer the first time, so ask twice.
     */
    private fun ownerUid(packet: IpUdpPacket.Udp): Int {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return -1
        repeat(2) {
            val uid = try {
                cm.getConnectionOwnerUid(
                    OsConstants.IPPROTO_UDP,
                    InetSocketAddress(InetAddress.getByAddress(packet.srcIp), packet.srcPort),
                    InetSocketAddress(InetAddress.getByAddress(packet.dstIp), packet.dstPort),
                )
            } catch (e: Exception) {
                -1
            }
            if (uid >= 0) return uid
        }
        return -1
    }

    /**
     * The key a blocked request is counted under. When Android can't name the app, the
     * request goes to the only app that contacted the same server today, marked
     * "probably"; otherwise it stays "unknown".
     */
    private fun appKey(uid: Int, domain: String): String {
        val pkg = AppNames.packageFor(this, uid)
        if (pkg != "unknown") return pkg
        val guess = Stats.onlyAppFor(domain)
        Stats.recordUnattributed(guessed = guess != null)
        return if (guess != null) AppNames.PROBABLY + guess else "unknown"
    }

    /** True when the phone is on mobile data (no Wi-Fi or cable), checked at most every 15 s. */
    @Suppress("DEPRECATION") // allNetworks: the simplest way to see the networks under the VPN
    private fun isOnMobile(): Boolean {
        val now = System.currentTimeMillis()
        if (now - mobileCheckedAt < 15_000L) return onMobileCached
        val result = try {
            val cm = getSystemService(ConnectivityManager::class.java)
            var cellular = false
            var wifi = false
            cm?.allNetworks?.forEach { network ->
                val caps = cm.getNetworkCapabilities(network) ?: return@forEach
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return@forEach
                if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return@forEach
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                ) wifi = true
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) cellular = true
            }
            cellular && !wifi
        } catch (e: Exception) {
            false
        }
        onMobileCached = result
        mobileCheckedAt = now
        return result
    }

    private fun startHeartbeat() {
        handler.removeCallbacks(heartbeat)
        Prefs.setLastAlive(this, System.currentTimeMillis())
        lastBeatAt = System.currentTimeMillis()
        carriedMs = 0L
        handler.postDelayed(heartbeat, HEARTBEAT_MS)
    }

    /**
     * Unseen was meant to be on, but its last "still running" mark is old: the phone's
     * battery saving stopped it. Tell the user once, with how to prevent it.
     */
    private fun checkStoppedByPhone() {
        if (!Prefs.wantOn(this)) return
        val last = Prefs.lastAlive(this)
        if (last <= 0L) return
        val gap = System.currentTimeMillis() - last
        if (gap < STOPPED_GAP_MS) return
        val minutes = gap / 60_000L
        Prefs.setStoppedByPhone(this, System.currentTimeMillis(), minutes)
        EventLog.add(this, "Your phone stopped Unseen for ${SetupHelp.duration(minutes)} to save battery", warning = true)
        val nm = getSystemService(NotificationManager::class.java) ?: return
        alertChannel(nm)
        val open = PendingIntent.getActivity(
            this, 3,
            Intent(this, MainActivity::class.java).setAction(MainActivity.ACTION_KEEP_RUNNING),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "Your phone stopped Unseen for ${SetupHelp.duration(minutes)} to save battery. " +
            "Tap to keep it running."
        val n = Notification.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_unseen)
            .setContentTitle("Protection was off for a while")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(NOTIFICATION_STOPPED_BY_PHONE, n)
        } catch (e: SecurityException) {
            // Notifications not allowed.
        }
    }
}
