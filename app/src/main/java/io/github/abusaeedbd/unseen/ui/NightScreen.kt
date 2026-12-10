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

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.abusaeedbd.unseen.data.NightData
import io.github.abusaeedbd.unseen.data.PermissionAudit
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.formatBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Which apps used data while you were asleep, with a one-tap night block for each. */
@Composable
fun NightScreen(onBack: () -> Unit, actions: ScreenActions) {
    val context = LocalContext.current
    val hud = LocalHud.current
    var night by remember { mutableStateOf<NightData.Night?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var blocked by remember { mutableStateOf(Prefs.nightApps(context)) }
    LaunchedEffect(refresh) {
        night = withContext(Dispatchers.IO) { NightData.lastNight(context) }
        loaded = true
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar(tr("Last night", "গত রাত"), onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val start = Prefs.nightStart(context)
            val end = Prefs.nightEnd(context)
            Text(
                tr(
                    "Apps that used the internet between ${clock(start)} and ${clock(end)}, while you were probably asleep. Updates, backups and messages are normal; a game or shopping app using a lot is worth a look.",
                    "${clock(start)} থেকে ${clock(end)}-এর মধ্যে, সম্ভবত আপনি যখন ঘুমিয়ে ছিলেন, যে অ্যাপগুলো ইন্টারনেট ব্যবহার করেছে। আপডেট, ব্যাকআপ আর মেসেজ স্বাভাবিক; কোনো গেম বা শপিং অ্যাপ বেশি ব্যবহার করলে দেখে নেওয়া ভালো।",
                ),
                color = Label2,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            if (!PermissionAudit.hasUsageAccess(context)) {
                IosGroup {
                    IosRow(onClick = {
                        try {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) { }
                    }, trailing = { Chevron() }) {
                        Text(tr("Allow Usage access", "Usage access দিন"), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            tr(
                                "Android keeps a count of each app's data use. Unseen needs Usage access to read it. Nothing leaves your phone.",
                                "Android প্রতিটা অ্যাপের ডেটা খরচের হিসাব রাখে। সেটা পড়তে Unseen-এর Usage access লাগবে। কিছুই ফোনের বাইরে যায় না।",
                            ),
                            color = Label2,
                            fontSize = 12.sp,
                        )
                    }
                }
                return@Column
            }
            val n = night
            if (!loaded) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }
                return@Column
            }
            if (n == null || n.apps.isEmpty()) {
                Text(tr("No app used noticeable data last night.", "গত রাতে কোনো অ্যাপ উল্লেখ করার মতো ডেটা ব্যবহার করেনি।"), color = Label2, fontSize = 14.sp)
                return@Column
            }
            Column(Modifier.fillMaxWidth().glowCard().padding(20.dp)) {
                Text(tr("LAST NIGHT", "গত রাত"), color = AccentSoft, fontSize = 11.sp, fontFamily = Mono, letterSpacing = 1.2.sp)
                Spacer(Modifier.padding(top = 6.dp))
                DotText(formatBytes(n.totalBytes), dot = 4.dp)
                Text(
                    tr("used by ${n.apps.size} ${if (n.apps.size == 1) "app" else "apps"}", "${n.apps.size}টা অ্যাপ ব্যবহার করেছে"),
                    color = AccentSoft,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            IosGroup {
                n.apps.forEachIndexed { index, app ->
                    if (index > 0) IosHairline()
                    val isBlocked = app.packageName in blocked
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.packageName, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.label, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(formatBytes(app.bytes), color = Label2, fontSize = 12.sp, fontFamily = Mono)
                        }
                        PillButton(
                            if (isBlocked) tr("Blocked at night", "রাতে বন্ধ") else tr("Block at night", "রাতে বন্ধ রাখুন"),
                            {
                                val now = !isBlocked
                                Prefs.setNightBlocked(context, app.packageName, now)
                                if (now && !Prefs.nightOn(context)) Prefs.setNight(context, true, start, end)
                                blocked = Prefs.nightApps(context)
                                actions.appSettingsChanged()
                                hud(if (now) "${app.label}: ${tr("blocked at night", "রাতে বন্ধ")}" else "${app.label}: ${tr("allowed at night", "রাতে চালু")}")
                            },
                            background = if (isBlocked) Accent else Elevated,
                            textColor = if (isBlocked) androidx.compose.ui.graphics.Color.White else Fg,
                            bordered = false,
                        )
                    }
                }
            }
            IosFooter(tr("Counts come from Android and include Wi-Fi and mobile data.", "হিসাব Android থেকে নেওয়া, Wi-Fi আর মোবাইল ডেটা দুটোই ধরা।"))
        }
    }
}
