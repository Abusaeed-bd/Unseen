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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.abusaeedbd.unseen.data.AppNames
import io.github.abusaeedbd.unseen.data.formatBytes
import io.github.abusaeedbd.unseen.traffic.Connections
import kotlinx.coroutines.delay

/** Full traffic mode: today's connections by app, refreshed every few seconds. */
@Composable
fun ConnectionsScreen(onBack: () -> Unit, onOpenApp: (String) -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var apps by remember { mutableStateOf(Connections.today()) }
    var open by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            apps = Connections.today()
        }
    }
    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar(tr("Connections today", "আজকের সংযোগ"), onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                tr(
                    "\"Without a lookup\" means the app connected straight to an address, or used its own private DNS, so normal blocking can't see it.",
                    "\"লুকআপ ছাড়া\" মানে অ্যাপ সরাসরি কোনো ঠিকানায় যুক্ত হয়েছে, বা নিজের প্রাইভেট DNS ব্যবহার করেছে, তাই সাধারণ ব্লকিং এটা দেখতে পায় না।",
                ),
                color = Label2,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            if (apps.isEmpty()) {
                IosGroup {
                    Text(
                        tr("Nothing yet. Use your apps as usual.", "এখনো কিছু নেই। অ্যাপগুলো স্বাভাবিকভাবে ব্যবহার করুন।"),
                        color = Label2,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            IosGroup {
                apps.take(60).forEachIndexed { i, a ->
                    if (i > 0) IosHairline()
                    val label = remember(a.app) { if (a.app == "unknown") tr("Unknown app", "অজানা অ্যাপ") else AppNames.label(context, a.app) }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { open = if (open == a.app) null else a.app }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("%,d".format(a.total), color = Label2, fontSize = 13.sp, fontFamily = Mono)
                        }
                        Text(
                            tr(
                                "${a.entries.size} servers" + if (a.noLookup > 0) " · ${a.noLookup} without a lookup" else "",
                                "${a.entries.size}টা সার্ভার" + if (a.noLookup > 0) " · ${a.noLookup}টা লুকআপ ছাড়া" else "",
                            ),
                            color = if (a.noLookup > 0) AccentSoft else Label2,
                            fontSize = 12.sp,
                        )
                        if (open == a.app) {
                            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                a.entries.take(40).forEach { e ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(e.target, color = Fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val notes = listOfNotNull(
                                                if (e.noLookup) tr("without a lookup", "লুকআপ ছাড়া") else null,
                                                if (e.cut > 0) tr("tracker, cut", "ট্র্যাকার, কাটা হয়েছে") else null,
                                                formatBytes(e.up + e.down),
                                            )
                                            Text(notes.joinToString(" · "), color = Label2, fontSize = 11.sp)
                                        }
                                        Text("×${e.count}", color = Label2, fontSize = 12.sp, fontFamily = Mono)
                                    }
                                }
                                if (a.app != "unknown" && !a.app.startsWith(AppNames.PROBABLY)) {
                                    Text(
                                        tr("Open app page ›", "অ্যাপের পাতা খুলুন ›"),
                                        color = AccentSoft,
                                        fontSize = 12.sp,
                                        modifier = Modifier.clickable(role = Role.Button) { onOpenApp(a.app) }.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
