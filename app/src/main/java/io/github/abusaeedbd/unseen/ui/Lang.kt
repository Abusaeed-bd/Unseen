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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.abusaeedbd.unseen.data.Prefs

/**
 * English or Bengali. Screens wrap their text in [tr]; anything not in the table stays English.
 * v0.4 covers Overview, the safety screen, the awareness cards and Settings headings.
 */
object Lang {
    var bn by mutableStateOf(false)

    fun load(context: Context) {
        bn = Prefs.language(context) == "bn"
    }

    fun set(context: Context, bengali: Boolean) {
        Prefs.setLanguage(context, if (bengali) "bn" else "en")
        bn = bengali
    }
}

/** The Bengali for [en] when Bengali is on, otherwise [en]. */
fun tr(en: String): String = if (Lang.bn) BN[en] ?: en else en

/** For text with numbers: pass both versions. */
fun tr(en: String, bn: String): String = if (Lang.bn) bn else en

private val BN: Map<String, String> = mapOf(
    // Overview
    "Protected" to "সুরক্ষিত",
    "Not protected" to "সুরক্ষা বন্ধ",
    "Tap to turn off" to "বন্ধ করতে চাপুন",
    "Tap to resume now" to "এখনই চালু করতে চাপুন",
    "Tap to turn protection on" to "সুরক্ষা চালু করতে চাপুন",
    "Pause 10m" to "১০ মিনিট বিরতি",
    "Resume" to "আবার চালু",
    "Check link" to "লিংক যাচাই",
    "Pause is handy for banking apps that won't open while Unseen is on." to
        "কোনো ব্যাংকিং অ্যাপ Unseen চালু থাকলে না খুললে বিরতি দিন।",
    "Today" to "আজ",
    "blocked today" to "আজ আটকানো",
    "Trackers" to "ট্র্যাকার",
    "Ads" to "বিজ্ঞাপন",
    "Scam sites" to "প্রতারণার সাইট",
    "Careful estimate: about 20 KB per blocked ad server, 1 KB per other request. Repeats within a minute count once." to
        "সতর্ক হিসাব: প্রতিটা আটকানো বিজ্ঞাপন সার্ভারে প্রায় ২০ KB, অন্য অনুরোধে ১ KB। এক মিনিটের মধ্যে একই চেষ্টা একবার গোনা হয়।",
    "See it in taka" to "টাকায় দেখুন",
    "Tap to add your data pack price" to "আপনার ডেটা প্যাকের দাম দিন",
    "mobile data at your pack's price, about" to "আপনার প্যাকের দামে মোবাইল ডেটা, আনুমানিক",
    "Security check" to "নিরাপত্তা যাচাই",
    "Nothing risky found" to "ঝুঁকিপূর্ণ কিছু পাওয়া যায়নি",
    "Open check ›" to "যাচাই খুলুন ›",
    "Share" to "শেয়ার",
    "Who tried today" to "আজ কারা চেষ্টা করেছে",
    "Grade" to "গ্রেড",
    "Tap an app to see who it tried to send data to." to "কোন অ্যাপ কাকে তথ্য পাঠাতে চেয়েছে দেখতে চাপুন।",
    "Safety score" to "নিরাপত্তা স্কোর",
    "Make my phone safe" to "ফোন নিরাপদ করুন",
    "Stay safe" to "সাবধান থাকুন",
    // Safety screen
    "Well protected" to "ভালোভাবে সুরক্ষিত",
    "Mostly safe" to "মোটামুটি নিরাপদ",
    "Needs attention" to "নজর দেওয়া দরকার",
    "At risk" to "ঝুঁকিতে আছে",
    "Fix" to "ঠিক করুন",
    "Done" to "হয়েছে",
    "Fix everything Unseen can" to "Unseen যা পারে সব ঠিক করুন",
    "Turns on scam, ad, gambling and phone-maker blocking and starts protection. Steps that need Android's settings are listed below." to
        "প্রতারণা, বিজ্ঞাপন, জুয়া আর ফোন কোম্পানির ট্র্যাকিং আটকানো চালু করে, সুরক্ষাও চালু করে। যেগুলোতে Android-এর সেটিং লাগে, সেগুলো নিচে আছে।",
    "Still to do" to "এখনো বাকি",
    "All done" to "সব ঠিক আছে",
    "Protection is on" to "সুরক্ষা চালু",
    "Nothing is blocked while it's off." to "বন্ধ থাকলে কিছুই আটকানো হয় না।",
    "Scam site blocking" to "প্রতারণার সাইট আটকানো",
    "Stops fake bKash, Nagad and phishing pages before they open." to "ভুয়া বিকাশ, নগদ আর ফিশিং পেজ খোলার আগেই আটকায়।",
    "No risky apps with powerful access" to "বড় অনুমতি পাওয়া ঝুঁকিপূর্ণ অ্যাপ নেই",
    "Apps that can read your screen or messages can send messages from your account." to
        "যে অ্যাপ আপনার স্ক্রিন বা মেসেজ পড়তে পারে, সে আপনার অ্যাকাউন্ট থেকে মেসেজ পাঠাতে পারে।",
    "Always-on" to "সবসময় চালু",
    "Unseen comes back by itself if your phone closes it." to "ফোন বন্ধ করে দিলেও Unseen নিজে আবার চালু হয়।",
    "Private DNS not set to a provider" to "Private DNS-এ কোনো প্রোভাইডার দেওয়া নেই",
    "A Private DNS provider sends lookups around Unseen, so nothing gets blocked." to
        "Private DNS প্রোভাইডার দেওয়া থাকলে সব অনুরোধ Unseen-কে এড়িয়ে যায়, কিছুই আটকায় না।",
    "Allowed to run in the background" to "পেছনে চলার অনুমতি আছে",
    "Stops your phone from switching protection off to save battery." to "ব্যাটারি বাঁচাতে ফোন যেন সুরক্ষা বন্ধ না করে।",
    "Ad blocking" to "বিজ্ঞাপন আটকানো",
    "Fewer ads, less data used, fewer fake ad links." to "কম বিজ্ঞাপন, কম ডেটা খরচ, কম ভুয়া বিজ্ঞাপনের লিংক।",
    "Phone maker tracking blocked" to "ফোন কোম্পানির ট্র্যাকিং আটকানো",
    "Your phone's own apps send usage data to its maker." to "ফোনের নিজের অ্যাপগুলো কোম্পানির কাছে ব্যবহারের তথ্য পাঠায়।",
    "Gambling and betting sites blocked" to "জুয়া আর বেটিং সাইট আটকানো",
    "Betting sites are a common way to lose money and get scammed." to "বেটিং সাইটে টাকা হারানো আর প্রতারিত হওয়া খুব সাধারণ।",
    "App lock" to "অ্যাপ লক",
    "Nobody else can turn protection off on your phone." to "আপনার ফোনে অন্য কেউ সুরক্ষা বন্ধ করতে পারবে না।",
    "Block lists up to date" to "ব্লক তালিকা হালনাগাদ",
    "New scam sites appear every day." to "প্রতিদিন নতুন প্রতারণার সাইট আসে।",
    "No fake money apps" to "কোনো ভুয়া টাকার অ্যাপ নেই",
    "An app pretending to be bKash, Nagad or a bank can steal your PIN and OTP." to "বিকাশ, নগদ বা ব্যাংক সেজে থাকা অ্যাপ আপনার PIN আর OTP চুরি করতে পারে।",
    "Apps can't go around Unseen" to "অ্যাপ Unseen এড়াতে পারছে না",
    "Some apps use their own private DNS to skip blocking." to "কিছু অ্যাপ নিজস্ব গোপন DNS দিয়ে আটকানো এড়িয়ে যায়।",
    "No forgotten apps with your camera, location or contacts" to "ভুলে যাওয়া অ্যাপের কাছে ক্যামেরা, লোকেশন বা কন্টাক্ট নেই",
    "Apps you haven't opened in a month don't need these permissions." to "এক মাস খোলেননি এমন অ্যাপের এই অনুমতি লাগে না।",
    "Encrypted lookups" to "এনক্রিপ্টেড লুকআপ",
    "Your operator or Wi-Fi owner can't see which sites you look up." to "অপারেটর বা Wi-Fi-এর মালিক দেখতে পারবে না আপনি কোন সাইট খুঁজছেন।",
    "Scam message warnings" to "প্রতারণার মেসেজ সতর্কতা",
    "Warns you when a message asks for your OTP or has a scam link." to "কোনো মেসেজে OTP চাইলে বা প্রতারণার লিংক থাকলে সতর্ক করে।",
    "Notifications allowed" to "নোটিফিকেশনের অনুমতি আছে",
    "So Unseen can warn you about scam sites and unusual apps." to "যাতে Unseen প্রতারণার সাইট আর অস্বাভাবিক অ্যাপ নিয়ে সতর্ক করতে পারে।",
    // Settings, Apps and app pages (v0.4.3)
    "No matching apps found." to "মিলে এমন কোনো অ্যাপ পাওয়া যায়নি।",
    "Banking apps like bKash, Nagad and Rocket are paused by default so they keep working." to "বিকাশ, নগদ, রকেটের মতো ব্যাংকিং অ্যাপে শুরু থেকেই বিরতি দেওয়া থাকে, যাতে ঠিকমতো চলে।",
    "None detected" to "কিছু পাওয়া যায়নি",
    "No sensitive permissions" to "সংবেদনশীল কোনো অনুমতি নেই",
    "How is this calculated?" to "এটা কীভাবে হিসাব হয়?",
    "Protection paused for this app" to "এই অ্যাপে সুরক্ষা বিরতিতে আছে",
    "Protect this app" to "এই অ্যাপ সুরক্ষিত রাখুন",
    "Nothing is blocked for this app" to "এই অ্যাপের কিছুই আটকানো হচ্ছে না",
    "Trackers, ads and scam sites are blocked" to "ট্র্যাকার, বিজ্ঞাপন আর প্রতারণার সাইট আটকানো হচ্ছে",
    "Pause protection for this app" to "এই অ্যাপে সুরক্ষা বিরতি দিন",
    "Block internet for this app" to "এই অ্যাপের ইন্টারনেট বন্ধ করুন",
    "This app can't reach the internet while Unseen is on. Good for offline games and tools." to "Unseen চালু থাকলে এই অ্যাপ ইন্টারনেটে যেতে পারবে না। অফলাইন গেম আর টুলের জন্য ভালো।",
    "Cut this app off completely, for apps that don't need the internet." to "যে অ্যাপের ইন্টারনেট লাগে না, তাকে পুরোপুরি বন্ধ রাখুন।",
    "Block at night" to "রাতে বন্ধ রাখুন",
    "Turn on Night block in Settings for this to work." to "এটা কাজ করাতে Settings-এ রাতের ব্লক চালু করুন।",
    "Apps already connected may keep working until you close and reopen them." to "আগে থেকে যুক্ত অ্যাপ বন্ধ করে আবার না খোলা পর্যন্ত চলতে পারে।",
    "Built into this app" to "এই অ্যাপের ভেতরে যা আছে",
    "Looking inside the app…" to "অ্যাপের ভেতরে দেখা হচ্ছে…",
    "No known tracker or ad SDKs found inside this app." to "এই অ্যাপের ভেতরে পরিচিত কোনো ট্র্যাকার বা বিজ্ঞাপন SDK পাওয়া যায়নি।",
    "Built in doesn't mean it runs every time. Unseen blocks what it can see these SDKs trying to reach." to "ভেতরে থাকা মানেই সবসময় চলে না। এই SDK-গুলো যেখানে যেতে চায়, Unseen যতটা দেখতে পায় আটকায়।",
    "Unseen stopped this app from contacting" to "Unseen এই অ্যাপকে যেখানে যেতে দেয়নি",
    "No tracker requests recorded for this app today." to "আজ এই অ্যাপের কোনো ট্র্যাকার অনুরোধ নেই।",
    "Allow this site?" to "এই সাইট খুলে দেবেন?",
    "Allow" to "খুলে দিন",
    "Dark" to "ডার্ক",
    "Light" to "লাইট",
    "Same as phone" to "ফোনের মতো",
    "Scam & dangerous sites" to "প্রতারণা আর বিপজ্জনক সাইট",
    "Gambling & betting sites" to "জুয়া আর বেটিং সাইট",
    "Some apps use their own private DNS server (DNS-over-HTTPS) so nothing gets blocked. This turns those servers away." to "কিছু অ্যাপ নিজস্ব গোপন DNS সার্ভার ব্যবহার করে যাতে কিছুই আটকানো না যায়। এটা সেই সার্ভারগুলো বন্ধ করে।",
    "Lists not downloaded yet" to "তালিকা এখনো নামানো হয়নি",
    "Updating" to "হালনাগাদ হচ্ছে",
    "Update now" to "এখনই হালনাগাদ",
    "Update failed. Check your internet and try again." to "হালনাগাদ হয়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন।",
    "Ask for your fingerprint, face or PIN before protection can be turned off or apps paused." to "সুরক্ষা বন্ধ বা কোনো অ্যাপে বিরতি দেওয়ার আগে আঙুলের ছাপ, মুখ বা PIN চাইবে।",
    "Set a screen lock on your phone first." to "আগে ফোনে স্ক্রিন লক সেট করুন।",
    "Keep Unseen always on" to "Unseen সবসময় চালু রাখুন",
    "Turn protection on to check this setting." to "এই সেটিং দেখতে সুরক্ষা চালু করুন।",
    "Always-on is ON. Unseen comes back by itself if it is closed." to "Always-on চালু। বন্ধ হয়ে গেলেও Unseen নিজে আবার চালু হবে।",
    "Turn on Always-on so Unseen restarts by itself if someone closes it." to "Always-on চালু করুন, যাতে কেউ বন্ধ করলেও Unseen নিজে আবার চালু হয়।",
    "Open Android settings" to "Android সেটিং খুলুন",
    "Apps that can read your screen, notifications or typing" to "যে অ্যাপ আপনার স্ক্রিন, নোটিফিকেশন বা টাইপ করা পড়তে পারে",
    "Check a link" to "লিংক যাচাই",
    "Find out if a link is a known scam before opening it" to "খোলার আগে জেনে নিন লিংকটা পরিচিত প্রতারণা কিনা",
    "Keep Unseen running" to "Unseen চালু রাখুন",
    "Stop your phone from turning protection off to save battery" to "ব্যাটারি বাঁচাতে ফোন যেন সুরক্ষা বন্ধ না করে",
    "Mobile data pack" to "মোবাইল ডেটা প্যাক",
    "Set your pack's price to see savings in taka" to "প্যাকের দাম দিন, টাকায় সাশ্রয় দেখতে",
    "Pick apps in each app's page: Apps → an app → Block at night. Good for games and social apps that keep you up." to "অ্যাপ বাছাই করবেন প্রতিটা অ্যাপের পাতায়: Apps → একটা অ্যাপ → রাতে বন্ধ রাখুন। গেম আর সোশ্যাল অ্যাপের জন্য কাজের।",
    "No custom allowed sites." to "নিজের খুলে দেওয়া কোনো সাইট নেই।",
    "Block again" to "আবার আটকান",
    "These are never blocked. Remove one to block it again." to "এগুলো কখনো আটকানো হয় না। সরিয়ে দিলে আবার আটকাবে।",
    "Nothing yet." to "এখনো কিছু নেই।",
    "Export report" to "রিপোর্ট এক্সপোর্ট",
    "A file with what Unseen blocked: per day, per hour, per app and per site, plus your settings." to "Unseen কী আটকেছে তার ফাইল: দিন, ঘণ্টা, অ্যাপ আর সাইট অনুযায়ী, সাথে আপনার সেটিং।",
    "It lists the apps you use and the trackers they contacted, not the websites you visit. Nothing leaves your phone unless you share the file." to "এতে থাকে আপনার অ্যাপ আর তারা কোন ট্র্যাকারে যেতে চেয়েছে, আপনি কোন ওয়েবসাইটে যান তা নয়। আপনি শেয়ার না করলে কিছুই ফোনের বাইরে যায় না।",
    // Settings headings
    "Appearance" to "চেহারা",
    "Language" to "ভাষা",
    "What to block" to "কী আটকাবে",
    "Security" to "নিরাপত্তা",
    "Safety tools" to "নিরাপত্তার টুল",
    "Night block" to "রাতের ব্লক",
    "Alerts" to "সতর্কবার্তা",
    "Allowed sites" to "অনুমোদিত সাইট",
    "Activity" to "কার্যকলাপ",
    "Your data" to "আপনার তথ্য",
    "About" to "সম্পর্কে",
    "© 2026 Abu Saeed. Free software under GPL-3.0. Official builds only from github.com/Abusaeed-bd/Unseen." to
        "© ২০২৬ আবু সাঈদ। GPL-3.0 লাইসেন্সে মুক্ত সফটওয়্যার। অফিসিয়াল বিল্ড শুধু github.com/Abusaeed-bd/Unseen থেকে।",
    "Source code and official builds" to "সোর্স কোড ও অফিসিয়াল বিল্ড",
)

/** Short scam-awareness cards, written for people in Bangladesh. */
data class AwarenessCard(val titleEn: String, val bodyEn: String, val titleBn: String, val bodyBn: String) {
    val title: String get() = if (Lang.bn) titleBn else titleEn
    val body: String get() = if (Lang.bn) bodyBn else bodyEn
}

val AWARENESS_CARDS = listOf(
    AwarenessCard(
        "Never share an OTP or PIN",
        "bKash, Nagad and banks never ask for your PIN or OTP on a call or message. Anyone who asks is a scammer, even if they know your name.",
        "OTP বা PIN কাউকে বলবেন না",
        "বিকাশ, নগদ বা কোনো ব্যাংক কখনো ফোন বা মেসেজে আপনার PIN বা OTP চায় না। কেউ চাইলে সে প্রতারক, আপনার নাম জানলেও।",
    ),
    AwarenessCard(
        "Money \"sent by mistake\"",
        "Someone says they sent money to your number by mistake and asks for it back. Often the first SMS is fake. Open the app and check your real balance.",
        "\"ভুল করে টাকা পাঠিয়েছি\"",
        "কেউ বলে ভুল করে আপনার নম্বরে টাকা চলে গেছে, ফেরত দিন। প্রায়ই প্রথম SMS-টাই ভুয়া। অ্যাপ খুলে আসল ব্যালান্স দেখুন।",
    ),
    AwarenessCard(
        "A link from a friend can still be a trap",
        "Hacked accounts send scam links to all their contacts. If a friend sends an odd link, ask them first, or check it with Check link.",
        "বন্ধুর পাঠানো লিংকও ফাঁদ হতে পারে",
        "হ্যাক হওয়া অ্যাকাউন্ট থেকে সব বন্ধুর কাছে প্রতারণার লিংক যায়। বন্ধু অদ্ভুত লিংক পাঠালে আগে তাকে জিজ্ঞেস করুন, অথবা \"লিংক যাচাই\" দিয়ে দেখে নিন।",
    ),
    AwarenessCard(
        "Free money and casino bonuses",
        "Posts promising free money, prizes or casino bonuses in a famous person's name are scams. They want your login or a \"deposit\".",
        "ফ্রি টাকা আর ক্যাসিনো বোনাস",
        "বিখ্যাত মানুষের নামে ফ্রি টাকা, পুরস্কার বা ক্যাসিনো বোনাসের পোস্ট প্রতারণা। ওরা আপনার লগইন বা \"ডিপোজিট\" চায়।",
    ),
    AwarenessCard(
        "Don't give Accessibility to unknown apps",
        "This access lets an app read your screen and tap for you, so it can send messages or move money. Give it only to apps you trust.",
        "অচেনা অ্যাপকে Accessibility দেবেন না",
        "এই অনুমতি পেলে অ্যাপ আপনার স্ক্রিন পড়তে আর আপনার হয়ে চাপ দিতে পারে, তাই মেসেজ পাঠাতে বা টাকা সরাতে পারে। শুধু বিশ্বস্ত অ্যাপকে দিন।",
    ),
    AwarenessCard(
        "Easy jobs that ask for money first",
        "Like-and-earn, typing jobs or \"investment\" groups that ask for a fee or deposit first are scams. Real jobs don't charge you.",
        "আগে টাকা চায় এমন সহজ চাকরি",
        "লাইক দিয়ে আয়, টাইপিং জব বা \"ইনভেস্টমেন্ট\" গ্রুপ আগে ফি বা ডিপোজিট চাইলে সেটা প্রতারণা। আসল চাকরিতে টাকা দিতে হয় না।",
    ),
    AwarenessCard(
        "App files sent in chats",
        "Apps sent as files on WhatsApp, Telegram or Messenger can steal your messages and OTPs. Install apps from Play Store or the developer's own page.",
        "চ্যাটে পাঠানো অ্যাপ ফাইল",
        "WhatsApp, Telegram বা Messenger-এ ফাইল হিসেবে পাঠানো অ্যাপ আপনার মেসেজ আর OTP চুরি করতে পারে। Play Store বা নির্মাতার নিজের পেজ থেকে অ্যাপ নিন।",
    ),
    AwarenessCard(
        "Loan apps that want your contacts",
        "Some loan apps copy your contacts and photos, then shame you to your friends. Avoid any loan app that needs your contacts.",
        "কন্টাক্ট চায় এমন লোন অ্যাপ",
        "কিছু লোন অ্যাপ আপনার কন্টাক্ট আর ছবি নিয়ে নেয়, পরে বন্ধুদের কাছে অপমান করে। কন্টাক্ট চায় এমন লোন অ্যাপ এড়িয়ে চলুন।",
    ),
)
