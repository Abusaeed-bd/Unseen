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

import android.content.Context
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.abusaeedbd.unseen.R
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.Stats
import io.github.abusaeedbd.unseen.vpn.Protection
import io.github.abusaeedbd.unseen.vpn.UnseenVpnService

/** Simple mode: one big status, four big buttons, nothing to get lost in. */
object Family {
    var on by mutableStateOf(false)

    fun load(context: Context) {
        on = Prefs.familyMode(context)
    }

    fun set(context: Context, value: Boolean) {
        Prefs.setFamilyMode(context, value)
        on = value
    }
}

@Composable
fun FamilyHome(actions: ScreenActions, onOpenPage: (String) -> Unit, onShare: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val auth = LocalAuth.current
    val state by UnseenVpnService.state.collectAsStateWithLifecycle()
    val today by Stats.today.collectAsStateWithLifecycle()
    val on = state == Protection.ON

    Column(
        Modifier
            .fillMaxSize()
            .background(IosBlack)
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        DotText("UNSEEN", dot = 5.dp)

        // The one thing that matters: protected or not. Tap to turn on.
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(if (on) Accent else Danger)
                .clickable(role = Role.Button, enabled = state != Protection.ON) {
                    if (state == Protection.PAUSED) actions.resume() else actions.turnOn()
                }
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(88.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(if (on) R.drawable.ic_pill_ghost_on else R.drawable.ic_brand_ghost_plain),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(52.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                if (on) tr("Your phone is protected", "আপনার ফোন সুরক্ষিত") else tr("Not protected", "সুরক্ষা বন্ধ"),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                if (on) tr("${today.total} tracking and scam attempts stopped today", "আজ ${today.total}টা ট্র্যাকিং আর প্রতারণার চেষ্টা আটকানো হয়েছে")
                else tr("Tap here to turn protection on", "সুরক্ষা চালু করতে এখানে চাপুন"),
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
            )
        }

        BigButton(tr("Check a link or message", "লিংক বা মেসেজ যাচাই করুন"), R.drawable.ic_link) { onOpenPage("link") }
        BigButton(tr("Is my phone safe?", "আমার ফোন কি নিরাপদ?"), R.drawable.ic_set_tools) { onOpenPage("safe") }
        BigButton(tr("Safety tips", "নিরাপত্তার পরামর্শ"), R.drawable.ic_set_data) { onOpenPage("aware") }
        BigButton(tr("Send this week's report to family", "এই সপ্তাহের রিপোর্ট পরিবারকে পাঠান"), R.drawable.ic_share, onClick = onShare)

        Spacer(Modifier.height(8.dp))
        Text(
            tr("Exit simple mode", "সহজ মোড বন্ধ করুন"),
            color = Label2,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button) { auth(tr("Exit simple mode", "সহজ মোড বন্ধ করুন")) { Family.set(context, false) } }
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun BigButton(text: String, icon: Int, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Grouped)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = AccentSoft, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(16.dp))
        Text(text, color = Fg, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
    }
}
