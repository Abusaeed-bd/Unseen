/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen.ui

import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.abusaeedbd.unseen.data.EventLog
import io.github.abusaeedbd.unseen.data.ListUpdater
import io.github.abusaeedbd.unseen.data.LookAlike
import io.github.abusaeedbd.unseen.data.PermissionAudit
import io.github.abusaeedbd.unseen.data.Edition
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.SafetyScore
import io.github.abusaeedbd.unseen.data.SecurityCheck
import io.github.abusaeedbd.unseen.data.SetupHelp
import io.github.abusaeedbd.unseen.dns.Blocklist
import io.github.abusaeedbd.unseen.vpn.Protection
import io.github.abusaeedbd.unseen.vpn.UnseenVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Works out the checklist; [refresh] re-reads everything (after returning from Android settings). */
@Composable
fun rememberSafetyChecks(refresh: Int): List<SafetyScore.Check>? {
    val context = LocalContext.current
    val state by UnseenVpnService.state.collectAsStateWithLifecycle()
    val alwaysOn by UnseenVpnService.alwaysOn.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { UnseenVpnService.refreshAlwaysOn() }
    val lastUpdated by ListUpdater.lastUpdated.collectAsStateWithLifecycle()
    var risky by remember { mutableStateOf<Int?>(null) }
    var fakes by remember { mutableStateOf(0) }
    var stale by remember { mutableStateOf<Int?>(0) }
    LaunchedEffect(refresh) {
        withContext(Dispatchers.IO) {
            fakes = try {
                LookAlike.run(context).count { it.level != LookAlike.Level.UNKNOWN_SAME_NAME }
            } catch (e: Exception) {
                0
            }
            stale = try {
                if (PermissionAudit.hasUsageAccess(context)) PermissionAudit.run(context).count { it.unusedLong } else null
            } catch (e: Exception) {
                0
            }
            risky = try {
                SecurityCheck.run(context).count { it.risk == SecurityCheck.Risk.HIGH }
            } catch (e: Exception) {
                0
            }
        }
    }
    val r = risky ?: return null
    val ageDays = if (lastUpdated > 0) ((System.currentTimeMillis() - lastUpdated) / 86_400_000L).toInt() else null
    return SafetyScore.checks(
        SafetyScore.Inputs(
            protectionOn = state == Protection.ON,
            alwaysOn = state == Protection.ON && alwaysOn,
            batteryFree = SetupHelp.ignoresBatteryOptimizations(context),
            scams = Prefs.blockScams(context),
            ads = Prefs.blockAds(context),
            adBlockingAvailable = Edition.adBlocking,
            gambling = Prefs.blockGambling(context),
            makerListExists = ListUpdater.makerListName() != null,
            maker = Prefs.blockMakerTracking(context),
            appLock = Prefs.lockEnabled(context),
            privateDnsStrict = isPrivateDnsStrict(context),
            riskyApps = r,
            listsAgeDays = ageDays,
            notifications = context.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() != false,
            fakeMoneyApps = fakes,
            dohBlocked = Prefs.blockDoh(context),
            encryptedDns = Prefs.encryptedDns(context),
            scamWatch = Prefs.scamWatch(context) &&
                androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName),
            staleApps = stale,
        )
    )
}

/** Overview card: the score and a way into the checklist. */
@Composable
fun SafetyScoreCard(onOpen: () -> Unit) {
    val checks = rememberSafetyChecks(0) ?: return
    val score = SafetyScore.score(checks)
    val todo = checks.count { !it.ok }
    Row(
        Modifier
            .fillMaxWidth()
            .glowCard()
            .clickable(role = Role.Button, onClickLabel = tr("Make my phone safe"), onClick = onOpen)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("Safety score").uppercase(), color = AccentSoft, fontSize = 11.sp, fontFamily = Mono, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(8.dp))
            Text(tr(SafetyScore.level(score)), color = if (score < 40) Danger else Fg, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                if (todo == 0) tr("All done") else tr("$todo to fix · tap to make your phone safe", "$todo টা ঠিক করা বাকি · চাপুন"),
                color = Label2,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.width(12.dp))
        DotText(score.toString(), dot = 5.dp, color = if (score >= 90) Accent else if (score < 40) Danger else Fg)
    }
}

/** "Make my phone safe": the score, one button for everything Unseen can do itself, then the rest. */
@Composable
fun SafeScreen(onBack: () -> Unit, actions: ScreenActions, onOpenPage: (String) -> Unit) {
    val context = LocalContext.current
    val hud = LocalHud.current
    var refresh by remember { mutableIntStateOf(0) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        UnseenVpnService.refreshAlwaysOn()
        refresh++
        onPauseOrDispose { }
    }
    BackHandler(onBack = onBack)
    val checks = rememberSafetyChecks(refresh)

    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar(tr("Make my phone safe"), onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (checks == null) {
                Text("…", color = Label2)
                return@Column
            }
            val score = SafetyScore.score(checks)
            Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                DotText(score.toString(), dot = 9.dp, color = if (score >= 90) Accent else if (score < 40) Danger else Fg)
                Spacer(Modifier.height(12.dp))
                Text(tr(SafetyScore.level(score)), color = Fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(tr("out of 100", "১০০-এর মধ্যে"), color = Label2, fontSize = 13.sp)
            }

            val todo = checks.filter { !it.ok }
            if (todo.any { it.fix == SafetyScore.Fix.IN_APP || it.fix == SafetyScore.Fix.TURN_ON || it.fix == SafetyScore.Fix.UPDATE_LISTS }) {
                PrimaryButton(tr("Fix everything Unseen can"), onClick = {
                    Prefs.setBlockScams(context, true)
                    Prefs.setBlockAds(context, true)
                    Prefs.setBlockGambling(context, true)
                    Prefs.setBlockMakerTracking(context, true)
                    Prefs.setBlockDoh(context, true)
                    if (!Prefs.encryptedDns(context)) {
                        Prefs.setEncryptedDns(context, true)
                        actions.appSettingsChanged()
                    }
                    actions.filtersChanged()
                    if (todo.any { it.fix == SafetyScore.Fix.UPDATE_LISTS }) ListUpdater.updateSoon(context)
                    if (todo.any { it.fix == SafetyScore.Fix.TURN_ON }) actions.turnOn()
                    EventLog.add(context, "Safety fixes applied")
                    hud(tr("Done"))
                    refresh++
                })
                IosFooter(tr("Turns on scam, ad, gambling and phone-maker blocking and starts protection. Steps that need Android's settings are listed below."))
            }

            Column {
                IosSectionHeader(if (todo.isEmpty()) tr("All done") else tr("Still to do"))
                IosGroup {
                    val ordered = checks.sortedBy { it.ok }
                    ordered.forEachIndexed { index, check ->
                        if (index > 0) IosHairline()
                        CheckRow(check) {
                            when (check.fix) {
                                SafetyScore.Fix.TURN_ON -> actions.turnOn()
                                SafetyScore.Fix.IN_APP -> {
                                    when (check.id) {
                                        "scams" -> Prefs.setBlockScams(context, true)
                                        "ads" -> Prefs.setBlockAds(context, true)
                                        "gambling" -> Prefs.setBlockGambling(context, true)
                                        "maker" -> Prefs.setBlockMakerTracking(context, true)
                                        "doh" -> Prefs.setBlockDoh(context, true)
                                        "encrypted" -> {
                                            Prefs.setEncryptedDns(context, true)
                                            actions.appSettingsChanged()
                                        }
                                    }
                                    actions.filtersChanged()
                                    if (check.id == "maker") ListUpdater.updateSoon(context)
                                    refresh++
                                }
                                SafetyScore.Fix.ALWAYS_ON -> actions.openVpnSettings()
                                SafetyScore.Fix.BATTERY -> actions.allowBackground()
                                SafetyScore.Fix.APP_LOCK -> actions.setAppLock(true) { refresh++ }
                                SafetyScore.Fix.PRIVATE_DNS -> actions.openNetworkSettings()
                                SafetyScore.Fix.SECURITY_CHECK -> onOpenPage("security")
                                SafetyScore.Fix.PERMISSIONS -> onOpenPage("permissions")
                                SafetyScore.Fix.SCAM_WATCH -> {
                                    Prefs.setScamWatch(context, true)
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (e: Exception) { }
                                }
                                SafetyScore.Fix.UPDATE_LISTS -> {
                                    ListUpdater.updateSoon(context)
                                    hud(tr("Updating lists", "তালিকা হালনাগাদ হচ্ছে"))
                                }
                                SafetyScore.Fix.NOTIFICATIONS -> {
                                    try {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (e: Exception) {
                                        actions.openAppInfo(context.packageName)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column {
                IosSectionHeader(tr("Stay safe"))
                AwarenessList(limit = 3)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("See all tips ›", "সব পরামর্শ দেখুন ›"),
                    color = AccentSoft,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable(role = Role.Button) { onOpenPage("aware") }
                        .padding(8.dp),
                )
            }
            if (Blocklist.makerSize > 0) {
                Text(
                    tr(
                        "Phone maker list: ${"%,d".format(Blocklist.makerSize)} addresses for ${SetupHelp.brand().title}, from hagezi's native tracker lists.",
                        "ফোন কোম্পানির তালিকা: ${SetupHelp.brand().title}-এর ${"%,d".format(Blocklist.makerSize)}টা ঠিকানা, hagezi-র native tracker তালিকা থেকে।",
                    ),
                    color = Label3,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun CheckRow(check: SafetyScore.Check, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(if (check.ok) Accent else if (check.weight >= 15) Danger else SoftWhite)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tr(check.title), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (!check.ok) Text(tr(check.why), color = Label2, fontSize = 12.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (check.ok) {
            Text(tr("Done"), color = Label3, fontSize = 12.sp, fontFamily = Mono)
        } else {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Fg)
                    .clickable(role = Role.Button, onClick = onFix)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(tr("Fix"), color = IosBlack, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The scam-awareness cards, all or the first [limit]. */
@Composable
fun AwarenessList(limit: Int = Int.MAX_VALUE) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AWARENESS_CARDS.take(limit).forEach { card ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Grouped)
                    .padding(18.dp)
            ) {
                Text(card.title, color = Fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(card.body, color = Label2, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
fun AwarenessScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar(tr("Stay safe"), onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                tr(
                    "Most scams in Bangladesh don't need hacking. They need you to trust the wrong message. These short tips cover the common ones.",
                    "বাংলাদেশে বেশিরভাগ প্রতারণায় হ্যাকিং লাগে না, লাগে ভুল মেসেজে বিশ্বাস করা। এই ছোট পরামর্শগুলো সাধারণ ফাঁদগুলো নিয়ে।",
                ),
                color = Label2,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            AwarenessList()
        }
    }
}
