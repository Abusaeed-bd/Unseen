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

private fun glyph(c: Char): List<String> = GLYPHS[c.uppercaseChar()] ?: GLYPHS.getValue(' ')

/** Width of [text] in dot columns, including one empty column between glyphs. */
private fun columns(text: String): Int =
    text.sumOf { glyph(it)[0].length } + (text.length - 1).coerceAtLeast(0)

/**
 * Draws [text] as dots. [dot] is the diameter of one dot; dots sit on a grid a little wider
 * than the dot so they read as separate points.
 */
@Composable
fun DotText(text: String, dot: Dp, color: Color = Fg, modifier: Modifier = Modifier) {
    val pitch = dot * 1.3f
    val cols = columns(text)
    Canvas(
        modifier
            .size(pitch * cols, pitch * 7)
            .semantics { contentDescription = text }
    ) {
        val p = pitch.toPx()
        val r = dot.toPx() / 2f
        var x0 = 0
        text.forEach { ch ->
            val rows = glyph(ch)
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, cell ->
                    if (cell == '#') drawCircle(color, r, Offset((x0 + x) * p + p / 2f, y * p + p / 2f))
                }
            }
            x0 += rows[0].length + 1
        }
    }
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
