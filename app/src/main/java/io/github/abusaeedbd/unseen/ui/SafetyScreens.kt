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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import android.content.Intent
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.abusaeedbd.unseen.data.LinkChecker
import io.github.abusaeedbd.unseen.data.LookAlike
import io.github.abusaeedbd.unseen.data.PermissionAudit
import io.github.abusaeedbd.unseen.data.Prefs
import io.github.abusaeedbd.unseen.data.Savings
import io.github.abusaeedbd.unseen.data.SecurityCheck
import io.github.abusaeedbd.unseen.data.SetupHelp
import io.github.abusaeedbd.unseen.dns.Blocklist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ================================================================ shared pieces

/** A one-line text box in the iOS style. */
@Composable
fun IosTextInput(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    singleLine: Boolean = true,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Elevated)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        if (value.isEmpty()) Text(placeholder, color = Label3, fontSize = 15.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 5,
            textStyle = TextStyle(color = Fg, fontSize = 15.sp),
            cursorBrush = SolidColor(Accent),
            keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A sheet that slides up from the bottom over a dimmed screen. */
@Composable
fun BottomSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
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
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 24.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 5.dp).clip(RoundedCornerShape(50)).background(Fg.copy(alpha = 0.25f)))
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

/** A centred question with two answers. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClickLabel = "Close", onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(horizontal = 40.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Elevated)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
        ) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = Fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text(text, color = Label2, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(Hairline))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "Cancel",
                    color = AccentSoft,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onDismiss).padding(vertical = 12.dp),
                )
                Box(Modifier.width(0.5.dp).height(44.dp).background(Hairline))
                Text(
                    confirm,
                    color = AccentSoft,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onConfirm).padding(vertical = 12.dp),
                )
            }
        }
    }
}

/** A bar at the bottom with a message and an "Undo" button. */
@Composable
fun UndoBar(message: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Elevated)
            .border(0.5.dp, CardBorder, RoundedCornerShape(14.dp))
            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(message, color = Fg, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(
            "Undo",
            color = AccentSoft,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onUndo)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Bullet(text: String, color: Color = Accent) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Box(Modifier.padding(top = 7.dp).size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(text, color = Fg.copy(alpha = 0.9f), fontSize = 14.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = AccentSoft,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
    )
}

// ================================================================ keep running

/** True when the Overview should show the "keep Unseen running" card. */
fun shouldShowKeepRunning(context: android.content.Context): Boolean {
    if (!Prefs.wantOn(context)) return false
    val doneAt = Prefs.keepRunningDoneAt(context)
    val stoppedAt = Prefs.stoppedByPhoneAt(context)
    val week = 7 * 24 * 60 * 60_000L
    val recentStop = stoppedAt > doneAt && System.currentTimeMillis() - stoppedAt < week
    val notSetUp = doneAt == 0L && SetupHelp.brandStopsApps() && !SetupHelp.ignoresBatteryOptimizations(context)
    return recentStop || notSetUp
}

@Composable
fun KeepRunningCard(onOpen: () -> Unit) {
    val context = LocalContext.current
    val stoppedAt = Prefs.stoppedByPhoneAt(context)
    val minutes = Prefs.stoppedByPhoneMinutes(context)
    IosGroup {
        Column(Modifier.clickable(onClick = onOpen).padding(16.dp)) {
            Text(
                if (stoppedAt > 0 && stoppedAt > Prefs.keepRunningDoneAt(context)) "Your phone stopped Unseen for ${SetupHelp.duration(minutes)}"
                else "Keep Unseen running",
                color = IosOrange,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Some phones stop apps in the background to save battery, and then trackers get through. " +
                    "A few quick settings keep protection on all day.",
                color = Label2,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text("Show me how", color = AccentSoft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun KeepRunningSheet(actions: ScreenActions) {
    val context = LocalContext.current
    var ignoring by remember { mutableStateOf(SetupHelp.ignoresBatteryOptimizations(context)) }
    // Re-check after coming back from the phone's settings.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        ignoring = SetupHelp.ignoresBatteryOptimizations(context)
        onPauseOrDispose { }
    }
    BottomSheet(onDismiss = actions.dismissKeepRunning) {
        Text("Keep Unseen running", color = Fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            (if (SetupHelp.brand() == SetupHelp.Brand.OTHER) "Your phone" else "A ${SetupHelp.brand().title} phone") +
                " may stop Unseen to save battery, and then trackers get through. Unseen itself uses very little battery.",
            color = Label2,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(16.dp))
        IosGroup {
            Column(Modifier.padding(16.dp)) {
                Text("1. Let Unseen run in the background", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    if (ignoring) "Done: Android lets Unseen run." else "Android will ask once. Tap \"Allow\".",
                    color = if (ignoring) IosGreen else Label2,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (!ignoring) {
                    Spacer(Modifier.height(10.dp))
                    PillButton("Allow", actions.allowBackground, background = Accent, textColor = Color.White, bordered = false)
                }
            }
            IosHairline()
            Column(Modifier.padding(16.dp)) {
                Text("2. Your phone's own settings", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                SetupHelp.steps().forEach { Bullet(it) }
                Spacer(Modifier.height(10.dp))
                PillButton("Open settings", actions.openAutoStart, background = Elevated, bordered = false)
            }
            IosHairline()
            Column(Modifier.padding(16.dp)) {
                Text("3. Turn on Always-on", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Android's VPN settings → gear next to Unseen → Always-on VPN. Leave \"Block connections without VPN\" off.",
                    color = Label2,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(Modifier.height(10.dp))
                PillButton("Open Android settings", actions.openVpnSettings, background = Elevated, bordered = false)
            }
        }
        Text(
            "If your phone stops Unseen again, you'll get a notification so you always know.",
            color = Label2,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp),
        )
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Done", {
            Prefs.setKeepRunningDone(context)
            actions.dismissKeepRunning()
        })
    }
}

// ================================================================ data pack (taka)

@Composable
fun DataPackSheet(onDismiss: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    var price by remember { mutableStateOf(Prefs.packPriceTaka(context).takeIf { it > 0 }?.toString() ?: "") }
    var gb by remember { mutableStateOf(Prefs.packGb(context).takeIf { it > 0 }?.toString() ?: "") }
    val p = price.toIntOrNull()
    val g = gb.toIntOrNull()
    val valid = p != null && g != null && p in 1..100_000 && g in 1..10_000
    BottomSheet(onDismiss = onDismiss) {
        Text("Your mobile data pack", color = Fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "Unseen uses this to show, in taka, roughly how much mobile data blocking saved you. Only mobile data counts, not Wi-Fi.",
            color = Label2,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Price (৳)", color = Label2, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                IosTextInput(price, "499", { price = it.filter(Char::isDigit).take(6) }, number = true)
            }
            Column(Modifier.weight(1f)) {
                Text("Data (GB)", color = Label2, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                IosTextInput(gb, "30", { gb = it.filter(Char::isDigit).take(5) }, number = true)
            }
        }
        if (valid) {
            Text(
                "That's about ${Savings.format(p!!.toDouble() / g!!)} per GB.",
                color = Label2,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton(if (valid) "Save" else "Enter price and GB", {
            if (valid) {
                Prefs.setDataPack(context, p!!, g!!)
                onSaved()
            }
        })
        if (Prefs.packPriceTaka(context) > 0) {
            Text(
                "Stop showing taka",
                color = AccentSoft,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clickable(role = Role.Button) {
                        Prefs.setDataPack(context, 0, 0)
                        onSaved()
                    }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

// ================================================================ link checker

/** Paste or share a message; Unseen says whether the link in it is known to be dangerous. */
@Composable
fun LinkCheckPanel(initialText: String = "") {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(initialText) }
    var verdict by remember { mutableStateOf<LinkChecker.Verdict?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun runCheck() {
        if (text.isBlank()) return
        busy = true
        scope.launch {
            verdict = withContext(Dispatchers.IO) {
                Blocklist.awaitLoaded()
                LinkChecker.check(text) { Blocklist.categoryOf(it) }
            }
            busy = false
        }
    }

    LaunchedEffect(initialText) { if (initialText.isNotBlank()) runCheck() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IosTextInput(
            text,
            "Paste a link or a message here",
            { text = it; verdict = null },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            singleLine = false,
        )
        val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
            result.contents?.let { scanned ->
                text = scanned
                verdict = null
                runCheck()
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton("Paste", {
                clipboard.getText()?.text?.let { text = it; verdict = null }
            }, background = Elevated, bordered = false)
            PillButton("Scan QR", {
                scanner.launch(
                    ScanOptions()
                        .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        .setPrompt("Point at a QR code. Unseen checks the link and never opens it.")
                        .setBeepEnabled(false)
                        .setOrientationLocked(false)
                )
            }, background = Elevated, bordered = false)
            PillButton("Check link", { runCheck() }, background = Accent, textColor = Color.White, bordered = false)
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = AccentSoft, strokeWidth = 2.dp)
        }
        verdict?.let { VerdictCard(it) }
        playStoreId(text)?.let { id -> TrackersBeforeInstall(id) }
    }
}

/** The app id in a Play Store link, e.g. com.example.app, or null. */
internal fun playStoreId(text: String): String? =
    Regex("""play\.google\.com/store/apps/details\?(?:[^\s]*&)?id=([A-Za-z0-9_.]+)""").find(text)?.groupValues?.get(1)

/**
 * For a Play Store link: open Exodus Privacy's public report, which lists the trackers
 * found inside that app, so you can decide before installing. Only the app id leaves the phone,
 * and only when you tap.
 */
@Composable
private fun TrackersBeforeInstall(appId: String) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Grouped)
            .padding(16.dp)
    ) {
        Text("Thinking of installing this app?", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "See which trackers are inside $appId before you install it. Opens Exodus Privacy's public report in your browser.",
            color = Label2,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(10.dp))
        PillButton("See trackers in this app", {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://reports.exodus-privacy.eu.org/en/reports/$appId/latest/"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) { }
        }, background = Elevated, bordered = false)
    }
}

@Composable
private fun VerdictCard(v: LinkChecker.Verdict) {
    val color = when (v.level) {
        LinkChecker.Level.DANGEROUS -> IosRed
        LinkChecker.Level.SUSPICIOUS -> IosOrange
        LinkChecker.Level.TRACKING -> IosYellow
        LinkChecker.Level.NOT_LISTED -> IosGreen
        LinkChecker.Level.NOT_A_LINK -> Label2
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(v.title, color = color, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        v.host?.let {
            Text(
                it,
                color = Fg.copy(alpha = 0.85f),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        v.reasons.forEach { Bullet(it, color) }
    }
}

@Composable
fun LinkCheckScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar("Check a link", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Got a link in SMS, Messenger or WhatsApp? Check it here before opening it. Unseen never opens the link.",
                color = Label2,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            LinkCheckPanel()
            IosFooter("Tip: in any app, long-press a message → Share → \"Check link with Unseen\".")
        }
    }
}

// ================================================================ security check

@Composable
private fun LookAlikeCard(f: LookAlike.Finding, actions: ScreenActions) {
    val danger = f.level != LookAlike.Level.UNKNOWN_SAME_NAME
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Grouped)
            .border(if (danger) 1.dp else 0.dp, if (danger) IosRed else Color.Transparent, RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(f.packageName, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.label, color = Fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(f.packageName, color = Label3, fontSize = 11.sp, fontFamily = Mono)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(f.reason, color = if (danger) IosRed else Label2, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(10.dp))
        PillButton(if (danger) "Open app info to uninstall" else "Open app info", { actions.openAppInfo(f.packageName) }, background = Elevated, bordered = false)
    }
}

/** Apps holding camera, microphone, location, contacts, SMS or call log, unused ones first. */
@Composable
fun PermissionsScreen(onBack: () -> Unit, actions: ScreenActions) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<PermissionAudit.AppPermissions>?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var usage by remember { mutableStateOf(PermissionAudit.hasUsageAccess(context)) }
    LaunchedEffect(refresh) {
        usage = PermissionAudit.hasUsageAccess(context)
        apps = withContext(Dispatchers.IO) { PermissionAudit.run(context) }
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar("Permission clean-up", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Apps keep camera, microphone, location and contacts permission even when you stop using them. " +
                    "Take back what an app doesn't need: tap it, then Permissions.",
                color = Label2,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            if (!usage) {
                IosGroup {
                    IosRow(onClick = {
                        try {
                            context.startActivity(
                                Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (e: Exception) { }
                    }, trailing = { Chevron() }) {
                        Text("Show which apps you don't use", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Allow Usage access for Unseen. It only reads when you last opened each app, on this phone.",
                            color = Label2,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            val list = apps
            if (list == null) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }
            } else {
                val stale = list.filter { it.unusedLong }
                if (stale.isNotEmpty()) {
                    IosSectionHeader("Not opened in ${PermissionAudit.UNUSED_DAYS}+ days")
                    PermissionGroup(stale, actions)
                }
                val rest = list.filter { !it.unusedLong }
                if (rest.isNotEmpty()) {
                    IosSectionHeader(if (stale.isEmpty()) "Apps with these permissions" else "Apps you use")
                    PermissionGroup(rest, actions)
                }
                if (list.isEmpty()) Text("No installed app holds these permissions.", color = Label2, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun PermissionGroup(list: List<PermissionAudit.AppPermissions>, actions: ScreenActions) {
    IosGroup {
        list.forEachIndexed { index, app ->
            if (index > 0) IosHairline()
            IosRow(onClick = { actions.openAppInfo(app.packageName) }, trailing = { Chevron() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app.packageName, 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(app.label, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            app.granted.joinToString(" · ") { it.title } +
                                (app.daysUnused?.let { if (it >= PermissionAudit.UNUSED_DAYS) " · unused $it days" else "" } ?: ""),
                            color = if (app.unusedLong) IosRed else Label2,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SecurityCheckScreen(onBack: () -> Unit, actions: ScreenActions) {
    val context = LocalContext.current
    var findings by remember { mutableStateOf<List<SecurityCheck.Finding>?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var fakes by remember { mutableStateOf<List<LookAlike.Finding>>(emptyList()) }
    LaunchedEffect(refresh) {
        findings = withContext(Dispatchers.IO) { SecurityCheck.run(context) }
        fakes = withContext(Dispatchers.IO) { LookAlike.run(context) }
    }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(IosBlack)) {
        NavBar("Security check", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Some apps can read your screen, tap for you, read your notifications or see what you type. " +
                    "Scammers use this to send messages from your account or steal OTP codes. Check that you know every app here.",
                color = Label2,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            val list = findings
            if (list == null) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Accent)
                }
            } else {
                val high = list.count { it.risk == SecurityCheck.Risk.HIGH }
                val check = list.count { it.risk == SecurityCheck.Risk.CHECK }
                IosGroup {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        val color = when {
                            high > 0 -> IosRed
                            check > 0 -> IosOrange
                            else -> IosGreen
                        }
                        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            when {
                                high > 0 -> "$high ${if (high == 1) "app needs" else "apps need"} your attention"
                                check > 0 -> "$check ${if (check == 1) "app is" else "apps are"} worth a look"
                                else -> "Nothing unusual found"
                            },
                            color = Fg,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (fakes.isNotEmpty()) {
                    IosSectionHeader("Look-alike money apps")
                    fakes.forEach { LookAlikeCard(it, actions) }
                }
                val needsLook = list.filter { it.risk != SecurityCheck.Risk.OK }
                val known = list.filter { it.risk == SecurityCheck.Risk.OK }
                needsLook.forEach { FindingCard(it, actions) }
                if (known.isNotEmpty()) {
                    var showKnown by remember { mutableStateOf(false) }
                    IosGroup {
                        IosRow(onClick = { showKnown = !showKnown }, trailing = {
                            Text(if (showKnown) "Hide" else "Show", color = Label2, fontSize = 13.sp)
                        }) {
                            Text("No warning signs", color = Fg, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "${known.size} ${if (known.size == 1) "app has" else "apps have"} this access, mostly built into your phone. Tap to see them",
                                color = Label2,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (showKnown) known.forEach { FindingCard(it, actions) }
                }
                if (list.isEmpty()) {
                    Text("No apps have this kind of access.", color = Label2, fontSize = 13.sp)
                }
                IosFooter(
                    "Having this access doesn't make an app bad: password managers and keyboards need it. " +
                        "If you don't recognise an app, turn its access off, then uninstall it."
                )
            }
        }
    }
}

@Composable
private fun FindingCard(f: SecurityCheck.Finding, actions: ScreenActions) {
    val color = when (f.risk) {
        SecurityCheck.Risk.HIGH -> IosRed
        SecurityCheck.Risk.CHECK -> IosOrange
        SecurityCheck.Risk.OK -> IosGreen
    }
    IosGroup {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(f.packageName, 40.dp, 11.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.label, color = Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(f.access.joinToString(" · ") { it.title }, color = Label2, fontSize = 12.sp)
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(color.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        when (f.risk) {
                            SecurityCheck.Risk.HIGH -> "Check now"
                            SecurityCheck.Risk.CHECK -> "Review"
                            SecurityCheck.Risk.OK -> "OK"
                        },
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            f.access.forEach { Bullet(it.canDo, Label3) }
            f.reasons.forEach { Bullet(it, color) }
            if (f.risk != SecurityCheck.Risk.OK) {
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    f.access.firstOrNull()?.let { a -> LinkText("Turn off ${a.title.lowercase()}") { actions.openAccessSettings(a) } }
                    LinkText("App info") { actions.openAppInfo(f.packageName) }
                }
            }
        }
    }
}
