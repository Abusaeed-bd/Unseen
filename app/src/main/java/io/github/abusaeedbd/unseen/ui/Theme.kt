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

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.abusaeedbd.unseen.R
import io.github.abusaeedbd.unseen.data.Prefs

/**
 * Dark or light. The colours below are read through this, so every screen
 * switches at once when the user changes the setting.
 */
object Appearance {
    /** What the user picked: "dark", "light" or "system". */
    var mode by mutableStateOf("dark")
    /** What is showing now. */
    var dark by mutableStateOf(true)

    fun load(context: Context) {
        mode = Prefs.themeMode(context)
    }

    fun set(context: Context, newMode: String) {
        Prefs.setThemeMode(context, newMode)
        mode = newMode
    }
}

private fun pick(dark: Long, light: Long): Color = Color(if (Appearance.dark) dark else light)

// "dot + violet": monochrome, one violet for "protection on", red only for danger.
val IosBlack: Color get() = pick(0xFF000000, 0xFFF2F2F4)     // screen background
val Grouped: Color get() = pick(0xFF1C1C1E, 0xFFFFFFFF)      // cards
val Elevated: Color get() = pick(0xFF2C2C2E, 0xFFE9E9EC)
val Tertiary: Color get() = pick(0xFF3A3A3C, 0xFFD6D6DA)
val SwitchOff: Color get() = pick(0xFF3A3A3C, 0xFFD6D6DA)
val Label2: Color get() = pick(0xFF9A9A9A, 0xFF6C6C70)
val Label3: Color get() = pick(0xFF6E6E73, 0xFF9A9AA0)
val Hairline: Color get() = pick(0xFF2C2C2E, 0xFFE3E3E6)
val SoftWhite: Color get() = pick(0xFFBDBDBD, 0xFF6C6C70)    // calm, "fine" grey
/** Main text and icons. */
val Fg: Color get() = pick(0xFFFFFFFF, 0xFF111113)
/** The one inverted tile (light in dark mode, dark in light mode) and the ink on it. */
val Paper: Color get() = pick(0xFFE8E8E8, 0xFF1C1C1E)
val PaperInk: Color get() = pick(0xFF000000, 0xFFFFFFFF)
/** Floating glass surfaces (tab bar, top bars). */
val Glass: Color get() = pick(0xB82A2A2E, 0xC7FFFFFF)
val GlassEdge: Color get() = pick(0x26FFFFFF, 0x14000000)

val Danger = Color(0xFFE5242C)
val Accent = Color(0xFF8B6CFF)
val AccentSoft: Color get() = pick(0xFFA78BFA, 0xFF6B4EE6)   // violet text that stays readable
val BrandInk = Color(0xFF12152A)
val CardBorder = Color(0x00000000)

// Older names, mapped onto the palette.
val IosGreen: Color get() = SoftWhite
val IosOrange = Danger
val IosRed = Danger
val IosBlue: Color get() = SoftWhite
val IosCyan: Color get() = SoftWhite
val IosYellow: Color get() = SoftWhite
val Ink: Color get() = IosBlack
val CardBg: Color get() = Grouped
val Muted: Color get() = Label2
val Warning = Danger
val Good: Color get() = SoftWhite
val Bad = Danger

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_bold, FontWeight.ExtraBold),
)

/** Labels, counts and tags: the technical mono voice. */
val Mono = FontFamily(
    Font(R.font.mono_regular, FontWeight.Normal),
    Font(R.font.mono_bold, FontWeight.Bold),
)

private val base = Typography()
private fun TextStyle.inter() = copy(fontFamily = Inter, letterSpacing = 0.sp, lineHeight = TextUnit.Unspecified)
private val typography = Typography(
    displayLarge = base.displayLarge.inter(), displayMedium = base.displayMedium.inter(), displaySmall = base.displaySmall.inter(),
    headlineLarge = base.headlineLarge.inter(), headlineMedium = base.headlineMedium.inter(), headlineSmall = base.headlineSmall.inter(),
    titleLarge = base.titleLarge.inter(), titleMedium = base.titleMedium.inter(), titleSmall = base.titleSmall.inter(),
    bodyLarge = base.bodyLarge.inter(), bodyMedium = base.bodyMedium.inter(), bodySmall = base.bodySmall.inter(),
    labelLarge = base.labelLarge.inter(), labelMedium = base.labelMedium.inter(), labelSmall = base.labelSmall.inter(),
)

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

@Composable
fun UnseenTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    androidx.compose.runtime.remember {
        Appearance.load(context)
        Lang.load(context)
        Family.load(context)
    }
    val system = isSystemInDarkTheme()
    val dark = when (Appearance.mode) {
        "light" -> false
        "system" -> system
        else -> true
    }
    Appearance.dark = dark

    val scheme = if (dark) {
        darkColorScheme(
            primary = Accent, onPrimary = Color.White,
            background = IosBlack, onBackground = Fg,
            surface = Grouped, onSurface = Fg,
            surfaceVariant = Elevated, onSurfaceVariant = Label2,
            surfaceContainerLow = Grouped, surfaceContainer = Grouped,
            error = Danger,
        )
    } else {
        lightColorScheme(
            primary = Accent, onPrimary = Color.White,
            background = IosBlack, onBackground = Fg,
            surface = Grouped, onSurface = Fg,
            surfaceVariant = Elevated, onSurfaceVariant = Label2,
            surfaceContainerLow = Grouped, surfaceContainer = Grouped,
            error = Danger,
        )
    }

    // Status and navigation bar icons: light on dark, dark on light.
    val view = LocalView.current
    val bar = IosBlack.toArgb()
    if (!view.isInEditMode) {
        SideEffect {
            context.findActivity()?.window?.let { window ->
                window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bar))
                @Suppress("DEPRECATION")
                window.statusBarColor = bar
                @Suppress("DEPRECATION")
                window.navigationBarColor = bar
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(colorScheme = scheme, typography = typography) {
        // Default text colour follows the mode, so plain Text(...) reads well in both.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides Fg,
            content = content,
        )
    }
}
