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

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Encrypted lookups: sends allowed DNS questions to a DNS-over-HTTPS server instead of plain
 * DNS, so the mobile operator or Wi-Fi owner can't read or change which sites you look up.
 *
 * Servers are reached by IP address (their certificates cover it), so no plain lookup is
 * needed first. Unseen's own traffic doesn't pass through its filter, so there is no loop.
 * If the servers fail a few times in a row, Unseen uses plain DNS for a few minutes and then
 * tries again, so browsing never stalls.
 */
object DohClient {

    private val SERVERS = listOf(
        "https://1.1.1.1/dns-query",   // Cloudflare
        "https://8.8.8.8/dns-query",   // Google
        "https://9.9.9.9/dns-query",   // Quad9
    )

    // Short waits: a lookup that takes longer is better sent the plain way than kept waiting.
    private const val CONNECT_TIMEOUT_MS = 2000
    private const val READ_TIMEOUT_MS = 2500
    private const val FAILS_BEFORE_PAUSE = 5
    private const val PAUSE_MS = 60_000L

    /** Lookups answered over HTTPS. */
    val answered = AtomicInteger(0)
    /** Lookups sent the plain way because every HTTPS server failed for them. */
    val failed = AtomicInteger(0)
    /** Lookups sent the plain way while HTTPS was resting after repeated failures. */
    val whileResting = AtomicInteger(0)
    /** The last error, for the report (e.g. "8.8.8.8: SocketTimeoutException"). */
    @Volatile var lastError: String? = null
    /** How often each kind of error happened, e.g. "9.9.9.9: HTTP 505" (for the report). */
    private val errorCounts = java.util.concurrent.ConcurrentHashMap<String, AtomicInteger>()

    fun errorSummary(): Map<String, Int> = errorCounts.mapValues { it.value.get() }

    private fun noteError(server: String, what: String) {
        val text = server.substringAfter("//").substringBefore("/") + ": " + what
        lastError = text
        if (errorCounts.size < 40 || errorCounts.containsKey(text)) {
            errorCounts.getOrPut(text) { AtomicInteger() }.incrementAndGet()
        }
    }

    /** Old name kept for the report: everything that went the plain way. */
    val fellBack: AtomicInteger get() = AtomicInteger(failed.get() + whileResting.get())

    private val failsInRow = AtomicInteger(0)
    private val pausedUntil = AtomicLong(0)
    /** Start with the server that answered last time. */
    @Volatile private var preferred = 0

    /** True while encrypted lookups are resting after repeated failures. */
    fun resting(): Boolean = System.currentTimeMillis() < pausedUntil.get()

    /** The answer for [query], or null to use plain DNS instead. */
    fun resolve(query: ByteArray): ByteArray? {
        if (resting()) {
            whileResting.incrementAndGet()
            return null
        }
        val start = preferred
        for (i in 0 until 2) {
            val index = (start + i) % SERVERS.size
            val server = SERVERS[index]
            val answer = try {
                post(server, query)
            } catch (e: Exception) {
                noteError(server, e.javaClass.simpleName)
                null
            }
            if (answer != null && answer.size >= 12) {
                failsInRow.set(0)
                preferred = index
                answered.incrementAndGet()
                return answer
            }
        }
        preferred = (start + 1) % SERVERS.size
        if (failsInRow.incrementAndGet() >= FAILS_BEFORE_PAUSE) {
            pausedUntil.set(System.currentTimeMillis() + PAUSE_MS)
            failsInRow.set(0)
        }
        failed.incrementAndGet()
        return null
    }

    private fun post(server: String, query: ByteArray): ByteArray? {
        val conn = URL(server).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.doOutput = true
            conn.useCaches = false
            conn.setRequestProperty("Content-Type", "application/dns-message")
            conn.setRequestProperty("Accept", "application/dns-message")
            conn.setFixedLengthStreamingMode(query.size)
            conn.outputStream.use { it.write(query) }
            if (conn.responseCode != 200) {
                noteError(server, "HTTP " + conn.responseCode)
                return null
            }
            return conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(4096)
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    if (out.size() > 65_535) return null
                }
                out.toByteArray()
            }
        } finally {
            // Keep-alive: reading the body fully lets the connection be reused for the next lookup.
        }
    }
}
