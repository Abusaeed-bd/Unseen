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

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Runs the engine against real sockets on this computer, playing the phone's side by hand. */
class TrafficEngineTest {

    private val app = byteArrayOf(10, 0, 0, 2)
    private val local = byteArrayOf(127, 0, 0, 1)
    private val out = LinkedBlockingQueue<ByteArray>()
    var refuse = false
    var cutName: String? = null
    val names = ArrayList<String>()

    private val engine = TrafficEngine(object : TrafficEngine.Host {
        override fun protect(socket: Socket) = true
        override fun protect(socket: DatagramSocket) = true
        override fun write(packet: ByteArray) { out.add(packet) }
        override fun opened(flow: TrafficEngine.Flow) = !refuse
        override fun named(flow: TrafficEngine.Flow, name: String): Boolean { names.add(name); return name != cutName }
        override fun closed(flow: TrafficEngine.Flow) {}
    }).also { it.start() }

    @After fun stop() = engine.stop()

    private fun send(p: ByteArray) = engine.handle(p, p.size)

    private fun next(timeoutMs: Long = 3000, match: (Packets.Ip) -> Boolean = { true }): Pair<Packets.Ip, ByteArray> {
        val end = System.currentTimeMillis() + timeoutMs
        while (true) {
            val left = end - System.currentTimeMillis()
            val p = out.poll(maxOf(1, left), TimeUnit.MILLISECONDS) ?: throw AssertionError("no packet")
            assertValidChecksums(p)
            val ip = Packets.parse(p, p.size)!!
            if (match(ip)) return ip to p
        }
    }

    private fun assertValidChecksums(p: ByteArray) {
        var pseudo = 0L
        if ((p[0].toInt() shr 4) and 0xF == 6) {
            for (i in 8 until 40 step 2) pseudo += Packets.u16(p, i)
            pseudo += (p[6].toInt() and 0xFF) + (p.size - 40)
            assertEquals("transport checksum", 0, Packets.checksum(p, 40, p.size - 40, pseudo))
            return
        }
        assertEquals("ip checksum", 0, Packets.checksum(p, 0, 20, 0L))
        for (i in 12 until 20 step 2) pseudo += Packets.u16(p, i)
        pseudo += (p[9].toInt() and 0xFF) + (p.size - 20)
        assertEquals("transport checksum", 0, Packets.checksum(p, 20, p.size - 20, pseudo))
    }

    private fun tcp(port: Int, srcPort: Int, seq: Long, ack: Long, flags: Int, data: ByteArray = ByteArray(0), mss: Int = 0) =
        Packets.tcp(app, local, srcPort, port, seq, ack, flags, 65535, data, 0, data.size, mss)

    /** Opens a connection the way the phone would; returns the engine's first sequence number + 1. */
    private fun handshake(port: Int, srcPort: Int, isn: Long): Long {
        send(tcp(port, srcPort, isn, 0, Packets.SYN, mss = 1460))
        val (synAck, _) = next { it.has(Packets.SYN) }
        assertTrue(synAck.has(Packets.ACK))
        assertEquals(isn + 1, synAck.ack)
        assertEquals(1460, synAck.mss)
        val ours = (synAck.seq + 1) and 0xFFFFFFFFL
        send(tcp(port, srcPort, isn + 1, ours, Packets.ACK))
        return ours
    }

    @Test
    fun tcpEchoAndClose() {
        val server = ServerSocket(0, 5, InetAddress.getLoopbackAddress())
        thread {
            server.accept().use { c ->
                val b = ByteArray(5)
                var n = 0
                while (n < 5) n += c.getInputStream().read(b, n, 5 - n)
                c.getOutputStream().write(b)
                c.shutdownOutput()
                while (c.getInputStream().read() >= 0) { }
            }
        }
        var ours = handshake(server.localPort, 40001, 1000)
        send(tcp(server.localPort, 40001, 1001, ours, Packets.ACK or Packets.PSH, "hello".toByteArray()))
        val (data, raw) = next { it.payloadLength > 0 }
        assertEquals("hello", String(raw, data.payloadOffset, data.payloadLength))
        assertEquals(1006, data.ack)
        ours = (ours + 5) and 0xFFFFFFFFL
        send(tcp(server.localPort, 40001, 1006, ours, Packets.ACK))
        val (fin, _) = next { it.has(Packets.FIN) }
        assertEquals(ours, fin.seq)
        send(tcp(server.localPort, 40001, 1006, ours + 1, Packets.ACK or Packets.FIN))
        val (lastAck, _) = next { it.has(Packets.ACK) && it.ack == 1007L }
        assertNotNull(lastAck)
        server.close()
    }

    @Test
    fun largeDownloadArrivesWhole() {
        val payload = ByteArray(400_000) { (it * 31 + 7).toByte() }
        val server = ServerSocket(0, 5, InetAddress.getLoopbackAddress())
        thread {
            server.accept().use { c ->
                c.getOutputStream().write(payload)
                c.shutdownOutput()
                while (c.getInputStream().read() >= 0) { }
            }
        }
        val ours = handshake(server.localPort, 40002, 5000)
        val got = ByteArrayOutputStream()
        var expect = ours
        while (true) {
            val (ip, raw) = next(5000) { true }
            if (ip.payloadLength > 0) {
                if (ip.seq == expect) {
                    got.write(raw, ip.payloadOffset, ip.payloadLength)
                    expect = (expect + ip.payloadLength) and 0xFFFFFFFFL
                }
                send(tcp(server.localPort, 40002, 5001, expect, Packets.ACK))
            }
            if (ip.has(Packets.FIN) && ip.seq == expect) break
        }
        assertArrayEquals(payload, got.toByteArray())
        server.close()
    }

    @Test
    fun uploadArrivesWhole() {
        val payload = ByteArray(200_000) { (it * 13 + 1).toByte() }
        val server = ServerSocket(0, 5, InetAddress.getLoopbackAddress())
        val received = LinkedBlockingQueue<ByteArray>()
        thread {
            server.accept().use { c -> received.add(c.getInputStream().readBytes()) }
        }
        val ours = handshake(server.localPort, 40003, 9000)
        var seq = 9001L
        var off = 0
        while (off < payload.size) {
            val len = minOf(1400, payload.size - off)
            send(tcp(server.localPort, 40003, seq, ours, Packets.ACK, payload.copyOfRange(off, off + len)))
            next { it.has(Packets.ACK) && it.ack == (seq + len) }
            seq += len; off += len
        }
        send(tcp(server.localPort, 40003, seq, ours, Packets.ACK or Packets.FIN))
        assertArrayEquals(payload, received.poll(5, TimeUnit.SECONDS))
        server.close()
    }

    private val app6 = java.net.InetAddress.getByName("fd5e:7e1d:4c2a:1::2").address
    private val local6 = java.net.InetAddress.getByName("::1").address

    private fun hasIpv6Loopback(): Boolean = try {
        ServerSocket(0, 1, java.net.InetAddress.getByName("::1")).close(); true
    } catch (e: Exception) { false }

    @Test
    fun ipv6TcpEcho() {
        org.junit.Assume.assumeTrue(hasIpv6Loopback())
        val server = ServerSocket(0, 5, java.net.InetAddress.getByName("::1"))
        thread {
            server.accept().use { c ->
                val b = ByteArray(4)
                var n = 0
                while (n < 4) n += c.getInputStream().read(b, n, 4 - n)
                c.getOutputStream().write(b)
                c.shutdownOutput()
                while (c.getInputStream().read() >= 0) { }
            }
        }
        val port = server.localPort
        send(Packets.tcp(app6, local6, 41000, port, 77, 0, Packets.SYN, 65535, mss = 1440))
        val (synAck, raw0) = next { it.has(Packets.SYN) }
        assertEquals(6, (raw0[0].toInt() shr 4) and 0xF)
        assertEquals(1440, synAck.mss)
        val ours = (synAck.seq + 1) and 0xFFFFFFFFL
        send(Packets.tcp(app6, local6, 41000, port, 78, ours, Packets.ACK, 65535))
        val d = "v6!!".toByteArray()
        send(Packets.tcp(app6, local6, 41000, port, 78, ours, Packets.ACK or Packets.PSH, 65535, d, 0, d.size))
        val (data, raw) = next { it.payloadLength > 0 }
        assertEquals("v6!!", String(raw, data.payloadOffset, data.payloadLength))
        server.close()
    }

    @Test
    fun ipv6UdpEcho() {
        org.junit.Assume.assumeTrue(hasIpv6Loopback())
        val server = DatagramSocket(0, java.net.InetAddress.getByName("::1"))
        thread {
            val b = ByteArray(1500)
            val p = DatagramPacket(b, b.size)
            server.receive(p)
            server.send(DatagramPacket(b, p.length, p.socketAddress))
        }
        send(Packets.udp(app6, local6, 50001, server.localPort, "hi6".toByteArray()))
        val (ip, raw) = next { it.protocol == Packets.UDP }
        assertEquals("hi6", String(raw, ip.payloadOffset, ip.payloadLength))
        server.close()
    }

    /** Runs everywhere: IPv6 packets in and out of the engine, even without IPv6 on this computer. */
    @Test
    fun ipv6FailedConnectGetsIpv6Reset() {
        send(Packets.tcp(app6, local6, 41001, 9, 500, 0, Packets.SYN, 65535, mss = 1440))
        val (rst, raw) = next(20_000) { true }
        assertEquals(6, (raw[0].toInt() shr 4) and 0xF)
        assertTrue(rst.has(Packets.RST))
        assertEquals(501L, rst.ack)
        assertArrayEquals(local6, rst.src)
        assertArrayEquals(app6, rst.dst)
        assertEquals(9, rst.srcPort)
        assertEquals(41001, rst.dstPort)
    }

    @Test
    fun ipv6PacketsRoundTrip() {
        val data = "hello six".toByteArray()
        val p = Packets.tcp(app6, local6, 1234, 443, 10, 20, Packets.ACK or Packets.PSH, 1000, data, 0, data.size)
        assertValidChecksums(p)
        val ip = Packets.parse(p, p.size)!!
        assertEquals(Packets.TCP, ip.protocol)
        assertEquals(1234, ip.srcPort)
        assertEquals(443, ip.dstPort)
        assertEquals(10L, ip.seq)
        assertEquals("hello six", String(p, ip.payloadOffset, ip.payloadLength))
        val u = Packets.udp(local6, app6, 53, 5555, data)
        assertValidChecksums(u)
        val ui = Packets.parse(u, u.size)!!
        assertEquals(Packets.UDP, ui.protocol)
        assertEquals(data.size, ui.payloadLength)
        assertEquals("0:0:0:0:0:0:0:1", Packets.ipString(local6))
    }

    @Test
    fun refusedConnectionGetsReset() {
        refuse = true
        send(tcp(9, 40004, 1, 0, Packets.SYN))
        val (rst, _) = next { true }
        assertTrue(rst.has(Packets.RST))
        assertEquals(2L, rst.ack)
    }

    @Test
    fun closedPortGetsReset() {
        val s = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
        val port = s.localPort
        s.close()
        send(tcp(port, 40005, 1, 0, Packets.SYN))
        val (rst, _) = next(5000) { true }
        assertTrue(rst.has(Packets.RST))
    }

    @Test
    fun udpEcho() {
        val server = DatagramSocket(0, InetAddress.getLoopbackAddress())
        thread {
            val b = ByteArray(1500)
            val p = DatagramPacket(b, b.size)
            server.receive(p)
            server.send(DatagramPacket(b, p.length, p.socketAddress))
        }
        send(Packets.udp(app, local, 50000, server.localPort, "ping!".toByteArray()))
        val (ip, raw) = next { it.protocol == Packets.UDP }
        assertEquals("ping!", String(raw, ip.payloadOffset, ip.payloadLength))
        assertEquals(50000, ip.dstPort)
        assertEquals(server.localPort, ip.srcPort)
        server.close()
    }

    @Test
    fun websiteNameIsReadAndCanBeCut() {
        cutName = "tracker.example"
        val server = ServerSocket(0, 5, InetAddress.getLoopbackAddress())
        thread { try { server.accept().use { it.getInputStream().readBytes() } } catch (e: Exception) { } }
        val ours = handshake(server.localPort, 40006, 100)
        send(tcp(server.localPort, 40006, 101, ours, Packets.ACK or Packets.PSH, SniTest.clientHello("tracker.example")))
        val (rst, _) = next { it.has(Packets.RST) }
        assertNotNull(rst)
        assertEquals(listOf("tracker.example"), names)
        server.close()
    }
}

class SniTest {
    companion object {
        /** A minimal TLS 1.2 ClientHello carrying [name] in server_name. */
        fun clientHello(name: String): ByteArray {
            val n = name.toByteArray()
            val sniExt = ByteArrayOutputStream().apply {
                write(byteArrayOf(0, 0))                              // type server_name
                val listLen = 3 + n.size
                write(byteArrayOf(((listLen + 2) shr 8).toByte(), (listLen + 2).toByte()))
                write(byteArrayOf((listLen shr 8).toByte(), listLen.toByte()))
                write(0)
                write(byteArrayOf((n.size shr 8).toByte(), n.size.toByte()))
                write(n)
            }.toByteArray()
            val body = ByteArrayOutputStream().apply {
                write(byteArrayOf(3, 3)); write(ByteArray(32)); write(0)          // version, random, no session id
                write(byteArrayOf(0, 2, 0x13, 0x01)); write(byteArrayOf(1, 0))    // one cipher, no compression
                write(byteArrayOf((sniExt.size shr 8).toByte(), sniExt.size.toByte())); write(sniExt)
            }.toByteArray()
            val hs = byteArrayOf(1, 0, (body.size shr 8).toByte(), body.size.toByte()) + body
            return byteArrayOf(0x16, 3, 1, (hs.size shr 8).toByte(), hs.size.toByte()) + hs
        }
    }

    @Test
    fun readsName() {
        val b = clientHello("www.example.com")
        assertEquals("www.example.com", Sni.read(b, 0, b.size))
    }

    @Test
    fun ignoresOtherData() {
        val b = "GET / HTTP/1.1\r\nHost: example.com\r\n\r\n".toByteArray()
        assertEquals(null, Sni.read(b, 0, b.size))
    }
}
