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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.horizontalScroll
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.abusaeedbd.unseen.R
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import io.github.abusaeedbd.unseen.data.AppNames
import io.github.abusaeedbd.unseen.data.CrashLog
import io.github.abusaeedbd.unseen.data.EventLog
import io.github.abusaeedbd.unseen.data.ListUpdater
import io.github.abusaeedbd.unseen.data.Edition
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.PrivacyGrade
import io.github.abusaeedbd.unseen.data.Savings
import io.github.abusaeedbd.unseen.data.AppScanner
import io.github.abusaeedbd.unseen.data.SecurityCheck
import io.github.abusaeedbd.unseen.data.SetupHelp
import io.github.abusaeedbd.unseen.data.Stats
import io.github.abusaeedbd.unseen.data.TrackerInfo
import io.github.abusaeedbd.unseen.data.formatBytes
import io.github.abusaeedbd.unseen.dns.Blocklist
import io.github.abusaeedbd.unseen.dns.Category
import io.github.abusaeedbd.unseen.vpn.Protection
import io.github.abusaeedbd.unseen.vpn.UnseenVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ================================================================ shell

private enum class Tab(val title: String, val icon: Int) {
    Overview("Overview", R.drawable.ic_tab_overview),
    Apps("Apps", R.drawable.ic_tab_apps),
    Settings("Settings", R.drawable.ic_tab_settings),
}

@Composable
fun UnseenScreen(actions: ScreenActions) {
    val context = LocalContext.current
    var onboarded by remember { mutableStateOf(Prefs.onboarded(context)) }
    var tab by rememberSaveable { mutableStateOf(Tab.Overview) }
    var detailFor by rememberSaveable { mutableStateOf<String?>(null) }
    var showShare by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf<String?>(null) }   // "security" or "link"
    var showDataPack by remember { mutableStateOf(false) }
    var packVersion by remember { mutableIntStateOf(0) }

    var hud by remember { mutableStateOf<String?>(null) }
    var hudId by remember { mutableLongStateOf(0L) }
    LaunchedEffect(hudId) {
        if (hud != null) {
            delay(2200)
            hud = null
        }
    }
    val showHud: (String) -> Unit = { message ->
        hud = message
        hudId += 1
    }

    BackHandler(enabled = detailFor != null || page != null || tab != Tab.Overview) {
        when {
            page != null -> page = null
            detailFor != null -> detailFor = null
            else -> tab = Tab.Overview
        }
    }

    CompositionLocalProvider(LocalHud provides showHud) {
        Box(
            Modifier
                .fillMaxSize()
                .background(IosBlack)
                .safeDrawingPadding()
        ) {
            if (!onboarded) {
                Onboarding {
                    Prefs.setOnboarded(context)
                    onboarded = true
                }
            } else {
                val hazeState = remember { HazeState() }
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().haze(hazeState)) {
                        val pkg = detailFor
                        when {
                            page == "security" -> SecurityCheckScreen(onBack = { page = null }, actions = actions)
                            page == "link" -> LinkCheckScreen(onBack = { page = null })
                            page == "safe" -> SafeScreen(onBack = { page = null }, actions = actions, onOpenPage = { page = it })
                            page == "aware" -> AwarenessScreen(onBack = { page = "safe" })
                            page == "permissions" -> PermissionsScreen(onBack = { page = null }, actions = actions)
                            page == "night" -> NightScreen(onBack = { page = null }, actions = actions)
                            page == "earn" -> EarnScreen(onBack = { page = null })
                            page == "connections" -> ConnectionsScreen(onBack = { page = null }, onOpenApp = { detailFor = it })
                            Family.on && pkg == null -> FamilyHome(actions, onOpenPage = { page = it }, onShare = { showShare = true })
                            pkg != null -> AppDetailScreen(pkg, onBack = { detailFor = null }, actions = actions)
                            tab == Tab.Overview -> HomeScreen(
                                actions = actions,
                                onOpenApp = { detailFor = it },
                                onOpenSettings = { tab = Tab.Settings },
                                onShare = { showShare = true },
                                onOpenPage = { page = it },
                                onSetDataPack = { showDataPack = true },
                                packVersion = packVersion,
                            )
                            tab == Tab.Apps -> AppsScreen(onChanged = actions.appSettingsChanged, onOpenApp = { detailFor = it })
                            else -> SettingsScreen(actions, onOpenPage = { page = it }, onSetDataPack = { showDataPack = true })
                        }
                    }
                    if (detailFor == null && page == null && !Family.on) {
                        TabBar(tab, hazeState, Modifier.align(Alignment.BottomCenter)) { tab = it }
                    }
                }
            }
            if (actions.consentExplainer.value) {
                ConsentExplainer(onContinue = actions.continueToConsent, onDismiss = actions.dismissExplainer)
            }
            if (actions.keepRunning.value) KeepRunningSheet(actions)
            if (showDataPack) {
                DataPackSheet(onDismiss = { showDataPack = false }, onSaved = {
                    showDataPack = false
                    packVersion++
                    showHud("Saved")
                })
            }
            HudPill(hud, Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
            if (showShare) {
                ShareSheet(onDismiss = { showShare = false }, onShare = {
                    showShare = false
                    actions.share()
                })
            }
        }
    }
}

/** Room left under scrolling tab screens so the floating bar never hides the last row. */
private val TabBarSpace = 92.dp

/** Floating frosted-glass tab bar: icons only, the open tab sits in a violet circle. */
@Composable
private fun TabBar(current: Tab, hazeState: HazeState, modifier: Modifier = Modifier, onSelect: (Tab) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .padding(bottom = 12.dp)
            .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = IosBlack,
                    tint = HazeTint(Glass),
                    blurRadius = 28.dp,
                    noiseFactor = 0.08f,
                    fallbackTint = HazeTint(Glass.copy(alpha = 0.96f)),
                ),
            )
            .border(0.75.dp, GlassEdge, shape)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { item ->
            val active = item == current
            Box(
                Modifier
                    .size(width = 56.dp, height = 44.dp)
                    .clip(CircleShape)
                    .background(if (active) Accent else Color.Transparent)
                    .clickable(role = Role.Tab, onClickLabel = item.title) { onSelect(item) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(item.icon),
                    contentDescription = item.title,
                    tint = if (active) Color.White else Fg,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

// ================================================================ welcome

@Composable
private fun Onboarding(onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    if (step == 1) {
        BackHandler { step = 0 }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(16.dp))
            LargeTitle(tr("How free apps earn", "ফ্রি অ্যাপ কীভাবে আয় করে"))
            Text(
                tr("Four facts, so you know what Unseen stops.", "চারটা কথা, যাতে বুঝতে পারেন Unseen কী থামায়।"),
                color = Label2,
                fontSize = 15.sp,
            )
            Spacer(Modifier.height(24.dp))
            EarnPoints()
            Spacer(Modifier.height(24.dp))
            PrimaryButton(tr("Get started", "শুরু করুন"), onDone)
        }
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        DotText("UNSEEN", dot = 6.dp)
        Spacer(Modifier.height(12.dp))
        LargeTitle(tr("Welcome to Unseen", "Unseen-এ স্বাগতম"))
        Text(tr("Apps can't watch what they can't see.", "যা দেখা যায় না, অ্যাপ তা নজরে রাখতে পারে না।"), color = Label2, fontSize = 15.sp)
        Spacer(Modifier.height(28.dp))
        IosGroup {
            WelcomePoint(
                if (Edition.adBlocking) tr("Blocks trackers, ads and scam sites", "ট্র্যাকার, বিজ্ঞাপন আর প্রতারণার সাইট আটকায়")
                else tr("Blocks trackers and scam sites", "ট্র্যাকার আর প্রতারণার সাইট আটকায়"),
                tr("Inside all your apps, without turning off any permission. Your apps keep working.", "সব অ্যাপের ভেতরে, কোনো পারমিশন বন্ধ না করেই। অ্যাপগুলো ঠিকমতো চলে।"),
            )
            IosHairline(36.dp)
            WelcomePoint(tr("Nothing leaves your phone", "কিছুই ফোনের বাইরে যায় না"), tr("Unseen works on your phone only. No account, no servers, no ads.", "Unseen শুধু আপনার ফোনেই কাজ করে। কোনো অ্যাকাউন্ট, সার্ভার বা বিজ্ঞাপন নেই।"))
            IosHairline(36.dp)
            WelcomePoint(tr("You'll see a key icon at the top", "ওপরে একটা চাবির চিহ্ন দেখবেন"), tr("Android shows it whenever an app filters your connections. Here, it simply means Unseen is protecting you.", "কোনো অ্যাপ সংযোগ ফিল্টার করলে Android এটা দেখায়। এখানে এর মানে শুধু Unseen আপনাকে সুরক্ষা দিচ্ছে।"))
            IosHairline(36.dp)
            WelcomePoint(tr("Banking apps keep working", "ব্যাংকিং অ্যাপ চলতে থাকে"), tr("bKash, Nagad and Rocket are left out from the start, because they won't open while any filter like Unseen is on.", "bKash, Nagad আর Rocket শুরু থেকেই বাদ রাখা, কারণ Unseen-এর মতো ফিল্টার চালু থাকলে এগুলো খোলে না।"))
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(tr("Next", "পরের ধাপ"), { step = 1 })
    }
}

@Composable
private fun WelcomePoint(title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(Accent))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = Label2, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

// ================================================================ overview

@Composable
private fun HomeScreen(
    actions: ScreenActions,
    onOpenApp: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onShare: () -> Unit,
    onOpenPage: (String) -> Unit,
    onSetDataPack: () -> Unit,
    packVersion: Int,
) {
    val context = LocalContext.current
    val hud = LocalHud.current
    val state by UnseenVpnService.state.collectAsStateWithLifecycle()
    val pausedUntil by UnseenVpnService.pausedUntil.collectAsStateWithLifecycle()
    val today by Stats.today.collectAsStateWithLifecycle()
    val perApp by Stats.perApp.collectAsStateWithLifecycle()
    val perAppDomains by Stats.perAppDomains.collectAsStateWithLifecycle()
    val version by Stats.version.collectAsStateWithLifecycle()
    val week = remember(version) { Stats.week() }

    var crash by remember { mutableStateOf(CrashLog.read(context)) }
    var strictDns by remember { mutableStateOf(false) }
    var keepRunningCard by remember { mutableStateOf(false) }
    val monthTaka = remember(version, packVersion) { Savings.taka(context, Stats.mobileBytesThisMonth()) }
    LifecycleResumeEffect(Unit) {
        strictDns = actions.isPrivateDnsStrict()
        keepRunningCard = shouldShowKeepRunning(context)
        Stats.refresh()
        onPauseOrDispose { }
    }
    LaunchedEffect(state, actions.keepRunning.value) {
        strictDns = actions.isPrivateDnsStrict()
        keepRunningCard = shouldShowKeepRunning(context)
    }

    // Count down while paused.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        while (state == Protection.PAUSED) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(IosBlack)
            .verticalScroll(rememberScrollState())
            .padding(bottom = TabBarSpace)
    ) {
        // Header: settings button, then the dot wordmark
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Grouped)
                    .clickable(role = Role.Button, onClickLabel = "Settings", onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_tab_settings), contentDescription = "Settings", tint = Fg, modifier = Modifier.size(20.dp))
            }
        }
        DotText("UNSEEN", dot = 5.dp, modifier = Modifier.padding(start = 24.dp, top = 20.dp))

        Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            crash?.let { report ->
                CrashCard(report) {
                    CrashLog.clear(context)
                    crash = null
                }
            }
            if (strictDns) PrivateDnsWarning(actions.openNetworkSettings)
            if (keepRunningCard) KeepRunningCard(onOpen = actions.showKeepRunning)

            // The big protection pill
            ProtectionPill(
                state = state,
                countdown = if (state == Protection.PAUSED) countdown(pausedUntil - now) else null,
                onClick = {
                    when (state) {
                        Protection.OFF -> actions.turnOn()
                        Protection.ON -> actions.turnOff()
                        Protection.PAUSED -> {
                            actions.resume()
                            hud("Protection resumed")
                        }
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state != Protection.OFF) {
                    SmallPill(
                        text = if (state == Protection.PAUSED) tr("Resume") else tr("Pause 10m"),
                        icon = if (state == Protection.PAUSED) R.drawable.ic_play else R.drawable.ic_pause,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (state == Protection.PAUSED) {
                                actions.resume()
                                hud("Protection resumed")
                            } else actions.pause(10)
                        },
                    )
                }
                SmallPill(text = tr("Check link"), icon = R.drawable.ic_link, modifier = Modifier.weight(1f), onClick = { onOpenPage("link") })
            }
            if (state != Protection.OFF) {
                Text(
                    tr("Pause is handy for banking apps that won't open while Unseen is on."),
                    color = Label3,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            // Shortcuts to the tools people use most, so they don't have to dig in Settings.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickChip(tr("Security check")) { onOpenPage("security") }
                QuickChip(tr("Permissions", "অনুমতি")) { onOpenPage("permissions") }
                QuickChip(tr("Last night", "গত রাত")) { onOpenPage("night") }
                QuickChip(tr("Stay safe")) { onOpenPage("aware") }
                QuickChip(tr("Data pack", "ডেটা প্যাক"), onClick = onSetDataPack)
            }
        }

        Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SafetyScoreCard(onOpen = { onOpenPage("safe") })

            // Today
            val minutes = remember(version) { Stats.protectedMinutesToday() }
            Column {
                IosSectionHeader(tr("Today"))
                Box(Modifier.fillMaxWidth().glowCard()) {
                    Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f)) {
                                DotText(today.total.toString(), dot = 7.dp)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    if (minutes > 0) tr("blocked · ${SetupHelp.duration(minutes.toLong())} protected", "আটকানো · ${SetupHelp.duration(minutes.toLong())} সুরক্ষিত") else tr("blocked today"),
                                    color = AccentSoft,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            DotRing(fraction = minutes / minutesSinceMidnight().toFloat(), on = if (state == Protection.ON) Accent else SoftWhite)
                        }
                        Spacer(Modifier.height(18.dp))
                        IosHairline(0.dp)
                        Spacer(Modifier.height(14.dp))
                        Row {
                            MiniStat("%,d".format(today.trackers), tr("Trackers"), Modifier.weight(1f))
                            if (Edition.adBlocking) MiniStat("%,d".format(today.ads), tr("Ads"), Modifier.weight(1f))
                            MiniStat("%,d".format(today.scams), tr("Scam sites"), Modifier.weight(1f), if (today.scams > 0) Danger else Fg)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("About ${formatBytes(today.dataSavedBytes)} of data saved today", color = Fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text(
                            tr("Careful estimate: about 20 KB per blocked ad server, 1 KB per other request. Repeats within a minute count once."),
                            color = Label2,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }

            // Saved (light tile) + Security
            val securityCount by produceState<Int?>(null, Unit) {
                value = withContext(Dispatchers.IO) {
                    try {
                        SecurityCheck.run(context).count { it.risk != SecurityCheck.Risk.OK }
                    } catch (e: Exception) {
                        null
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Paper)
                        .clickable(role = Role.Button, onClickLabel = "Set data pack price", onClick = onSetDataPack)
                        .padding(18.dp)
                ) {
                    Text(tr("SAVED · MONTH", "এই মাসে সাশ্রয়"), color = PaperInk.copy(alpha = 0.6f), fontSize = 11.sp, fontFamily = Mono, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(10.dp))
                    if (monthTaka != null) {
                        DotText(Savings.format(monthTaka), dot = 4.dp, color = PaperInk)
                        Spacer(Modifier.height(8.dp))
                        Text(tr("mobile data at your pack's price, about"), color = PaperInk.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 16.sp)
                    } else {
                        Text(tr("See it in taka"), color = PaperInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(tr("Tap to add your data pack price"), color = PaperInk.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Grouped)
                        .clickable(role = Role.Button, onClickLabel = "Open security check") { onOpenPage("security") }
                        .padding(18.dp)
                ) {
                    val n = securityCount
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (n != null && n > 0) Danger else SoftWhite))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("SECURITY", "নিরাপত্তা"), color = Label2, fontSize = 11.sp, fontFamily = Mono, letterSpacing = 1.2.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            n == null -> tr("Security check")
                            n == 0 -> tr("Nothing risky found")
                            n == 1 -> tr("1 app worth a look", "১টা অ্যাপ দেখে নিন")
                            else -> tr("$n apps worth a look", "${n}টা অ্যাপ দেখে নিন")
                        },
                        color = Fg,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 22.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(tr("Open check ›"), color = Label2, fontSize = 12.sp)
                }
            }

            // Last 7 days
            IosGroup {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("LAST 7 DAYS", "গত ৭ দিন"), color = Label2, fontSize = 11.sp, fontFamily = Mono, letterSpacing = 1.2.sp)
                        Text(tr("%,d blocked".format(week.counts.total), "%,dটা আটকানো".format(week.counts.total)), color = Fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                        Text(
                            tr(
                                "${week.companies} ${if (week.companies == 1) "company" else "companies"} kept out · about ${formatBytes(week.counts.dataSavedBytes)} saved",
                                "${week.companies}টা কোম্পানি আটকানো · প্রায় ${formatBytes(week.counts.dataSavedBytes)} সাশ্রয়",
                            ),
                            color = Label2,
                            fontSize = 12.sp,
                        )
                    }
                    if (week.counts.total > 0) {
                        Spacer(Modifier.width(12.dp))
                        PillButton(tr("Share"), onShare, background = Elevated)
                    }
                }
                IosHairline()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onOpenPage("earn") }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tr("Why apps send this, and what it's used for", "অ্যাপ কেন এসব পাঠায়, আর কী কাজে লাগে"), color = AccentSoft, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Chevron()
                }
            }

            // Card 3: most tracker requests today
            Column {
                IosSectionHeader(tr("Who tried today"), trailing = if (perApp.isNotEmpty()) tr("Grade") else null)
                IosGroup {
                    val top = perApp.entries.sortedByDescending { it.value }.take(5)
                    if (top.isEmpty()) {
                        Text(
                            "Nothing blocked yet today. Use your apps as usual.",
                            color = Label2,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    top.forEachIndexed { index, (pkg, count) ->
                        val firstCompany = perAppDomains[pkg]?.entries?.maxByOrNull { it.value }?.key
                            ?.let { TrackerInfo.describe(it, Blocklist.categoryOf(it)).company }
                        TopAppRow(pkg, count, firstCompany, onClick = { onOpenApp(pkg) })
                        if (index < top.lastIndex) IosHairline(64.dp)
                    }
                }
                IosFooter(tr("Tap an app to see who it tried to send data to."))
            }
        }
    }
}

@Composable
private fun TopAppRow(pkg: String, count: Int, subtitle: String?, onClick: () -> Unit) {
    val context = LocalContext.current
    val grade by produceState<PrivacyGrade.Grade?>(null, pkg, count) {
        value = if (isRealAppKey(pkg)) withContext(Dispatchers.IO) { PrivacyGrade.of(context, pkg) } else null
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Show trackers", onClick = onClick)
            .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(pkg, 36.dp, 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(AppNames.label(context, pkg), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, color = Label2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        grade?.let { GradeBadge(it.letter, 24.dp, 7.dp) }
        Text("$count", color = Fg.copy(alpha = 0.88f), fontSize = 15.sp, fontFamily = Mono, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 40.dp))
        Spacer(Modifier.width(6.dp))
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Label3, modifier = Modifier.size(14.dp))
    }
}

/** The 84 dp protection pill: violet when on, dark when paused or off. */
@Composable
private fun ProtectionPill(state: Protection, countdown: String?, onClick: () -> Unit) {
    val on = state == Protection.ON
    val background by animateColorAsState(if (on) Accent else Grouped, tween(450), label = "pill")
    val motion = rememberInfiniteTransition(label = "pill-motion")
    // A soft light sweeping across the pill every few seconds while protection is on.
    val sweep by motion.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(2600, delayMillis = 1800, easing = LinearEasing)),
        label = "sweep",
    )
    // The ghost floats a little, and a ring breathes out from it.
    val float by motion.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float",
    )
    val ring by motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "ring",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(42.dp))
            .background(background)
            .drawWithContent {
                drawContent()
                if (on) {
                    val x = size.width * sweep
                    val band = size.width * 0.28f
                    drawRect(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                            start = androidx.compose.ui.geometry.Offset(x - band, 0f),
                            end = androidx.compose.ui.geometry.Offset(x + band, size.height),
                        )
                    )
                }
            }
            .clickable(
                role = Role.Button,
                onClickLabel = when (state) {
                    Protection.ON -> "Turn protection off"
                    Protection.PAUSED -> "Resume protection"
                    Protection.OFF -> "Turn protection on"
                },
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            if (on) {
                Box(
                    Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            scaleX = 1f + ring * 0.28f
                            scaleY = 1f + ring * 0.28f
                            alpha = (1f - ring) * 0.55f
                        }
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(if (on) Color.White else Elevated),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(if (on) R.drawable.ic_pill_ghost_on else R.drawable.ic_brand_ghost_plain),
                    contentDescription = null,
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer { translationY = if (on) float * density else 0f }
                        .alpha(if (on) 1f else 0.6f),
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
                label = "pill-title",
            ) { s ->
                Text(
                    when (s) {
                        Protection.ON -> tr("Protected")
                        Protection.PAUSED -> tr("Paused · ${countdown ?: ""}", "বিরতি · ${countdown ?: ""}")
                        Protection.OFF -> tr("Not protected")
                    },
                    color = if (s == Protection.ON) Color.White else Fg,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                when (state) {
                    Protection.ON -> tr("Tap to turn off")
                    Protection.PAUSED -> tr("Tap to resume now")
                    Protection.OFF -> tr("Tap to turn protection on")
                },
                color = (if (on) Color.White else Fg).copy(alpha = 0.65f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickChip(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Grouped)
            .border(0.75.dp, Hairline, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(text, color = Fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SmallPill(text: String, icon: Int?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Grouped)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = Fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier, color: Color = Fg) {
    Column(modifier) {
        Text(value, color = color, fontSize = 20.sp, fontFamily = Mono, fontWeight = FontWeight.Bold)
        Text(label, color = Label2, fontSize = 12.sp)
    }
}

/** The glowing button in the middle of Overview. */
@Composable
private fun ProtectionOrb(state: Protection, onClick: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulse.animateFloat(
        1f, 1.15f,
        infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale",
    )
    val pulseAlpha by pulse.animateFloat(
        0.42f, 0.12f,
        infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alpha",
    )
    Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
        if (state == Protection.ON) {
            Box(
                Modifier
                    .size(168.dp)
                    .scale(pulseScale)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.6f))
            )
        }
        val orb = when (state) {
            Protection.ON -> Modifier
                .shadow(36.dp, CircleShape, ambientColor = Accent, spotColor = Accent)
                .background(Brush.verticalGradient(listOf(Color(0xFF9D82FF), Color(0xFF7452F5))), CircleShape)
            Protection.PAUSED -> Modifier
                .shadow(24.dp, CircleShape, ambientColor = IosOrange, spotColor = IosOrange)
                .background(Color(0xFF2C2416), CircleShape)
                .border(1.dp, IosOrange.copy(alpha = 0.45f), CircleShape)
            Protection.OFF -> Modifier
                .background(Grouped, CircleShape)
                .border(1.dp, Fg.copy(alpha = 0.10f), CircleShape)
        }
        Box(
            Modifier
                .size(144.dp)
                .then(orb)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = when (state) {
                        Protection.ON -> "Turn protection off"
                        Protection.PAUSED -> "Resume protection"
                        Protection.OFF -> "Turn protection on"
                    },
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(if (state == Protection.ON) R.drawable.ic_brand_ghost_orb else R.drawable.ic_brand_ghost_plain),
                contentDescription = null,
                modifier = Modifier.size(56.dp).alpha(if (state == Protection.ON) 1f else 0.65f),
            )
        }
    }
}

// ================================================================ apps

private data class AppRow(val packageName: String, val label: String, val category: String)

@Composable
private fun AppsScreen(onChanged: () -> Unit, onOpenApp: (String) -> Unit) {
    val context = LocalContext.current
    val auth = LocalAuth.current
    val hud = LocalHud.current
    var apps by remember { mutableStateOf<List<AppRow>?>(null) }
    var paused by remember { mutableStateOf(Prefs.pausedApps(context)) }
    val cutOff = remember { Prefs.blockedApps(context) }
    var query by rememberSaveable { mutableStateOf("") }
    var segment by rememberSaveable { mutableStateOf("All") }
    val perApp by Stats.perApp.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadLaunchableApps(context) }
    }

    val list = apps
    val filtered = list.orEmpty().filter { app ->
        app.label.contains(query, ignoreCase = true) && when (segment) {
            "Protected" -> app.packageName !in paused
            "Paused" -> app.packageName in paused
            else -> true
        }
    }

    LazyColumn(Modifier.fillMaxSize().background(IosBlack)) {
        item {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.weight(1f)) { DotText("APPS", dot = 5.dp) }
                    if (list != null) {
                        Text(
                            "${list.count { it.packageName !in paused }} of ${list.size} protected",
                            color = Label2,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
                IosSearchField(query, "Search apps") { query = it }
                IosSegmented(listOf("All", "Protected", "Paused"), segment) { segment = it }
            }
        }
        if (list == null) {
            item {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }
            }
        } else {
            if (filtered.isEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        IosGroup {
                            Text(tr("No matching apps found."), color = Label2, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
                        }
                    }
                }
            }
        }
        itemsIndexed(filtered, key = { _, app -> app.packageName }) { index, app ->
            val isProtected = app.packageName !in paused
            Column(Modifier.padding(horizontal = 16.dp)) {
                AppListRow(
                    app = app,
                    isProtected = isProtected,
                    internetBlocked = app.packageName in cutOff,
                    blockedToday = perApp[app.packageName] ?: 0,
                    first = index == 0,
                    last = index == filtered.lastIndex,
                    onOpen = { onOpenApp(app.packageName) },
                    onToggle = { protect ->
                        val apply = {
                            Prefs.setPaused(context, app.packageName, paused = !protect)
                            paused = Prefs.pausedApps(context)
                            onChanged()
                            hud(if (protect) "${app.label} protected" else "${app.label} paused")
                        }
                        if (protect) apply() else auth("Pause protection for ${app.label}", apply)
                    },
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                IosFooter(tr("Banking apps like bKash, Nagad and Rocket are paused by default so they keep working."))
                Spacer(Modifier.height(TabBarSpace))
            }
        }
    }
}

/** One app in the list; rows are drawn as one rounded group across LazyColumn items. */
@Composable
private fun AppListRow(
    app: AppRow,
    isProtected: Boolean,
    internetBlocked: Boolean,
    blockedToday: Int,
    first: Boolean,
    last: Boolean,
    onOpen: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val grade by produceState<PrivacyGrade.Grade?>(null, app.packageName, blockedToday) {
        value = withContext(Dispatchers.IO) { PrivacyGrade.of(context, app.packageName) }
    }
    val shape = RoundedCornerShape(
        topStart = if (first) 16.dp else 0.dp, topEnd = if (first) 16.dp else 0.dp,
        bottomStart = if (last) 16.dp else 0.dp, bottomEnd = if (last) 16.dp else 0.dp,
    )
    Column(Modifier.fillMaxWidth().clip(shape).background(Grouped)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Show trackers", onClick = onOpen)
                .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app.packageName, 40.dp, 11.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    grade?.let {
                        Spacer(Modifier.width(8.dp))
                        GradeBadge(it.letter, 20.dp, 6.dp)
                    }
                }
                Text(
                    when {
                        !isProtected -> "Paused · Not filtered"
                        internetBlocked -> "Internet blocked · ${app.category}"
                        else -> "$blockedToday blocked today · ${app.category}"
                    },
                    color = if (isProtected) Label2 else IosOrange,
                    fontSize = 12.sp,
                    fontWeight = if (isProtected) FontWeight.Normal else FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            IosSwitch(checked = isProtected, onChange = onToggle)
        }
        if (!last) IosHairline(68.dp)
    }
}

// ================================================================ one app

@Composable
private fun AppDetailScreen(packageName: String, onBack: () -> Unit, actions: ScreenActions) {
    val context = LocalContext.current
    val auth = LocalAuth.current
    val hud = LocalHud.current
    val perAppDomains by Stats.perAppDomains.collectAsStateWithLifecycle()
    val domains = (perAppDomains[packageName] ?: emptyMap()).entries.sortedByDescending { it.value }
    val total = domains.sumOf { it.value }
    var paused by remember { mutableStateOf(packageName in Prefs.pausedApps(context)) }
    var allowed by remember { mutableStateOf(Prefs.allowedDomains(context)) }
    var internetBlocked by remember { mutableStateOf(packageName in Prefs.blockedApps(context)) }
    var nightBlocked by remember { mutableStateOf(packageName in Prefs.nightApps(context)) }
    var showHow by remember { mutableStateOf(false) }
    var confirmAllow by remember { mutableStateOf<String?>(null) }
    var undoDomain by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(undoDomain) {
        if (undoDomain != null) {
            delay(6000)
            undoDomain = null
        }
    }
    val isRealApp = isRealAppKey(packageName)
    val label = AppNames.label(context, packageName)
    val grade by produceState<PrivacyGrade.Grade?>(null, packageName, total) {
        value = if (isRealApp) withContext(Dispatchers.IO) { PrivacyGrade.of(context, packageName) } else null
    }

    fun setAllowed(domain: String, allow: Boolean) {
        Prefs.setAllowed(context, domain, allow)
        allowed = Prefs.allowedDomains(context)
        actions.filtersChanged()
        EventLog.add(context, if (allow) "Allowed $domain" else "Blocking $domain again", warning = allow)
    }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar(label, onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(packageName, 56.dp, 15.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(label, color = Fg, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(if (total == 1) "1 request blocked today" else "$total requests blocked today", color = Label2, fontSize = 13.sp)
                }
            }

            grade?.let { g ->
                IosGroup {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradeBadge(g.letter, 56.dp, 14.dp)
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("Privacy grade ${g.letter}", color = Fg, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                Text("Score ${g.score} / 100 · last 7 days", color = Label2, fontSize = 13.sp)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        IosHairline(0.dp)
                        Spacer(Modifier.height(12.dp))
                        LabelledLine("Tracker companies: ", if (g.companies.isEmpty()) tr("None detected") else g.companies.joinToString(", "))
                        Spacer(Modifier.height(4.dp))
                        LabelledLine("Has access to: ", if (g.permissions.isEmpty()) tr("No sensitive permissions") else g.permissions.joinToString(", "))
                        Row(
                            Modifier
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) { showHow = !showHow },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(tr("How is this calculated?"), color = AccentSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                painterResource(R.drawable.ic_chevron_down),
                                contentDescription = null,
                                tint = AccentSoft,
                                modifier = Modifier.size(14.dp).rotate(if (showHow) 180f else 0f),
                            )
                        }
                        if (showHow) {
                            Text(
                                PrivacyGrade.EXPLANATION,
                                color = Label2,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Elevated)
                                    .padding(12.dp),
                            )
                        }
                    }
                }
            }

            if (AppNames.isGuess(packageName)) {
                IosGroup {
                    Text(
                        "Android didn't say which app made these requests. They are shown under " +
                            "${AppNames.label(context, AppNames.realPackage(packageName)).removePrefix("Probably ")} " +
                            "because it was the only app that contacted the same servers today.",
                        color = Label2,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            if (isRealApp) {
                IosGroup {
                    IosSwitchRow(
                        title = if (paused) tr("Protection paused for this app") else tr("Protect this app"),
                        subtitle = if (paused) tr("Nothing is blocked for this app") else tr("Trackers, ads and scam sites are blocked"),
                        checked = !paused,
                    ) { protect ->
                        val apply = {
                            Prefs.setPaused(context, packageName, paused = !protect)
                            paused = !protect
                            if (!protect && internetBlocked) {
                                // A paused app skips Unseen completely, so it can't stay blocked.
                                Prefs.setInternetBlocked(context, packageName, false)
                                internetBlocked = false
                            }
                            actions.appSettingsChanged()
                            hud(if (protect) "$label protected" else "$label paused")
                        }
                        if (protect) apply() else auth(tr("Pause protection for this app"), apply)
                    }
                    IosHairline()
                    IosSwitchRow(
                        title = tr("Block internet for this app"),
                        subtitle = if (internetBlocked)
                            tr("This app can't reach the internet while Unseen is on. Good for offline games and tools.")
                        else tr("Cut this app off completely, for apps that don't need the internet."),
                        checked = internetBlocked,
                    ) { block ->
                        Prefs.setInternetBlocked(context, packageName, block)
                        internetBlocked = block
                        if (block && paused) {
                            Prefs.setPaused(context, packageName, false)
                            paused = false
                        }
                        actions.appSettingsChanged()
                        EventLog.add(context, if (block) "Internet blocked for $label" else "Internet allowed for $label")
                        hud(if (block) "Internet blocked for $label" else "Internet allowed for $label")
                    }
                    IosHairline()
                    IosSwitchRow(
                        title = tr("Block at night"),
                        subtitle = if (Prefs.nightOn(context))
                            "No internet ${clock(Prefs.nightStart(context))}–${clock(Prefs.nightEnd(context))}. Change the hours in Settings → Night block."
                        else tr("Turn on Night block in Settings for this to work."),
                        checked = nightBlocked,
                    ) { block ->
                        Prefs.setNightBlocked(context, packageName, block)
                        nightBlocked = block
                        if (block && !Prefs.nightOn(context)) {
                            Prefs.setNight(context, true, Prefs.nightStart(context), Prefs.nightEnd(context))
                        }
                        actions.appSettingsChanged()
                        hud(if (block) "$label blocked at night" else "$label allowed at night")
                    }
                }
                if (internetBlocked) {
                    IosFooter(tr("Apps already connected may keep working until you close and reopen them."))
                }
            }

            if (isRealAppKey(packageName)) {
                val sdks by produceState<Set<AppScanner.Sdk>?>(null, packageName) {
                    value = withContext(Dispatchers.IO) { AppScanner.scan(context, AppNames.realPackage(packageName)) }
                }
                Column {
                    IosSectionHeader(tr("Built into this app"))
                    IosGroup {
                        val list = sdks
                        Column(Modifier.padding(16.dp)) {
                            when {
                                list == null -> Text(tr("Looking inside the app…"), color = Label2, fontSize = 13.sp)
                                list.isEmpty() -> Text(tr("No known tracker or ad SDKs found inside this app."), color = Label2, fontSize = 13.sp)
                                else -> {
                                    Text(
                                        "${list.size} tracker and ad ${if (list.size == 1) "SDK" else "SDKs"} found in the app's code",
                                        color = Fg,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    list.sortedBy { it.name }.forEach { sdk ->
                                        Text(
                                            "· ${sdk.name}  ${sdk.kind.name.lowercase()}",
                                            color = if (sdk.kind == TrackerInfo.Kind.ADS) AccentSoft else Label2,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    IosFooter(tr("Built in doesn't mean it runs every time. Unseen blocks what it can see these SDKs trying to reach."))
                }
            }

            Column {
                IosSectionHeader(tr("Unseen stopped this app from contacting"))
                IosGroup {
                    if (domains.isEmpty()) {
                        Text(
                            tr("No tracker requests recorded for this app today."),
                            color = Label2,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                        )
                    }
                    domains.forEachIndexed { index, (domain, count) ->
                        val category = Blocklist.categoryOf(domain)
                        val info = TrackerInfo.describe(domain, category)
                        val isAllowed = domain.lowercase() in allowed || Blocklist.isAllowed(domain)
                        DomainRow(
                            title = info.company,
                            description = info.purpose,
                            domain = domain,
                            count = count,
                            dangerous = category == Category.SCAM,
                            allowed = isAllowed,
                            onToggleAllow = {
                                if (isAllowed) {
                                    setAllowed(domain, false)
                                    hud("Blocking $domain again")
                                } else {
                                    confirmAllow = domain
                                }
                            },
                        )
                        if (index < domains.lastIndex) IosHairline()
                    }
                }
            }
        }
    }
    undoDomain?.let { domain ->
        UndoBar(
            "Allowed $domain",
            onUndo = {
                setAllowed(domain, false)
                undoDomain = null
                hud("Blocking $domain again")
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    confirmAllow?.let { domain ->
        ConfirmDialog(
            title = tr("Allow this site?"),
            text = "$domain will no longer be blocked in any app. Only do this if something stopped working.",
            confirm = tr("Allow"),
            onConfirm = {
                confirmAllow = null
                auth("Allow $domain") {
                    setAllowed(domain, true)
                    undoDomain = domain
                }
            },
            onDismiss = { confirmAllow = null },
        )
    }
    }
}

@Composable
private fun DomainRow(
    title: String,
    description: String,
    domain: String,
    count: Int,
    dangerous: Boolean,
    allowed: Boolean,
    onToggleAllow: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = if (dangerous) IosOrange else Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (allowed) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(IosGreen.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Allowed", color = IosGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Text(description, color = Label2, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text("$count×", color = AccentSoft, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            domain,
            color = Fg.copy(alpha = 0.8f),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Elevated)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        )
        if (!dangerous) {
            Text(
                if (allowed) "Allowed · Block again" else "Allow this (if something broke)",
                color = AccentSoft,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onToggleAllow)
                    .padding(vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun LabelledLine(label: String, value: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Label2)) { append(label) }
            withStyle(SpanStyle(color = Fg, fontWeight = FontWeight.Medium)) { append(value) }
        },
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )
}

/** Frosted top bar with "‹ Back" and a centred title. */
@Composable
internal fun NavBar(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(IosBlack)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            Row(
                Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(20.dp))
                Text("Back", color = AccentSoft, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            Text(
                title,
                color = Fg,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.Center).widthIn(max = 200.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(Fg.copy(alpha = 0.12f)))
    }
}

// ================================================================ settings

@Composable
private fun SettingsScreen(actions: ScreenActions, onOpenPage: (String) -> Unit, onSetDataPack: () -> Unit) {
    val context = LocalContext.current
    var section by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = section != null) { section = null }
    val auth = LocalAuth.current
    val hud = LocalHud.current
    val scope = rememberCoroutineScope()
    val events by EventLog.events.collectAsStateWithLifecycle()
    val updating by ListUpdater.updating.collectAsStateWithLifecycle()
    val lastUpdated by ListUpdater.lastUpdated.collectAsStateWithLifecycle()
    val state by UnseenVpnService.state.collectAsStateWithLifecycle()
    val alwaysOn by UnseenVpnService.alwaysOn.collectAsStateWithLifecycle()
    val lockdown by UnseenVpnService.lockdown.collectAsStateWithLifecycle()

    var blockAds by remember { mutableStateOf(Prefs.blockAds(context)) }
    var fullTraffic by remember { mutableStateOf(Prefs.fullTraffic(context)) }
    var blockScams by remember { mutableStateOf(Prefs.blockScams(context)) }
    var blockGambling by remember { mutableStateOf(Prefs.blockGambling(context)) }
    var blockMaker by remember { mutableStateOf(Prefs.blockMakerTracking(context)) }
    var blockDoh by remember { mutableStateOf(Prefs.blockDoh(context)) }
    var encryptedDns by remember { mutableStateOf(Prefs.encryptedDns(context)) }
    var cnameCheck by remember { mutableStateOf(Prefs.cnameCheck(context)) }
    var scamWatch by remember { mutableStateOf(Prefs.scamWatch(context)) }
    var listenerOn by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        listenerOn = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        onPauseOrDispose { }
    }
    var nightOn by remember { mutableStateOf(Prefs.nightOn(context)) }
    var nightStart by remember { mutableStateOf(Prefs.nightStart(context)) }
    var nightEnd by remember { mutableStateOf(Prefs.nightEnd(context)) }
    var alertsOn by remember { mutableStateOf(Prefs.alertsOn(context)) }
    var lockOn by remember { mutableStateOf(Prefs.lockEnabled(context)) }
    var allowed by remember { mutableStateOf(Prefs.allowedDomains(context).sorted()) }
    var updateMessage by remember { mutableStateOf<String?>(null) }

    /** Turning a protection off asks for confirmation; turning it on never does. */
    fun toggle(on: Boolean, what: String, apply: (Boolean) -> Unit) {
        val run = {
            apply(on)
            actions.filtersChanged()
            EventLog.add(context, "$what turned ${if (on) "on" else "off"}", warning = !on)
            hud("$what ${if (on) "enabled" else "disabled"}")
        }
        if (on) run() else auth("Turn off $what", run)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(IosBlack)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = TabBarSpace),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (section == null) {
            DotText("SETTINGS", dot = 5.dp, modifier = Modifier.padding(start = 8.dp, top = 24.dp))
            IosGroup {
                SettingsMenuRow(
                    tr("Blocking", "আটকানো"),
                    tr("Trackers, ads, scams, gambling, allowed sites", "ট্র্যাকার, বিজ্ঞাপন, প্রতারণা, জুয়া, অনুমোদিত সাইট"),
                    R.drawable.ic_set_block,
                ) { section = "block" }
                IosHairline()
                SettingsMenuRow(
                    tr("Protection", "সুরক্ষা"),
                    tr("App lock, always on, night block, alerts", "অ্যাপ লক, সবসময় চালু, রাতের ব্লক, সতর্কবার্তা"),
                    R.drawable.ic_set_protect,
                ) { section = "protect" }
                IosHairline()
                SettingsMenuRow(
                    tr("Safety tools", "নিরাপত্তার টুল"),
                    tr("Safety score, permissions, tips, security check, links, data pack", "স্কোর, অনুমতি, পরামর্শ, নিরাপত্তা যাচাই, লিংক, ডেটা প্যাক"),
                    R.drawable.ic_set_tools,
                ) { section = "tools" }
                IosHairline()
                SettingsMenuRow(
                    tr("Look and language", "চেহারা আর ভাষা"),
                    tr("Dark, light, English, বাংলা", "ডার্ক, লাইট, English, বাংলা"),
                    R.drawable.ic_set_look,
                ) { section = "look" }
                IosHairline()
                SettingsMenuRow(
                    tr("Activity and your data", "কার্যকলাপ আর আপনার তথ্য"),
                    tr("What happened, export report, about Unseen", "কী ঘটেছে, রিপোর্ট এক্সপোর্ট, Unseen সম্পর্কে"),
                    R.drawable.ic_set_data,
                ) { section = "data" }
            }
        } else {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClickLabel = "Back") { section = null }
                    .padding(top = 16.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(22.dp))
                Text(tr("Settings"), color = AccentSoft, fontSize = 16.sp)
            }
            Text(
                when (section) {
                    "block" -> tr("Blocking", "আটকানো")
                    "protect" -> tr("Protection", "সুরক্ষা")
                    "tools" -> tr("Safety tools", "নিরাপত্তার টুল")
                    "look" -> tr("Look and language", "চেহারা আর ভাষা")
                    else -> tr("Activity and your data", "কার্যকলাপ আর আপনার তথ্য")
                },
                color = Fg,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = Mono,
                modifier = Modifier.padding(start = 4.dp),
            )
        }

        // Appearance
        if (section == "look") Column {
            IosSectionHeader(tr("Appearance"))
            val labels = mapOf("dark" to tr("Dark"), "light" to tr("Light"), "system" to tr("Same as phone"))
            IosSegmented(
                options = labels.values.toList(),
                selected = labels[Appearance.mode] ?: tr("Dark"),
                onSelect = { label ->
                    val mode = labels.entries.first { it.value == label }.key
                    Appearance.set(context, mode)
                },
            )
        }

        // Language
        if (section == "look") Column {
            IosSectionHeader(tr("Language"))
            IosSegmented(
                options = listOf("English", "বাংলা"),
                selected = if (Lang.bn) "বাংলা" else "English",
                onSelect = { label -> Lang.set(context, label == "বাংলা") },
            )
            IosFooter(tr("Bengali covers most screens. Company names and a few details stay in English.", "বেশিরভাগ স্ক্রিন এখন বাংলায়। কোম্পানির নাম আর কিছু খুঁটিনাটি ইংরেজিতে থাকবে।"))
        }

        // Simple mode
        if (section == "look") Column {
            IosSectionHeader(tr("Simple mode", "সহজ মোড"))
            IosGroup {
                IosSwitchRow(
                    tr("Simple mode for family", "পরিবারের জন্য সহজ মোড"),
                    tr(
                        "One big status and four big buttons, for parents or anyone new to phones. Leaving it asks for the app lock.",
                        "একটা বড় অবস্থা আর চারটা বড় বোতাম, বাবা-মা বা নতুন ব্যবহারকারীর জন্য। বন্ধ করতে অ্যাপ লক চাইবে।",
                    ),
                    Family.on,
                ) { on ->
                    Family.set(context, on)
                    if (on && !Prefs.lockEnabled(context)) {
                        hud(tr("Tip: turn on App lock so only you can leave simple mode", "পরামর্শ: অ্যাপ লক চালু করুন, যাতে শুধু আপনি সহজ মোড বন্ধ করতে পারেন"))
                    }
                }
            }
        }

        // What to block
        if (section == "block") Column {
            IosSectionHeader(tr("What to block"))
            IosGroup {
                IosSwitchRow(tr("Trackers"), "Always on. ${Blocklist.sizeOf(Category.TRACKER)} tracker services inside apps.", checked = true, enabled = false) { }
                if (Edition.adBlocking) {
                    IosHairline()
                    IosSwitchRow(tr("Ads"), listInfo(Blocklist.sizeOf(Category.AD), "ad and malware sites"), blockAds) { on ->
                        toggle(on, "Ad blocking") { Prefs.setBlockAds(context, it); blockAds = it }
                    }
                }
                IosHairline()
                IosSwitchRow(
                    tr("Scam & dangerous sites"),
                    listInfo(Blocklist.sizeOf(Category.SCAM), "phishing and malware sites") + " Also fake bKash and Nagad pages.",
                    blockScams,
                ) { on -> toggle(on, "Scam protection") { Prefs.setBlockScams(context, it); blockScams = it } }
                IosHairline()
                IosSwitchRow(tr("Gambling & betting sites"), listInfo(Blocklist.sizeOf(Category.GAMBLING), "gambling sites"), blockGambling) { on ->
                    toggle(on, "Gambling blocking") { Prefs.setBlockGambling(context, it); blockGambling = it }
                }
                IosHairline()
                IosSwitchRow(
                    tr("Encrypted lookups", "এনক্রিপ্টেড লুকআপ"),
                    tr(
                        "Sends the lookups Unseen lets through over HTTPS, so your mobile operator or Wi-Fi owner can't see or change which sites you visit. Uses normal DNS for a few minutes if it ever fails.",
                        "Unseen যে লুকআপগুলো যেতে দেয় সেগুলো HTTPS-এ পাঠায়, তাই মোবাইল অপারেটর বা Wi-Fi-এর মালিক দেখতে বা বদলাতে পারে না আপনি কোন সাইটে যাচ্ছেন। কখনো কাজ না করলে কয়েক মিনিট সাধারণ DNS ব্যবহার করে।",
                    ),
                    encryptedDns,
                ) { on ->
                    Prefs.setEncryptedDns(context, on)
                    encryptedDns = on
                    actions.appSettingsChanged()
                    EventLog.add(context, if (on) "Encrypted lookups turned on" else "Encrypted lookups turned off", warning = !on)
                }
                IosHairline()
                IosSwitchRow(
                    tr("Hidden trackers", "লুকানো ট্র্যাকার"),
                    tr(
                        "Some sites run a tracker under their own address. Unseen checks where each address really points and blocks the ones that lead to trackers.",
                        "কিছু সাইট নিজের ঠিকানার আড়ালে ট্র্যাকার চালায়। প্রতিটা ঠিকানা আসলে কোথায় যায় Unseen দেখে, ট্র্যাকারে গেলে আটকায়।",
                    ),
                    cnameCheck,
                ) { on ->
                    Prefs.setCnameCheck(context, on)
                    cnameCheck = on
                    actions.appSettingsChanged()
                }
                IosHairline()
                IosSwitchRow(
                    tr("Stop apps going around Unseen", "অ্যাপকে Unseen এড়াতে দেবে না"),
                    tr(
                        "Some apps use their own private DNS server (DNS-over-HTTPS) so nothing gets blocked. This turns those servers away. Browsers keep their own Secure DNS setting.",
                        "কিছু অ্যাপ নিজস্ব গোপন DNS সার্ভার ব্যবহার করে যাতে কিছুই আটকানো না যায়। এটা সেই সার্ভারগুলো বন্ধ করে। ব্রাউজারের নিজের Secure DNS সেটিং যেমন আছে থাকবে।",
                    ),
                    blockDoh,
                ) { on ->
                    toggle(on, "Private DNS bypass blocking") { Prefs.setBlockDoh(context, it); blockDoh = it }
                }
                if (ListUpdater.makerListName() != null) {
                    IosHairline()
                    IosSwitchRow(
                        "${SetupHelp.brand().title} tracking",
                        if (Blocklist.makerSize > 0) "${"%,d".format(Blocklist.makerSize)} addresses your phone's own apps use to send usage data to the maker."
                        else "Your phone's own apps send usage data to the maker. The list downloads with the others.",
                        blockMaker,
                    ) { on ->
                        toggle(on, "Phone maker blocking") {
                            Prefs.setBlockMakerTracking(context, it)
                            blockMaker = it
                            if (it && Blocklist.makerSize == 0) ListUpdater.updateSoon(context)
                        }
                    }
                }
            }
            Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    updateMessage ?: if (lastUpdated == 0L) tr("Lists not downloaded yet") else "Lists updated ${dayAndClock(lastUpdated)} · they update daily",
                    color = Label2,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                if (updating) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(14.dp), color = AccentSoft, strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Updating"), color = AccentSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(
                        tr("Update now"),
                        color = AccentSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) {
                                scope.launch {
                                    val ok = ListUpdater.updateAll(context)
                                    updateMessage = if (ok) null else tr("Update failed. Check your internet and try again.")
                                    actions.filtersChanged()
                                    hud(if (ok) "Blocklists updated" else "Update failed")
                                }
                            }
                            .padding(4.dp),
                    )
                }
            }
        }

        // Security
        if (section == "protect") Column {
            IosSectionHeader(tr("Security"))
            IosGroup {
                IosSwitchRow(
                    tr("App lock"),
                    if (Auth.deviceIsSecure(context))
                        tr("Ask for your fingerprint, face or PIN before protection can be turned off or apps paused.")
                    else tr("Set a screen lock on your phone first."),
                    checked = lockOn,
                    enabled = Auth.deviceIsSecure(context),
                ) { on -> actions.setAppLock(on) { result -> lockOn = result } }
            }
            Spacer(Modifier.height(12.dp))
            IosGroup {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Keep Unseen always on"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            state != Protection.ON -> tr("Turn protection on to check this setting.")
                            alwaysOn -> tr("Always-on is ON. Unseen comes back by itself if it is closed.")
                            else -> tr("Turn on Always-on so Unseen restarts by itself if someone closes it.")
                        },
                        color = if (state == Protection.ON && alwaysOn) IosGreen else Label2,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    Text(
                        buildAnnotatedString {
                            append("Android keeps this under \"VPN\" in Settings, the name it uses for any app that filters connections. There: tap the gear next to ")
                            withStyle(SpanStyle(color = Fg, fontWeight = FontWeight.Medium)) { append("Unseen") }
                            append(" → turn on ")
                            withStyle(SpanStyle(color = Fg, fontWeight = FontWeight.Medium)) { append("\"Always-on VPN\"") }
                            append(". Leave ")
                            withStyle(SpanStyle(color = IosOrange, fontWeight = FontWeight.Medium)) { append("\"Block connections without VPN\" OFF") }
                            append(", or your internet will stop.")
                        },
                        color = Label2,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                    if (lockdown) {
                        Text(
                            "\"Block connections without VPN\" is ON. Turn it off: Unseen only filters on your phone, so this setting cuts your internet.",
                            color = IosOrange,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button, onClick = actions.openVpnSettings)
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(tr("Open Android settings"), color = AccentSoft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Safety tools
        if (section == "tools") Column {
            IosSectionHeader(tr("Safety tools"))
            IosGroup {
                IosRow(onClick = { onOpenPage("safe") }, trailing = { Chevron() }) {
                    Text(tr("Make my phone safe"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Your safety score and one-tap fixes", "আপনার নিরাপত্তা স্কোর আর এক চাপে সমাধান"), color = Label2, fontSize = 12.sp)
                }
                IosHairline()
                IosRow(onClick = { onOpenPage("permissions") }, trailing = { Chevron() }) {
                    Text(tr("Permission clean-up", "অনুমতি পরিষ্কার"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        tr("Apps holding camera, location or contacts you don't use", "যে অ্যাপ ব্যবহার করেন না কিন্তু ক্যামেরা, লোকেশন বা কন্টাক্টের অনুমতি রেখেছে"),
                        color = Label2,
                        fontSize = 12.sp,
                    )
                }
                IosHairline()
                IosRow(onClick = { onOpenPage("aware") }, trailing = { Chevron() }) {
                    Text(tr("Stay safe"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Short tips on common scams in Bangladesh", "বাংলাদেশের সাধারণ প্রতারণা নিয়ে ছোট পরামর্শ"), color = Label2, fontSize = 12.sp)
                }
                IosHairline()
                IosRow(onClick = { onOpenPage("security") }, trailing = { Chevron() }) {
                    Text("Security check", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Apps that can read your screen, notifications or typing"), color = Label2, fontSize = 12.sp)
                }
                IosHairline()
                IosRow(onClick = { onOpenPage("link") }, trailing = { Chevron() }) {
                    Text(tr("Check a link"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Find out if a link is a known scam before opening it"), color = Label2, fontSize = 12.sp)
                }
                IosHairline()
                IosRow(onClick = actions.showKeepRunning, trailing = { Chevron() }) {
                    Text(tr("Keep Unseen running"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Stop your phone from turning protection off to save battery"), color = Label2, fontSize = 12.sp)
                }
                IosHairline()
                IosRow(onClick = onSetDataPack, trailing = { Chevron() }) {
                    Text(tr("Mobile data pack"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        if (Prefs.packPriceTaka(context) > 0) "৳${Prefs.packPriceTaka(context)} for ${Prefs.packGb(context)} GB · shows savings in taka"
                        else tr("Set your pack's price to see savings in taka"),
                        color = Label2,
                        fontSize = 12.sp,
                    )
                }
            }

            IosSectionHeader(tr("Experimental", "পরীক্ষামূলক"))
            IosGroup {
                IosSwitchRow(
                    tr("Full traffic mode", "পুরো ট্রাফিক মোড"),
                    tr(
                        "See every connection each app makes, also without a lookup. Can slow the internet. If connections stop getting through, it turns itself off.",
                        "প্রতিটা অ্যাপ কোথায় কোথায় যুক্ত হয় দেখুন, লুকআপ ছাড়া হলেও। ইন্টারনেট একটু ধীর হতে পারে। সংযোগ না গেলে নিজে থেকেই বন্ধ হয়ে যায়।",
                    ),
                    fullTraffic,
                ) { on ->
                    Prefs.setFullTraffic(context, on)
                    fullTraffic = on
                    if (!on) io.github.abusaeedbd.unseen.traffic.Connections.clear()
                    actions.appSettingsChanged()
                }
                if (fullTraffic) {
                    IosHairline()
                    IosRow(onClick = { onOpenPage("connections") }, trailing = { Chevron() }) {
                        Text(tr("Connections today", "আজকের সংযোগ"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(tr("Which app connected where", "কোন অ্যাপ কোথায় যুক্ত হয়েছে"), color = Label2, fontSize = 12.sp)
                    }
                }
            }
            IosFooter(
                tr(
                    "IPv4 only for now. Stays on your phone: Unseen makes each connection itself, nothing is sent anywhere else.",
                    "আপাতত শুধু IPv4। সব ফোনেই থাকে: Unseen নিজেই প্রতিটা সংযোগ তৈরি করে, অন্য কোথাও কিছু পাঠায় না।",
                ),
            )
        }

        // Night block
        if (section == "protect") Column {
            IosSectionHeader(tr("Night block"))
            IosGroup {
                IosSwitchRow(
                    tr("Block chosen apps at night", "রাতে বাছাই করা অ্যাপ বন্ধ"),
                    tr(
                        "${clock(nightStart)} to ${clock(nightEnd)}: the apps you pick get no internet. ${Prefs.nightApps(context).size} chosen.",
                        "${clock(nightStart)} থেকে ${clock(nightEnd)}: বাছাই করা অ্যাপে ইন্টারনেট থাকবে না। ${Prefs.nightApps(context).size}টা বাছাই করা।",
                    ),
                    nightOn,
                ) { on ->
                    Prefs.setNight(context, on, nightStart, nightEnd)
                    nightOn = on
                    actions.appSettingsChanged()
                    EventLog.add(context, if (on) "Night block turned on" else "Night block turned off")
                }
            }
            if (nightOn) {
                Spacer(Modifier.height(10.dp))
                val presets = listOf(0 to 6 * 60, 23 * 60 to 7 * 60, 22 * 60 to 6 * 60)
                val labels = presets.map { "${clock(it.first)}–${clock(it.second)}" }
                IosSegmented(
                    options = labels,
                    selected = labels.getOrElse(presets.indexOf(nightStart to nightEnd)) { labels[0] },
                    onSelect = { label ->
                        val (start, end) = presets[labels.indexOf(label)]
                        nightStart = start
                        nightEnd = end
                        Prefs.setNight(context, true, start, end)
                        actions.appSettingsChanged()
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            IosGroup {
                IosRow(onClick = { onOpenPage("night") }, trailing = { Chevron() }) {
                    Text(tr("Last night's data use", "গত রাতের ডেটা খরচ"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(tr("Which apps used the internet while you slept", "আপনি ঘুমানোর সময় কোন অ্যাপ ইন্টারনেট ব্যবহার করেছে"), color = Label2, fontSize = 12.sp)
                }
            }
            IosFooter(
                tr(
                    "Pick apps in each app's page: Apps → an app → Block at night. Good for games and social apps that keep you up.",
                    "অ্যাপ বাছাই করবেন প্রতিটা অ্যাপের পাতায়: Apps → একটা অ্যাপ → Block at night। গেম আর সোশ্যাল অ্যাপের জন্য কাজের।",
                )
            )
        }

        // Alerts
        if (section == "protect") Column {
            IosSectionHeader(tr("Alerts"))
            IosGroup {
                IosSwitchRow(
                    tr("Unusual app behaviour", "অস্বাভাবিক অ্যাপ আচরণ"),
                    tr(
                        "Tells you once a day when an app suddenly tries to reach trackers far more than usual.",
                        "কোনো অ্যাপ হঠাৎ স্বাভাবিকের চেয়ে অনেক বেশি ট্র্যাকারে যেতে চাইলে দিনে একবার জানাবে।",
                    ),
                    alertsOn,
                ) { on ->
                    Prefs.setAlertsOn(context, on)
                    alertsOn = on
                    actions.appSettingsChanged()
                }
                IosHairline()
                IosSwitchRow(
                    tr("Scam message warnings", "প্রতারণার মেসেজ সতর্কতা"),
                    tr(
                        "Warns when an SMS, WhatsApp or Messenger message asks for your OTP, says money was \"sent by mistake\", or has a scam link. Checked on your phone, never stored.",
                        "কোনো SMS, WhatsApp বা Messenger মেসেজে OTP চাইলে, \"ভুল করে টাকা পাঠিয়েছি\" বললে বা প্রতারণার লিংক থাকলে সতর্ক করবে। ফোনেই যাচাই হয়, কিছু রাখা হয় না।",
                    ),
                    scamWatch,
                ) { on ->
                    Prefs.setScamWatch(context, on)
                    scamWatch = on
                }
                if (scamWatch && !listenerOn) {
                    IosHairline()
                    IosRow(onClick = {
                        try {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) { }
                    }, trailing = { Chevron() }) {
                        Text(tr("Turn on Notification access for Unseen", "Unseen-এর জন্য Notification access চালু করুন"), color = AccentSoft, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            tr("Needed to see new messages. Unseen checks them on the phone and keeps nothing.", "নতুন মেসেজ দেখতে লাগবে। Unseen ফোনেই যাচাই করে, কিছুই রাখে না।"),
                            color = Label2,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Allowed sites
        if (section == "block") Column {
            IosSectionHeader(tr("Allowed sites"))
            IosGroup {
                if (allowed.isEmpty()) {
                    Text(tr("No custom allowed sites."), color = Label2, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                }
                allowed.forEachIndexed { index, domain ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(domain, color = Fg, fontFamily = FontFamily.Monospace, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(
                            tr("Block again"),
                            color = AccentSoft,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(role = Role.Button) {
                                    Prefs.setAllowed(context, domain, false)
                                    allowed = Prefs.allowedDomains(context).sorted()
                                    actions.filtersChanged()
                                    hud("Blocking $domain again")
                                }
                                .padding(4.dp),
                        )
                    }
                    if (index < allowed.lastIndex) IosHairline()
                }
            }
            IosFooter(tr("These are never blocked. Remove one to block it again."))
        }

        // Activity
        if (section == "data") Column {
            IosSectionHeader(tr("Activity"))
            IosGroup {
                val shown = events.take(10)
                if (shown.isEmpty()) {
                    Text(tr("Nothing yet."), color = Label2, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                }
                shown.forEachIndexed { index, event ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Box(
                            Modifier
                                .padding(top = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (event.warning) IosOrange else Accent)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(event.text, color = if (event.warning) IosOrange else Fg, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp)
                            Text(dayAndClock(event.time), color = Label2, fontSize = 12.sp)
                        }
                    }
                    if (index < shown.lastIndex) IosHairline(36.dp)
                }
            }
        }

        // Your data
        if (section == "data") Column {
            IosSectionHeader(tr("Your data"))
            IosGroup {
                IosRow(
                    onClick = {
                        actions.exportReport()
                        hud("Report ready to share")
                    },
                    trailing = {
                        Icon(painterResource(R.drawable.ic_share), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(18.dp))
                    },
                ) {
                    Text(tr("Export report"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        tr("A file with what Unseen blocked: per day, per hour, per app and per site, plus your settings."),
                        color = Label2,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            IosFooter(tr("It lists the apps you use and the trackers they contacted, not the websites you visit. Nothing leaves your phone unless you share the file."))
        }

        // About
        if (section == "data") Column {
            IosSectionHeader(tr("About"))
            IosGroup {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Unseen ${appVersion(context)}. Everything happens on your phone: no account, no servers, no analytics.",
                        color = Fg.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 17.sp,
                    )
                    Text(
                        "Lists: ads and gambling from StevenBlack/hosts (MIT). Phishing and malware sites from " +
                            "malware-filter by curben (CC BY-SA 4.0), built from OpenPhish, PhishTank and URLhaus data. " +
                            "Phone maker tracking from hagezi's native tracker lists (GPL-3.0).",
                        color = Label2,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Text(
                        tr("© 2026 Abu Saeed. Free software under GPL-3.0. Official builds only from github.com/Abusaeed-bd/Unseen."),
                        color = Label2,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
            IosGroup {
                SettingsMenuRow(
                    title = tr("Privacy policy", "প্রাইভেসি পলিসি"),
                    subtitle = tr("What stays on your phone, and what doesn't", "কী ফোনে থাকে, আর কী থাকে না"),
                    icon = R.drawable.ic_set_data,
                    onClick = {
                        val page = if (Lang.bn) "privacy-policy.bn.md" else "privacy-policy.md"
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Abusaeed-bd/Unseen/blob/main/docs/$page"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } catch (e: Exception) { }
                    },
                )
                IosHairline()
                SettingsMenuRow(
                    title = tr("Source code and official builds"),
                    subtitle = "github.com/Abusaeed-bd/Unseen",
                    icon = R.drawable.ic_link,
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Abusaeed-bd/Unseen/releases"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } catch (e: Exception) { }
                    },
                )
            }
        }
    }
}

// ================================================================ before Android's dialog

/**
 * Android's permission dialog says "VPN connection", which many people distrust.
 * This sheet explains, before that dialog, what Unseen actually does.
 */
@Composable
private fun ConsentExplainer(onContinue: () -> Unit, onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(onClickLabel = "Close", onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Grouped)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 5.dp).clip(RoundedCornerShape(50)).background(Fg.copy(alpha = 0.25f)))
            Spacer(Modifier.height(16.dp))
            Text("One quick step", color = Fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "Next, Android will ask to allow a \"VPN connection\". That is simply the name Android gives to any app " +
                    "that filters connections on your phone. Unseen is not a VPN service.",
                color = Label2,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(16.dp))
            IosGroup {
                TrustPoint("Stays on your phone", "Nothing is sent to any server. No account, no tracking.")
                IosHairline(36.dp)
                TrustPoint("Your location and IP don't change", "Websites and apps see you exactly as before.")
                IosHairline(36.dp)
                TrustPoint("Banking apps keep working", "bKash, Nagad and Rocket are left out from the start.")
                IosHairline(36.dp)
                TrustPoint("Open for anyone to check", "Unseen's code is public on GitHub.")
            }
            Text(
                "While Unseen is on, Android shows a small key icon at the top. That's normal.",
                color = Label2,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Continue", onContinue)
            Text(
                "Not now",
                color = AccentSoft,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun TrustPoint(title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(IosGreen))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = Label2, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

// ================================================================ share sheet

@Composable
private fun ShareSheet(onDismiss: () -> Unit, onShare: () -> Unit) {
    val context = LocalContext.current
    val week = remember { Stats.week() }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.7f))
            .clickable(onClickLabel = "Close", onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(Grouped)
                // Swallow taps so they don't reach the backdrop and close the sheet.
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 5.dp).clip(RoundedCornerShape(50)).background(Fg.copy(alpha = 0.25f)))
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Weekly Privacy Card", color = Fg, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("1080 × 1350 image · ready for Stories", color = Label2, fontSize = 12.sp)
                }
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Elevated)
                        .clickable(role = Role.Button, onClickLabel = "Close", onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = "Close", tint = Label2, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            val taka = Savings.taka(context, week.counts.mobileBytes)?.takeIf { it >= 1.0 }
            ShareCardPreview(
                total = week.counts.total,
                companies = week.companies,
                saved = if (taka != null) "~${Savings.format(taka)}" else "~${formatBytes(week.counts.dataSavedBytes)}",
                savedLabel = if (taka != null) "Mobile data saved" else "Data saved",
                version = appVersion(context),
            )
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Share Image", onShare, icon = R.drawable.ic_share)
        }
    }
}

@Composable
private fun ShareCardPreview(total: Int, companies: Int, saved: String, savedLabel: String, version: String) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 5f)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF191924), Color(0xFF09090D))))
            .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.36f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(900f, 150f), radius = 700f))
            .background(Brush.radialGradient(listOf(IosGreen.copy(alpha = 0.14f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(100f, 1100f), radius = 700f))
            .border(0.5.dp, Color.White.copy(alpha = 0.15f), shape)
            .padding(22.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(BrandInk).border(0.5.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.ic_brand_ghost), contentDescription = null, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Unseen", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Weekly Report", color = AccentSoft, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("LAST 7 DAYS", color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            Text("%,d".format(total), color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 58.sp)
            Text("Trackers & ads blocked", color = AccentSoft, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text("Stopped silently on-device before leaving this phone.", color = Label2, fontSize = 12.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("$companies", "Companies kept out", Color.White, Modifier.weight(1f))
                StatTile(saved, savedLabel, IosGreen, Modifier.weight(1f))
            }
            Spacer(Modifier.weight(1f))
            IosHairline(0.dp)
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("\"Apps can't watch what they can't see.\"", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, modifier = Modifier.weight(1f))
                Text("v$version", color = AccentSoft, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.5.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Label2, fontSize = 11.sp)
    }
}

// ================================================================ small pieces

@Composable
private fun CrashCard(report: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    IosGroup {
        Column(Modifier.padding(16.dp)) {
            Text("Unseen crashed last time", color = IosOrange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Copy this report and send it to the developer.", color = Label2, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Text(report.take(1500), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Label2)
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Copy report", { clipboard.setText(AnnotatedString(report)) }, background = Elevated, bordered = false)
                PillButton("Dismiss", onDismiss, background = Elevated, textColor = Label2, bordered = false)
            }
        }
    }
}

@Composable
private fun PrivateDnsWarning(openNetworkSettings: () -> Unit) {
    IosGroup {
        Column(Modifier.padding(16.dp)) {
            Text("Private DNS is on", color = IosOrange, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Your phone sends DNS straight to another provider, so Unseen can't block anything. " +
                    "Set Private DNS to Automatic or Off in Network settings.",
                color = Label2,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                Modifier
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = openNetworkSettings),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Open network settings", color = AccentSoft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(14.dp))
            }
        }
    }
}

private fun listInfo(size: Int, what: String): String =
    if (size == 0) "List downloads on first use. Needs internet once." else "%,d %s, updated daily.".format(size, what)

private fun appVersion(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
} catch (e: Exception) {
    ""
}

@Suppress("DEPRECATION") // queryIntentActivities(Intent, Int) is fine on every supported version
private fun loadLaunchableApps(context: Context): List<AppRow> {
    val pm = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(launcher, 0)
        .map { it.activityInfo.applicationInfo }
        .distinctBy { it.packageName }
        .filter { it.packageName != context.packageName }
        .map { info ->
            val category = ApplicationInfo.getCategoryTitle(context, info.category)?.toString() ?: "App"
            AppRow(info.packageName, AppNames.label(context, info.packageName), category)
        }
        .sortedBy { it.label.lowercase() }
}

private fun countdown(millis: Long): String {
    val total = (millis.coerceAtLeast(0) + 999) / 1000
    return "%d:%02d".format(total / 60, total % 60)
}

private fun dayAndClock(millis: Long): String {
    val time = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val day = when (time.toLocalDate()) {
        LocalDate.now() -> "Today"
        LocalDate.now().minusDays(1) -> "Yesterday"
        else -> DateTimeFormatter.ofPattern("d MMM").format(time)
    }
    return "$day ${DateTimeFormatter.ofPattern("h:mm a").format(time)}"
}

@Composable
private fun SettingsMenuRow(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Fg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, color = Label2, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.width(8.dp))
        Chevron()
    }
}

/** "12 AM", "6 AM", "11 PM" from minutes after midnight. */
internal fun clock(minutes: Int): String {
    val h = (minutes / 60) % 24
    val m = minutes % 60
    val hour12 = if (h % 12 == 0) 12 else h % 12
    val ampm = if (h < 12) "AM" else "PM"
    return if (m == 0) "$hour12 $ampm" else "$hour12:${"%02d".format(m)} $ampm"
}

private fun minutesSinceMidnight(): Int {
    val now = java.time.LocalTime.now()
    return (now.hour * 60 + now.minute).coerceAtLeast(1)
}

@Composable
internal fun Chevron() {
    Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = Label3, modifier = Modifier.size(14.dp))
}

/** A real installed app, as opposed to "unknown", "Android system" or a "probably" guess. */
private fun isRealAppKey(key: String): Boolean =
    !key.startsWith("uid:") && key != "unknown" && key != "android" && !AppNames.isGuess(key)
