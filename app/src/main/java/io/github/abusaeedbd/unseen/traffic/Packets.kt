/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen.traffic

/**
 * IPv4/IPv6 + TCP/UDP packets for full traffic mode. Pure Kotlin, so the whole engine can be
 * tested on a computer with real sockets.
 */
object Packets {

    const val TCP = 6
    const val UDP = 17

    const val FIN = 0x01
    const val SYN = 0x02
    const val RST = 0x04
    const val PSH = 0x08
    const val ACK = 0x10

    fun u16(b: ByteArray, i: Int): Int = ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)
    fun u32(b: ByteArray, i: Int): Long =
        ((b[i].toLong() and 0xFF) shl 24) or ((b[i + 1].toLong() and 0xFF) shl 16) or
            ((b[i + 2].toLong() and 0xFF) shl 8) or (b[i + 3].toLong() and 0xFF)

    fun put16(b: ByteArray, i: Int, v: Int) {
        b[i] = (v shr 8).toByte(); b[i + 1] = v.toByte()
    }

    fun put32(b: ByteArray, i: Int, v: Long) {
        b[i] = (v shr 24).toByte(); b[i + 1] = (v shr 16).toByte(); b[i + 2] = (v shr 8).toByte(); b[i + 3] = v.toByte()
    }

    /** The parts of an IPv4 packet the engine needs. Ports are 0 for other protocols. */
    class Ip(
        val protocol: Int,
        val src: ByteArray,
        val dst: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        /** TCP only. */
        val seq: Long,
        val ack: Long,
        val flags: Int,
        val window: Int,
        /** MSS option on a SYN, or 0. */
        val mss: Int,
        val payloadOffset: Int,
        val payloadLength: Int,
    ) {
        fun has(flag: Int) = flags and flag != 0
    }

    /**
     * Reads an IPv4 or IPv6 TCP/UDP packet; null for anything else (ICMP, fragments, IPv6
     * extension headers, junk).
     */
    fun parse(buf: ByteArray, length: Int): Ip? {
        if (length < 20) return null
        val ihl: Int
        val total: Int
        val protocol: Int
        val src: ByteArray
        val dst: ByteArray
        when ((buf[0].toInt() shr 4) and 0xF) {
            4 -> {
                ihl = (buf[0].toInt() and 0x0F) * 4
                if (ihl < 20 || length < ihl) return null
                if (u16(buf, 6) and 0x3FFF != 0) return null   // fragments
                total = minOf(u16(buf, 2), length)
                protocol = buf[9].toInt() and 0xFF
                src = buf.copyOfRange(12, 16)
                dst = buf.copyOfRange(16, 20)
            }
            6 -> {
                if (length < 40) return null
                ihl = 40
                total = minOf(40 + u16(buf, 4), length)
                protocol = buf[6].toInt() and 0xFF
                src = buf.copyOfRange(8, 24)
                dst = buf.copyOfRange(24, 40)
            }
            else -> return null
        }
        when (protocol) {
            TCP -> {
                if (total < ihl + 20) return null
                val t = ihl
                val dataOffset = ((buf[t + 12].toInt() shr 4) and 0xF) * 4
                if (dataOffset < 20 || total < t + dataOffset) return null
                val flags = buf[t + 13].toInt() and 0x3F
                var mss = 0
                if (flags and SYN != 0) {
                    var o = t + 20
                    while (o < t + dataOffset) {
                        val kind = buf[o].toInt() and 0xFF
                        if (kind == 0) break
                        if (kind == 1) { o++; continue }
                        if (o + 1 >= t + dataOffset) break
                        val len = buf[o + 1].toInt() and 0xFF
                        if (len < 2) break
                        if (kind == 2 && len == 4) mss = u16(buf, o + 2)
                        o += len
                    }
                }
                return Ip(
                    TCP, src, dst, u16(buf, t), u16(buf, t + 2),
                    u32(buf, t + 4), u32(buf, t + 8), flags, u16(buf, t + 14), mss,
                    t + dataOffset, total - t - dataOffset,
                )
            }
            UDP -> {
                if (total < ihl + 8) return null
                val len = minOf(u16(buf, ihl + 4), total - ihl) - 8
                if (len < 0) return null
                return Ip(UDP, src, dst, u16(buf, ihl), u16(buf, ihl + 2), 0, 0, 0, 0, 0, ihl + 8, len)
            }
            else -> return null
        }
    }

    /** Builds an IPv4 + TCP packet. [mss] > 0 adds the MSS option (for SYN-ACK). */
    fun tcp(
        src: ByteArray, dst: ByteArray, srcPort: Int, dstPort: Int,
        seq: Long, ack: Long, flags: Int, window: Int,
        payload: ByteArray? = null, offset: Int = 0, length: Int = 0, mss: Int = 0,
    ): ByteArray {
        val tcpHeader = if (mss > 0) 24 else 20
        val hl = headerLength(src)
        val total = hl + tcpHeader + length
        val p = ByteArray(total)
        ipHeader(p, total, TCP, src, dst)
        val t = hl
        put16(p, t, srcPort)
        put16(p, t + 2, dstPort)
        put32(p, t + 4, seq and 0xFFFFFFFFL)
        put32(p, t + 8, ack and 0xFFFFFFFFL)
        p[t + 12] = ((tcpHeader / 4) shl 4).toByte()
        p[t + 13] = flags.toByte()
        put16(p, t + 14, window)
        if (mss > 0) {
            p[t + 20] = 2; p[t + 21] = 4; put16(p, t + 22, mss)
        }
        if (length > 0) System.arraycopy(payload!!, offset, p, t + tcpHeader, length)
        put16(p, t + 16, transportChecksum(p, TCP, hl, tcpHeader + length))
        return p
    }

    /** Builds an IPv4 + UDP packet, with its checksum. */
    fun udp(src: ByteArray, dst: ByteArray, srcPort: Int, dstPort: Int, payload: ByteArray, length: Int = payload.size): ByteArray {
        val hl = headerLength(src)
        val total = hl + 8 + length
        val p = ByteArray(total)
        ipHeader(p, total, UDP, src, dst)
        put16(p, hl, srcPort)
        put16(p, hl + 2, dstPort)
        put16(p, hl + 4, 8 + length)
        System.arraycopy(payload, 0, p, hl + 8, length)
        val c = transportChecksum(p, UDP, hl, 8 + length)
        put16(p, hl + 6, if (c == 0) 0xFFFF else c)
        return p
    }

    fun headerLength(address: ByteArray) = if (address.size == 16) 40 else 20

    private fun ipHeader(p: ByteArray, total: Int, protocol: Int, src: ByteArray, dst: ByteArray) {
        if (src.size == 16) {
            p[0] = 0x60
            put16(p, 4, total - 40)
            p[6] = protocol.toByte()
            p[7] = 64
            System.arraycopy(src, 0, p, 8, 16)
            System.arraycopy(dst, 0, p, 24, 16)
            return
        }
        p[0] = 0x45
        put16(p, 2, total)
        put16(p, 6, 0x4000)
        p[8] = 64
        p[9] = protocol.toByte()
        System.arraycopy(src, 0, p, 12, 4)
        System.arraycopy(dst, 0, p, 16, 4)
        put16(p, 10, checksum(p, 0, 20, 0L))
    }

    /** TCP/UDP checksum over the pseudo-header and the segment starting at [hl]. */
    private fun transportChecksum(p: ByteArray, protocol: Int, hl: Int, length: Int): Int {
        var pseudo = 0L
        if (hl == 40) for (i in 8 until 40 step 2) pseudo += u16(p, i)
        else for (i in 12 until 20 step 2) pseudo += u16(p, i)
        pseudo += protocol
        pseudo += length
        return checksum(p, hl, length, pseudo)
    }

    fun checksum(b: ByteArray, offset: Int, length: Int, initial: Long): Int {
        var sum = initial
        var i = offset
        val end = offset + length
        while (i + 1 < end) { sum += u16(b, i); i += 2 }
        if (i < end) sum += (b[i].toInt() and 0xFF) shl 8
        while (sum shr 16 != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return sum.inv().toInt() and 0xFFFF
    }

    /** "1.2.3.4" or Java's IPv6 text form; [io.github.abusaeedbd.unseen.dns.DnsAnswer] uses the same. */
    fun ipString(b: ByteArray): String =
        if (b.size == 4) (0 until 4).joinToString(".") { (b[it].toInt() and 0xFF).toString() }
        else java.net.InetAddress.getByAddress(b).hostAddress ?: ""
}

/** Reads the website name (SNI) from the first message of a TLS connection, or null. */
object Sni {
    fun read(b: ByteArray, offset: Int, length: Int): String? {
        try {
            var p = offset
            val end = offset + length
            if (length < 43 || b[p].toInt() != 0x16) return null          // TLS handshake record
            p += 5
            if (b[p].toInt() != 0x01) return null                         // ClientHello
            p += 4 + 2 + 32                                                // type+len, version, random
            if (p >= end) return null
            p += 1 + (b[p].toInt() and 0xFF)                              // session id
            if (p + 2 > end) return null
            p += 2 + Packets.u16(b, p)                                     // cipher suites
            if (p >= end) return null
            p += 1 + (b[p].toInt() and 0xFF)                              // compression
            if (p + 2 > end) return null
            val extEnd = minOf(end, p + 2 + Packets.u16(b, p))
            p += 2
            while (p + 4 <= extEnd) {
                val type = Packets.u16(b, p)
                val len = Packets.u16(b, p + 2)
                p += 4
                if (type == 0 && p + 5 <= extEnd) {
                    // server_name list: list length (2), name type (1), name length (2), name
                    if (b[p + 2].toInt() != 0) return null
                    val nameLen = Packets.u16(b, p + 3)
                    if (p + 5 + nameLen > extEnd || nameLen == 0 || nameLen > 253) return null
                    val sb = StringBuilder(nameLen)
                    for (i in 0 until nameLen) sb.append(Char(b[p + 5 + i].toInt() and 0xFF))
                    return sb.toString().lowercase()
                }
                p += len
            }
            return null
        } catch (e: IndexOutOfBoundsException) {
            return null
        }
    }
}
