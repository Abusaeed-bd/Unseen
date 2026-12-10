/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen.data

import android.content.Context
import kotlin.math.roundToLong

/**
 * Turns mobile data saved into taka, using the price of the user's own data pack.
 * Only mobile data counts: on Wi-Fi, blocking saves data but not money.
 */
object Savings {

    /** Taka for [bytes] at [priceTaka] per [gb] GB, or null when no pack is set. */
    fun taka(bytes: Long, priceTaka: Int, gb: Int): Double? {
        if (priceTaka <= 0 || gb <= 0) return null
        return bytes.toDouble() / (gb * BYTES_PER_GB) * priceTaka
    }

    fun taka(context: Context, bytes: Long): Double? =
        taka(bytes, Prefs.packPriceTaka(context), Prefs.packGb(context))

    /** "৳12" or "৳0.40": whole taka once it reaches 10, otherwise two decimals. */
    fun format(taka: Double): String =
        when {
            taka >= 10 -> "৳" + "%,d".format(taka.roundToLong())
            taka < 0.01 -> "৳0"
            else -> "৳" + "%.2f".format(taka)
        }

    /** Mobile operators count 1 GB as 1024 MB. */
    const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0
}
