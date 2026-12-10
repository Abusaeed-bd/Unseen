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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dot-matrix lettering for big numbers and the wordmark, drawn with circles so no
 * extra font file is needed. Each glyph is 7 rows; '#' is a dot.
 */
private val GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf(".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."),
    '1' to listOf("..#..", ".##..", "..#..", "..#..", "..#..", "..#..", ".###."),
    '2' to listOf(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    '3' to listOf("#####", "...#.", "..#..", "...#.", "....#", "#...#", ".###."),
    '4' to listOf("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    '5' to listOf("#####", "#....", "####.", "....#", "....#", "#...#", ".###."),
    '6' to listOf("..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."),
    '7' to listOf("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    '8' to listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    '9' to listOf(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."),
    'U' to listOf("#...#", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'N' to listOf("#...#", "#...#", "##..#", "#.#.#", "#..##", "#...#", "#...#"),
    'S' to listOf(".####", "#....", "#....", ".###.", "....#", "....#", "####."),
    'E' to listOf("#####", "#....", "#....", "####.", "#....", "#....", "#####"),
    'K' to listOf("#...#", "#..#.", "#.#..", "##...", "#.#..", "#..#.", "#...#"),
    'M' to listOf("#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#"),
    'B' to listOf("####.", "#...#", "#...#", "####.", "#...#", "#...#", "####."),
    'G' to listOf(".###.", "#...#", "#....", "#.###", "#...#", "#...#", ".###."),
    'A' to listOf(".###.", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'C' to listOf(".###.", "#...#", "#....", "#....", "#....", "#...#", ".###."),
    'D' to listOf("####.", "#...#", "#...#", "#...#", "#...#", "#...#", "####."),
    'F' to listOf("#####", "#....", "#....", "####.", "#....", "#....", "#...."),
    'H' to listOf("#...#", "#...#", "#...#", "#####", "#...#", "#...#", "#...#"),
    'I' to listOf(".###.", "..#..", "..#..", "..#..", "..#..", "..#..", ".###."),
    'J' to listOf("..###", "...#.", "...#.", "...#.", "...#.", "#..#.", ".##.."),
    'L' to listOf("#....", "#....", "#....", "#....", "#....", "#....", "#####"),
    'O' to listOf(".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."),
    'P' to listOf("####.", "#...#", "#...#", "####.", "#....", "#....", "#...."),
    'Q' to listOf(".###.", "#...#", "#...#", "#...#", "#.#.#", "#..#.", ".##.#"),
    'R' to listOf("####.", "#...#", "#...#", "####.", "#.#..", "#..#.", "#...#"),
    'T' to listOf("#####", "..#..", "..#..", "..#..", "..#..", "..#..", "..#.."),
    'V' to listOf("#...#", "#...#", "#...#", "#...#", "#...#", ".#.#.", "..#.."),
    'W' to listOf("#...#", "#...#", "#...#", "#.#.#", "#.#.#", "#.#.#", ".#.#."),
    'X' to listOf("#...#", "#...#", ".#.#.", "..#..", ".#.#.", "#...#", "#...#"),
    'Y' to listOf("#...#", "#...#", ".#.#.", "..#..", "..#..", "..#..", "..#.."),
    'Z' to listOf("#####", "....#", "...#.", "..#..", ".#...", "#....", "#####"),
    '৳' to listOf("##...", ".#...", "#####", ".#...", ".#..#", ".#..#", "..##."),
    '.' to listOf(".", ".", ".", ".", ".", ".", "#"),
    ',' to listOf("..", "..", "..", "..", "..", ".#", "#."),
    ' ' to listOf("..", "..", "..", "..", "..", "..", ".."),
)

@Suppress("unused")
private fun glyph(c: Char): List<String> = GLYPHS[c.uppercaseChar()] ?: GLYPHS.getValue(' ')

/** Width of [text] in dot columns, including one empty column between glyphs. */
@Suppress("unused")
private fun columns(text: String): Int =
    text.sumOf { glyph(it)[0].length } + (text.length - 1).coerceAtLeast(0)

/**
 * Big headings and numbers (UNSEEN, SETTINGS, today's count, the safety score).
 *
 * Since v0.4.1 these are set in Geist Mono Bold instead of round dots, so Unseen has its own
 * look. [dot] keeps the old size scale: 5 dp ≈ 48 sp. The glyph table above is kept for
 * reference but no longer drawn.
 */
@Composable
fun DotText(text: String, dot: Dp, color: Color = Fg, modifier: Modifier = Modifier) {
    val size = (dot.value * 9.6f).sp
    Text(
        text,
        color = color,
        fontFamily = Mono,
        fontWeight = FontWeight.Bold,
        fontSize = size,
        lineHeight = size,
        letterSpacing = 0.sp,
        maxLines = 1,
        modifier = modifier,
    )
}

/** A ring of dots; [fraction] of them (clockwise from the top) are lit in [on]. */
@Composable
fun DotRing(fraction: Float, size: Dp = 56.dp, on: Color = Accent, off: Color = Tertiary, count: Int = 30) {
    Canvas(Modifier.size(size)) {
        val dotR = this.size.minDimension / 22f
        val radius = this.size.minDimension / 2f - dotR
        val lit = (fraction.coerceIn(0f, 1f) * count).toInt()
        for (i in 0 until count) {
            val a = -PI / 2 + 2 * PI * i / count
            drawCircle(
                if (i < lit) on else off,
                dotR,
                Offset(center.x + (radius * cos(a)).toFloat(), center.y + (radius * sin(a)).toFloat()),
            )
        }
    }
}
