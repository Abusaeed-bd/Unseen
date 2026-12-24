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

import java.io.IOException
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import java.nio.channels.SelectionKey
import java.nio.channels.Selector
import java.nio.channels.SocketChannel
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

/**
 * Full traffic mode (experimental): every IPv4 connection from the phone's apps comes into
 * Unseen, and Unseen makes the same connection itself, so it can see which app talks to
 * which server, also when no DNS lookup was made.
 *
 * TCP is ended here and re-made with a normal socket: a small TCP that only has to talk to
 * the phone's own network stack over the VPN interface (no loss to speak of, no reordering),
 * so it keeps things simple: fixed window, no window scaling, plain retransmission.
 * Everything runs on one thread with a Selector; nothing here touches Android, so it can be
 * tested on a computer with real sockets.
 */
class TrafficEngine(private val host: Host) {

    interface Host {
        fun protect(socket: Socket): Boolean
        fun protect(socket: DatagramSocket): Boolean
        /** Sends a packet back to the apps (into the VPN interface). */
        fun write(packet: ByteArray)
        /** A new connection; return false to refuse it. Called on the engine thread. */
        fun opened(flow: Flow): Boolean
        /** The website name was read from the connection (TLS SNI); return false to cut it. */
        fun named(flow: Flow, name: String): Boolean
        fun closed(flow: Flow)
    }

    class Flow(
        val protocol: Int,
        val src: ByteArray,
        val srcPort: Int,
        val dst: ByteArray,
        val dstPort: Int,
    ) {
        val dstIp: String = Packets.ipString(dst)
        @Volatile var uid: Int = -1
        @Volatile var app: String = "unknown"
        @Volatile var name: String? = null
        @Volatile var bytesUp: Long = 0
        @Volatile var bytesDown: Long = 0
        /** Set by the host: Unseen saw a DNS lookup for this address. */
        @Volatile var lookedUp: Boolean = false
        /** Set by the host: already counted in the connection list when it opened. */
        @Volatile var counted: Boolean = false
        @Volatile var cut: Boolean = false
        val startedAt: Long = System.currentTimeMillis()
    }

    /** Counters for the report and for the safety check that turns this mode off if it isn't working. */
    val tcpOpened = AtomicInteger()
    val tcpConnected = AtomicInteger()
    val tcpFailed = AtomicInteger()
    val udpFlows = AtomicInteger()
    val refused = AtomicInteger()
    val cutByName = AtomicInteger()
    /** Different servers apps tried to reach since the last [takeDistinctDestinations] (capped). */
    private val destinationsSince = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
    /** How many different servers apps tried to reach since the last call; starts counting afresh. */
    fun takeDistinctDestinations(): Int {
        val n = destinationsSince.size
        destinationsSince.clear()
        return n
    }

    @Volatile var sessionsNow = 0
        private set
    @Volatile var lastError: String? = null
        private set

    private val inbox = ConcurrentLinkedQueue<ByteArray>()
    private val selector: Selector = Selector.open()
    private val tcp = HashMap<String, TcpSession>()
    private val udp = HashMap<String, UdpSession>()
    @Volatile private var stopped = false
    private val thread = Thread(null, { loop() }, "unseen-traffic", 1 shl 20)

    fun start() = thread.start()

    fun stop() {
        stopped = true
        selector.wakeup()
        try { thread.join(2000) } catch (e: InterruptedException) { }
    }

    /** Hands a packet from the VPN interface to the engine (copied; returns at once). */
    fun handle(buf: ByteArray, length: Int) {
        if (stopped) return
        inbox.offer(buf.copyOf(length))
        selector.wakeup()
    }

    // ------------------------------------------------------------------ loop

    private fun loop() {
        var lastTimer = 0L
        try {
            while (!stopped) {
                selector.select(TIMER_MS)
                while (true) {
                    val p = inbox.poll() ?: break
                    try { onPacket(p) } catch (e: Exception) { lastError = e.toString() }
                }
                val keys = selector.selectedKeys().iterator()
                while (keys.hasNext()) {
                    val key = keys.next()
                    keys.remove()
                    try {
                        when (val s = key.attachment()) {
                            is TcpSession -> onTcpReady(s, key)
                            is UdpSession -> onUdpReady(s)
                        }
                    } catch (e: Exception) {
                        lastError = e.toString()
                        (key.attachment() as? TcpSession)?.let { reset(it) }
                        (key.attachment() as? UdpSession)?.let { closeUdp(it) }
                    }
                }
                val now = System.currentTimeMillis()
                if (now - lastTimer >= TIMER_MS) {
                    lastTimer = now
                    timers(now)
                }
                sessionsNow = tcp.size + udp.size
            }
        } catch (e: Exception) {
            lastError = e.toString()
        } finally {
            tcp.values.toList().forEach { close(it) }
            udp.values.toList().forEach { closeUdp(it) }
            try { selector.close() } catch (e: IOException) { }
        }
    }

    private fun onPacket(p: ByteArray) {
        val ip = Packets.parse(p, p.size) ?: return
        when (ip.protocol) {
            Packets.TCP -> onTcp(ip, p)
            Packets.UDP -> onUdp(ip, p)
        }
    }

    // ------------------------------------------------------------------ TCP

    private class TcpSession(val key: String, val flow: Flow) {
        lateinit var channel: SocketChannel
        var selKey: SelectionKey? = null
        var connected = false
        var synAcked = false          // the app acknowledged our SYN-ACK
        var ourIsn = 0L
        var sndUna = 0L               // oldest byte the app hasn't acknowledged
        var sndNxt = 0L               // next byte we send
        var rcvNxt = 0L               // next byte we expect from the app
        var appWindow = 65535
        var appMss = 536
        var ourMss = MSS
        val toRemote = ArrayDeque<ByteBuffer>()
        var pendingBytes = 0
        val unacked = ByteQueue()     // bytes sent to the app, not yet acknowledged
        var appFin = false
        var remoteEof = false
        var finSent = false
        var finAcked = false
        var nameChecked = false
        var lastActivity = System.currentTimeMillis()
        var lastProgress = System.currentTimeMillis()
        var retries = 0
    }

    private fun tcpKey(ip: Packets.Ip) = "${ip.srcPort}>${Packets.ipString(ip.dst)}:${ip.dstPort}"

    private fun onTcp(ip: Packets.Ip, p: ByteArray) {
        val key = tcpKey(ip)
        val s = tcp[key]
        if (s == null) {
            if (ip.has(Packets.RST)) return
            if (!ip.has(Packets.SYN) || ip.has(Packets.ACK)) {
                // Not a connection we know (for example from before a restart): tell the app.
                sendRaw(ip.dst, ip.src, ip.dstPort, ip.srcPort, ip.ack, ip.seq + ip.payloadLength + (if (ip.has(Packets.FIN)) 1 else 0), Packets.RST or Packets.ACK)
                return
            }
            openTcp(key, ip)
            return
        }
        s.lastActivity = System.currentTimeMillis()
        if (ip.has(Packets.RST)) { close(s); return }
        if (ip.has(Packets.SYN)) {
            // The app sent its SYN again: answer again if we already did.
            if (s.connected && !s.synAcked) sendSynAck(s)
            return
        }
        if (ip.has(Packets.ACK)) onAck(s, ip)
        if (ip.payloadLength > 0) {
            if (ip.seq == s.rcvNxt && !s.appFin) {
                if (s.pendingBytes + ip.payloadLength > MAX_PENDING) return  // full: the app sends it again later
                if (!s.nameChecked) {
                    s.nameChecked = true
                    Sni.read(p, ip.payloadOffset, ip.payloadLength)?.let { name ->
                        s.flow.name = name
                        if (!host.named(s.flow, name)) { s.flow.cut = true; cutByName.incrementAndGet(); reset(s); return }
                    }
                }
                s.toRemote.add(ByteBuffer.wrap(p.copyOfRange(ip.payloadOffset, ip.payloadOffset + ip.payloadLength)))
                s.pendingBytes += ip.payloadLength
                s.rcvNxt = (s.rcvNxt + ip.payloadLength) and MASK
                s.flow.bytesUp += ip.payloadLength
                sendAck(s)
            } else {
                sendAck(s)  // old or out of order: say again what we expect
            }
        }
        if (ip.has(Packets.FIN) && !s.appFin && ((ip.seq + ip.payloadLength) and MASK) == s.rcvNxt) {
            s.appFin = true
            s.rcvNxt = (s.rcvNxt + 1) and MASK
            sendAck(s)
            if (s.toRemote.isEmpty() && s.connected) shutdownOutput(s)
        }
        updateOps(s)
        closeIfDone(s)
    }

    private fun openTcp(key: String, ip: Packets.Ip) {
        val flow = Flow(Packets.TCP, ip.src, ip.srcPort, ip.dst, ip.dstPort)
        tcpOpened.incrementAndGet()
        if (destinationsSince.size < 64) destinationsSince.add(ip.dst.contentHashCode())
        if (tcp.size >= MAX_TCP) evictOldestTcp()
        val refuse = try { !host.opened(flow) } catch (e: Exception) { false }
        if (refuse) {
            refused.incrementAndGet()
            sendRaw(ip.dst, ip.src, ip.dstPort, ip.srcPort, 0, ip.seq + 1, Packets.RST or Packets.ACK)
            return
        }
        val s = TcpSession(key, flow)
        s.rcvNxt = (ip.seq + 1) and MASK
        val ourMss = if (ip.dst.size == 16) MSS6 else MSS
        s.ourMss = ourMss
        s.appMss = if (ip.mss in 1..ourMss) ip.mss else if (ip.mss > ourMss) ourMss else 536
        s.appWindow = ip.window
        s.ourIsn = Random.nextLong(0, 0xFFFFFFFFL)
        try {
            val ch = SocketChannel.open()
            s.channel = ch
            ch.configureBlocking(false)
            if (!host.protect(ch.socket())) throw IOException("protect failed")
            tcp[key] = s
            val done = ch.connect(InetSocketAddress(InetAddress.getByAddress(ip.dst), ip.dstPort))
            s.selKey = ch.register(selector, if (done) 0 else SelectionKey.OP_CONNECT, s)
            if (done) onConnected(s)
        } catch (e: Exception) {
            lastError = e.toString()
            tcpFailed.incrementAndGet()
            tcp.remove(key)
            try { s.channel.close() } catch (x: Exception) { }
            sendRaw(ip.dst, ip.src, ip.dstPort, ip.srcPort, 0, ip.seq + 1, Packets.RST or Packets.ACK)
            host.closed(flow)
        }
    }

    private fun onConnected(s: TcpSession) {
        s.connected = true
        tcpConnected.incrementAndGet()
        s.sndUna = (s.ourIsn + 1) and MASK
        s.sndNxt = s.sndUna
        s.lastProgress = System.currentTimeMillis()
        sendSynAck(s)
        updateOps(s)
    }

    private fun sendSynAck(s: TcpSession) {
        val f = s.flow
        host.write(Packets.tcp(f.dst, f.src, f.dstPort, f.srcPort, s.ourIsn, s.rcvNxt, Packets.SYN or Packets.ACK, WINDOW, mss = s.ourMss))
    }

    private fun onAck(s: TcpSession, ip: Packets.Ip) {
        s.appWindow = ip.window
        val ack = ip.ack
        if (!s.synAcked && s.connected && ack == s.sndUna) {
            s.synAcked = true
            s.lastProgress = System.currentTimeMillis()
        }
        val limit = (s.sndNxt + if (s.finSent) 1 else 0) and MASK
        val advanced = diff(ack, s.sndUna)
        if (advanced in 1..diff(limit, s.sndUna)) {
            val dataAcked = minOf(advanced.toInt(), s.unacked.size)
            s.unacked.drop(dataAcked)
            s.sndUna = (s.sndUna + dataAcked) and MASK
            if (s.finSent && ack == limit) s.finAcked = true
            s.lastProgress = System.currentTimeMillis()
            s.retries = 0
        }
    }

    private fun onTcpReady(s: TcpSession, key: SelectionKey) {
        if (!key.isValid) return
        if (key.isConnectable) {
            try {
                if (s.channel.finishConnect()) onConnected(s)
            } catch (e: IOException) {
                tcpFailed.incrementAndGet()
                lastError = e.toString()
                val f = s.flow
                sendRaw(f.dst, f.src, f.dstPort, f.srcPort, 0, s.rcvNxt, Packets.RST or Packets.ACK)
                close(s)
                return
            }
        }
        if (key.isValid && key.isWritable) flushToRemote(s)
        if (key.isValid && key.isReadable) readFromRemote(s)
        if (tcp[s.key] === s) { updateOps(s); closeIfDone(s) }
    }

    private val readBuf = ByteBuffer.allocate(64 * 1024)

    private fun readFromRemote(s: TcpSession) {
        val room = s.appWindow - s.unacked.size
        if (room <= 0) return
        readBuf.clear()
        readBuf.limit(minOf(room, readBuf.capacity()))
        val n = try { s.channel.read(readBuf) } catch (e: IOException) { reset(s); return }
        s.lastActivity = System.currentTimeMillis()
        if (n < 0) {
            s.remoteEof = true
            if (s.unacked.size == 0) s.lastProgress = System.currentTimeMillis()
            sendFin(s)
            return
        }
        if (n == 0) return
        val data = readBuf.array()
        var off = 0
        while (off < n) {
            val len = minOf(s.appMss, n - off)
            val f = s.flow
            host.write(Packets.tcp(f.dst, f.src, f.dstPort, f.srcPort, s.sndNxt, s.rcvNxt, Packets.ACK or Packets.PSH, WINDOW, data, off, len))
            if (s.unacked.size == 0) s.lastProgress = System.currentTimeMillis()
            s.unacked.add(data, off, len)
            s.sndNxt = (s.sndNxt + len) and MASK
            off += len
        }
        s.flow.bytesDown += n
    }

    private fun sendFin(s: TcpSession) {
        if (s.finSent) return
        s.finSent = true
        val f = s.flow
        host.write(Packets.tcp(f.dst, f.src, f.dstPort, f.srcPort, s.sndNxt, s.rcvNxt, Packets.FIN or Packets.ACK, WINDOW))
    }

    private fun flushToRemote(s: TcpSession) {
        while (s.toRemote.isNotEmpty()) {
            val b = s.toRemote.peek()
            val n = try { s.channel.write(b) } catch (e: IOException) { reset(s); return }
            s.pendingBytes -= n
            if (b.hasRemaining()) break
            s.toRemote.poll()
        }
        if (s.toRemote.isEmpty() && s.appFin) shutdownOutput(s)
    }

    private fun shutdownOutput(s: TcpSession) {
        try { s.channel.shutdownOutput() } catch (e: IOException) { }
    }

    private fun updateOps(s: TcpSession) {
        val k = s.selKey ?: return
        if (!k.isValid) return
        var ops = 0
        if (!s.connected) ops = SelectionKey.OP_CONNECT
        else {
            if (s.toRemote.isNotEmpty()) ops = ops or SelectionKey.OP_WRITE
            if (s.synAcked && !s.remoteEof && s.appWindow - s.unacked.size > 0) ops = ops or SelectionKey.OP_READ
        }
        if (k.interestOps() != ops) k.interestOps(ops)
    }

    private fun closeIfDone(s: TcpSession) {
        if (s.appFin && s.remoteEof && s.finAcked && s.toRemote.isEmpty()) close(s)
    }

    private fun sendAck(s: TcpSession) {
        val f = s.flow
        host.write(Packets.tcp(f.dst, f.src, f.dstPort, f.srcPort, s.sndNxt + if (s.finSent) 1 else 0, s.rcvNxt, Packets.ACK, WINDOW))
    }

    private fun reset(s: TcpSession) {
        val f = s.flow
        sendRaw(f.dst, f.src, f.dstPort, f.srcPort, s.sndNxt, s.rcvNxt, Packets.RST or Packets.ACK)
        close(s)
    }

    private fun close(s: TcpSession) {
        if (tcp.remove(s.key) == null) return
        try { s.selKey?.cancel() } catch (e: Exception) { }
        try { s.channel.close() } catch (e: Exception) { }
        try { host.closed(s.flow) } catch (e: Exception) { }
    }

    private fun evictOldestTcp() {
        tcp.values.minByOrNull { it.lastActivity }?.let { reset(it) }
    }

    private fun sendRaw(src: ByteArray, dst: ByteArray, srcPort: Int, dstPort: Int, seq: Long, ack: Long, flags: Int) {
        host.write(Packets.tcp(src, dst, srcPort, dstPort, seq and MASK, ack and MASK, flags, 0))
    }

    // ------------------------------------------------------------------ UDP

    private class UdpSession(val key: String, val flow: Flow, val channel: DatagramChannel) {
        var lastActivity = System.currentTimeMillis()
    }

    private val udpBuf = ByteBuffer.allocate(65535)

    private fun onUdp(ip: Packets.Ip, p: ByteArray) {
        val key = "${ip.srcPort}>${Packets.ipString(ip.dst)}:${ip.dstPort}"
        var s = udp[key]
        if (s == null) {
            val flow = Flow(Packets.UDP, ip.src, ip.srcPort, ip.dst, ip.dstPort)
            val refuse = try { !host.opened(flow) } catch (e: Exception) { false }
            if (refuse) { refused.incrementAndGet(); return }
            if (udp.size >= MAX_UDP) udp.values.minByOrNull { it.lastActivity }?.let { closeUdp(it) }
            try {
                val ch = DatagramChannel.open()
                ch.configureBlocking(false)
                if (!host.protect(ch.socket())) { ch.close(); return }
                ch.connect(InetSocketAddress(InetAddress.getByAddress(ip.dst), ip.dstPort))
                s = UdpSession(key, flow, ch)
                ch.register(selector, SelectionKey.OP_READ, s)
                udp[key] = s
                udpFlows.incrementAndGet()
            } catch (e: Exception) {
                lastError = e.toString()
                return
            }
        }
        s.lastActivity = System.currentTimeMillis()
        try {
            s.channel.write(ByteBuffer.wrap(p, ip.payloadOffset, ip.payloadLength))
            s.flow.bytesUp += ip.payloadLength
        } catch (e: IOException) {
            closeUdp(s)
        }
    }

    private fun onUdpReady(s: UdpSession) {
        while (true) {
            udpBuf.clear()
            val n = try { s.channel.read(udpBuf) } catch (e: IOException) { closeUdp(s); return }
            if (n <= 0) return
            s.lastActivity = System.currentTimeMillis()
            val f = s.flow
            s.flow.bytesDown += n
            host.write(Packets.udp(f.dst, f.src, f.dstPort, f.srcPort, udpBuf.array(), n))
        }
    }

    private fun closeUdp(s: UdpSession) {
        if (udp.remove(s.key) == null) return
        try { s.channel.close() } catch (e: Exception) { }
        try { host.closed(s.flow) } catch (e: Exception) { }
    }

    // ------------------------------------------------------------------ timers

    private fun timers(now: Long) {
        for (s in tcp.values.toList()) {
            if (tcp[s.key] !== s) continue
            val waiting = s.unacked.size > 0 || (s.finSent && !s.finAcked)
            if (s.connected && waiting) {
                val rto = minOf(RTO_MS shl minOf(s.retries, 4), 8_000L)
                if (now - s.lastProgress > rto) {
                    if (++s.retries > MAX_RETRIES) { reset(s); continue }
                    retransmit(s)
                    s.lastProgress = now
                }
            }
            val idleLimit = if (s.appFin || s.remoteEof) HALF_CLOSED_IDLE_MS else if (!s.connected) CONNECT_TIMEOUT_MS else TCP_IDLE_MS
            if (now - s.lastActivity > idleLimit) {
                if (!s.connected) tcpFailed.incrementAndGet()
                reset(s)
            }
        }
        for (s in udp.values.toList()) {
            val limit = if (s.flow.dstPort == 53) 15_000L else UDP_IDLE_MS
            if (now - s.lastActivity > limit) closeUdp(s)
        }
    }

    private fun retransmit(s: TcpSession) {
        val f = s.flow
        val total = minOf(s.unacked.size, maxOf(s.appWindow, s.appMss))
        var off = 0
        var seq = s.sndUna
        while (off < total) {
            val len = minOf(s.appMss, total - off)
            val chunk = s.unacked.copy(off, len)
            host.write(Packets.tcp(f.dst, f.src, f.dstPort, f.srcPort, seq, s.rcvNxt, Packets.ACK or Packets.PSH, WINDOW, chunk, 0, len))
            seq = (seq + len) and MASK
            off += len
        }
        if (s.finSent && !s.finAcked && s.unacked.size == 0) {
            host.write(Packets.tcp(f.dst, f.src, f.dstPort, f.srcPort, s.sndNxt, s.rcvNxt, Packets.FIN or Packets.ACK, WINDOW))
        }
    }

    companion object {
        const val MSS = 1460
        const val MSS6 = 1440
        const val WINDOW = 65535
        private const val MASK = 0xFFFFFFFFL
        private const val MAX_PENDING = 512 * 1024
        private const val MAX_TCP = 1024
        private const val MAX_UDP = 512
        private const val TIMER_MS = 200L
        private const val RTO_MS = 1000L
        private const val MAX_RETRIES = 8
        private const val CONNECT_TIMEOUT_MS = 15_000L
        private const val TCP_IDLE_MS = 15 * 60_000L
        private const val HALF_CLOSED_IDLE_MS = 60_000L
        private const val UDP_IDLE_MS = 120_000L

        /** How far [a] is ahead of [b] in 32-bit sequence space. */
        private fun diff(a: Long, b: Long): Long = (a - b) and MASK
    }
}

/** A simple growable byte queue: add at the end, drop from the front, copy from anywhere. */
internal class ByteQueue {
    private var buf = ByteArray(16 * 1024)
    private var start = 0
    var size = 0
        private set

    fun add(src: ByteArray, off: Int, len: Int) {
        if (start + size + len > buf.size) {
            if (size + len > buf.size) {
                val n = ByteArray(maxOf(buf.size * 2, size + len))
                System.arraycopy(buf, start, n, 0, size)
                buf = n
            } else {
                System.arraycopy(buf, start, buf, 0, size)
            }
            start = 0
        }
        System.arraycopy(src, off, buf, start + size, len)
        size += len
    }

    fun drop(n: Int) {
        val k = minOf(n, size)
        start += k
        size -= k
        if (size == 0) start = 0
    }

    fun copy(off: Int, len: Int): ByteArray = buf.copyOfRange(start + off, start + off + len)
}
