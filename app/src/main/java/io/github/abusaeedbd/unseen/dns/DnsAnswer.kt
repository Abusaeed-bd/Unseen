/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen.dns

/**
 * Reads the CNAME records in a DNS answer. Pure Kotlin, unit-tested.
 *
 * Some sites hide a tracker behind their own address: metrics.shop.com is just another name
 * (a CNAME) for a tracker's server. Looking at where the name really points lets Unseen
 * catch these "cloaked" trackers.
 */
object DnsAnswer {

    private const val HEADER = 12
    private const val TYPE_CNAME = 5
    private const val TYPE_A = 1
    private const val TYPE_AAAA = 28

    /** Every name the answer says the question is an alias for, in order. Empty if none or unreadable. */
    fun cnameTargets(msg: ByteArray): List<String> {
        if (msg.size < HEADER) return emptyList()
        val qd = DnsMessage.u16(msg, 4)
        val an = DnsMessage.u16(msg, 6)
        if (an == 0) return emptyList()
        var p = HEADER
        try {
            repeat(qd) {
                p = skipName(msg, p)
                p += 4
            }
            val out = ArrayList<String>()
            repeat(an) {
                p = skipName(msg, p)
                if (p + 10 > msg.size) return out
                val type = DnsMessage.u16(msg, p)
                val rdLength = DnsMessage.u16(msg, p + 8)
                val rdStart = p + 10
                if (rdStart + rdLength > msg.size) return out
                if (type == TYPE_CNAME) readName(msg, rdStart)?.let { out.add(it.lowercase()) }
                p = rdStart + rdLength
            }
            return out
        } catch (e: IndexOutOfBoundsException) {
            return emptyList()
        }
    }

    /**
     * Every address (A and AAAA records) in the answer, as text in the same form as
     * Packets.ipString. Empty if none or unreadable.
     */
    fun addresses(msg: ByteArray): List<String> {
        if (msg.size < HEADER) return emptyList()
        val qd = DnsMessage.u16(msg, 4)
        val an = DnsMessage.u16(msg, 6)
        if (an == 0) return emptyList()
        var p = HEADER
        try {
            repeat(qd) {
                p = skipName(msg, p)
                p += 4
            }
            val out = ArrayList<String>()
            repeat(an) {
                p = skipName(msg, p)
                if (p + 10 > msg.size) return out
                val type = DnsMessage.u16(msg, p)
                val rdLength = DnsMessage.u16(msg, p + 8)
                val rdStart = p + 10
                if (rdStart + rdLength > msg.size) return out
                if (type == TYPE_A && rdLength == 4) {
                    out.add((0 until 4).joinToString(".") { (msg[rdStart + it].toInt() and 0xFF).toString() })
                } else if (type == TYPE_AAAA && rdLength == 16) {
                    java.net.InetAddress.getByAddress(msg.copyOfRange(rdStart, rdStart + 16)).hostAddress?.let { out.add(it) }
                }
                p = rdStart + rdLength
            }
            return out
        } catch (e: IndexOutOfBoundsException) {
            return emptyList()
        }
    }

    /** Index just after the (possibly compressed) name starting at [start]. */
    private fun skipName(msg: ByteArray, start: Int): Int {
        var p = start
        while (true) {
            val len = msg[p].toInt() and 0xFF
            if (len == 0) return p + 1
            if (len and 0xC0 == 0xC0) return p + 2
            p += 1 + len
        }
    }

    /** Reads a name, following compression pointers (at most 32 jumps). */
    private fun readName(msg: ByteArray, start: Int): String? {
        val sb = StringBuilder()
        var p = start
        var jumps = 0
        while (true) {
            if (p >= msg.size) return null
            val len = msg[p].toInt() and 0xFF
            when {
                len == 0 -> return sb.toString()
                len and 0xC0 == 0xC0 -> {
                    if (p + 1 >= msg.size || ++jumps > 32) return null
                    p = ((len and 0x3F) shl 8) or (msg[p + 1].toInt() and 0xFF)
                }
                else -> {
                    if (p + 1 + len > msg.size) return null
                    if (sb.isNotEmpty()) sb.append('.')
                    for (i in p + 1..p + len) sb.append(Char(msg[i].toInt() and 0xFF))
                    p += 1 + len
                    if (sb.length > 253) return null
                }
            }
        }
    }
}
