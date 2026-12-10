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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.abusaeedbd.unseen.data.Stats
import io.github.abusaeedbd.unseen.data.TrackerInfo

/*
 * "How free apps earn": plain, true facts about how app tracking works, with no company
 * named or blamed. Shown as the second welcome step and as its own page from Overview.
 */

private data class EarnPoint(val titleEn: String, val titleBn: String, val bodyEn: String, val bodyBn: String)

private val EARN_POINTS = listOf(
    EarnPoint(
        "Free apps still have to pay their bills",
        "ফ্রি অ্যাপেরও খরচ চালাতে হয়",
        "Many earn from ads. An ad is worth more when the ad network knows more about who sees it, so apps share how you use them.",
        "অনেক অ্যাপ বিজ্ঞাপন থেকে আয় করে। বিজ্ঞাপনটা কে দেখছে তা যত বেশি জানা থাকে, বিজ্ঞাপনের দাম তত বেশি। তাই অ্যাপ জানায় আপনি কীভাবে সেটা ব্যবহার করেন।",
    ),
    EarnPoint(
        "Small built-in tools do the reporting",
        "ভেতরের ছোট টুলগুলো খবর পাঠায়",
        "Most apps include ready-made code from other companies for usage reports, ads and crash reports. It can send when you open the app, what you tap, and details about your phone.",
        "বেশিরভাগ অ্যাপে অন্য কোম্পানির তৈরি কোড থাকে: ব্যবহারের রিপোর্ট, বিজ্ঞাপন আর ক্র্যাশ রিপোর্টের জন্য। এটা পাঠাতে পারে কখন অ্যাপ খুললেন, কোথায় চাপলেন, আর ফোনের তথ্য।",
    ),
    EarnPoint(
        "Your phone has an ID for ads",
        "আপনার ফোনের একটা বিজ্ঞাপন-আইডি আছে",
        "Android gives each phone an advertising ID, so what you do in different apps can be linked together. You can delete it: open your phone's Settings and search for \"Ads\".",
        "Android প্রতিটা ফোনকে একটা বিজ্ঞাপন-আইডি দেয়, যাতে বিভিন্ন অ্যাপে আপনার কাজ একসাথে মেলানো যায়। চাইলে এটা মুছতে পারেন: ফোনের Settings খুলে \"Ads\" লিখে খুঁজুন।",
    ),
    EarnPoint(
        "It's usually allowed, and you can still say no",
        "সাধারণত এটা অনুমোদিত, তবু আপনি না বলতে পারেন",
        "It is written in privacy policies that few people read. Unseen stops these reports from leaving your phone, and your apps keep working.",
        "এটা লেখা থাকে প্রাইভেসি পলিসিতে, যা খুব কম মানুষ পড়ে। Unseen এই রিপোর্টগুলো ফোন থেকে বের হতে দেয় না, আর অ্যাপগুলো ঠিকমতো চলতে থাকে।",
    ),
)

/** The four facts, as a group of rows. */
@Composable
fun EarnPoints() {
    IosGroup {
        EARN_POINTS.forEachIndexed { i, p ->
            if (i > 0) IosHairline(36.dp)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("${i + 1}", color = AccentSoft, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(20.dp))
                Column {
                    Text(tr(p.titleEn, p.titleBn), color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(tr(p.bodyEn, p.bodyBn), color = Label2, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

private fun kindLabel(kind: TrackerInfo.Kind): String = when (kind) {
    TrackerInfo.Kind.ADS -> tr("Ads", "বিজ্ঞাপন")
    TrackerInfo.Kind.ANALYTICS -> tr("Usage reports", "ব্যবহারের রিপোর্ট")
    TrackerInfo.Kind.ATTRIBUTION -> tr("Install and ad tracking", "ইনস্টল ও বিজ্ঞাপন ট্র্যাকিং")
    TrackerInfo.Kind.SESSION -> tr("Screen and tap recording", "স্ক্রিন ও চাপ রেকর্ড")
    TrackerInfo.Kind.CRASH -> tr("Crash reports", "ক্র্যাশ রিপোর্ট")
    TrackerInfo.Kind.MAKER -> tr("Phone maker", "ফোন কোম্পানি")
    TrackerInfo.Kind.OTHER -> tr("Other", "অন্যান্য")
}

@Composable
fun EarnScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val version by Stats.version.collectAsStateWithLifecycle()
    val kinds = remember(version) { Stats.weekKinds().entries.filter { it.value > 0 }.sortedByDescending { it.value } }
    val max = kinds.maxOfOrNull { it.value } ?: 0
    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar(tr("How free apps earn", "ফ্রি অ্যাপ কীভাবে আয় করে"), onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (kinds.isNotEmpty()) {
                IosSectionHeader(tr("What your apps tried to send, last 7 days", "গত ৭ দিনে অ্যাপগুলো যা পাঠাতে চেয়েছিল"))
                IosGroup {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        kinds.forEach { (kind, n) ->
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(kindLabel(kind), color = Fg, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    Text("%,d".format(n), color = Label2, fontSize = 13.sp, fontFamily = Mono)
                                }
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Elevated)) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth(if (max > 0) (n.toFloat() / max).coerceIn(0.03f, 1f) else 0f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Accent),
                                    )
                                }
                            }
                        }
                    }
                }
                IosFooter(tr("Each one was stopped on your phone.", "প্রতিটাই আপনার ফোনেই থামানো হয়েছে।"))
            }
            EarnPoints()
        }
    }
}
