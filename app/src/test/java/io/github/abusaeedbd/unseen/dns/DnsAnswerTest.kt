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

import org.junit.Assert.assertEquals
import org.junit.Test

class DnsAnswerTest {
    private fun name(n: String): ByteArray {
        val out = ArrayList<Byte>()
        n.split('.').forEach { label -> out.add(label.length.toByte()); label.forEach { out.add(it.code.toByte()) } }
        out.add(0)
        return out.toByteArray()
    }

    private fun u16(v: Int) = byteArrayOf((v shr 8).toByte(), v.toByte())

    @Test
    fun readsCnameWithCompression() {
        // Header: id, flags (response), 1 question, 2 answers
        val header = u16(0x1234) + u16(0x8180) + u16(1) + u16(2) + u16(0) + u16(0)
        val question = name("metrics.shop.com") + u16(1) + u16(1)
        // Answer 1: pointer to question name (offset 12), CNAME to tracker.example.net
        val target = name("tracker.example.net")
        val a1 = u16(0xC00C) + u16(5) + u16(1) + byteArrayOf(0, 0, 0, 60) + u16(target.size) + target
        // Answer 2: A record for the target (pointer into a1's rdata), 4 bytes
        val targetOffset = header.size + question.size + 12
        val a2 = u16(0xC000 or targetOffset) + u16(1) + u16(1) + byteArrayOf(0, 0, 0, 60) + u16(4) + byteArrayOf(1, 2, 3, 4)
        val msg = header + question + a1 + a2
        assertEquals(listOf("tracker.example.net"), DnsAnswer.cnameTargets(msg))
    }

    @Test
    fun noAnswersIsEmpty() {
        val header = u16(1) + u16(0x8180) + u16(1) + u16(0) + u16(0) + u16(0)
        assertEquals(emptyList<String>(), DnsAnswer.cnameTargets(header + name("a.com") + u16(1) + u16(1)))
    }

    @Test
    fun garbageIsEmpty() {
        assertEquals(emptyList<String>(), DnsAnswer.cnameTargets(byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 63, 1)))
    }
}
