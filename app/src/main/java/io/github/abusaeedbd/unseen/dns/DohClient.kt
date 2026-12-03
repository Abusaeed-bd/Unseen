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
    )

    private const val CONNECT_TIMEOUT_MS = 3000
    private const val READ_TIMEOUT_MS = 4000
    private const val FAILS_BEFORE_PAUSE = 3
    private const val PAUSE_MS = 5 * 60_000L

    val answered = AtomicInteger(0)
    val fellBack = AtomicInteger(0)
    private val failsInRow = AtomicInteger(0)
    private val pausedUntil = AtomicLong(0)

    /** True while encrypted lookups are resting after repeated failures. */
    fun resting(): Boolean = System.currentTimeMillis() < pausedUntil.get()

    /** The answer for [query], or null to use plain DNS instead. */
    fun resolve(query: ByteArray): ByteArray? {
        if (resting()) {
            fellBack.incrementAndGet()
            return null
        }
        for (server in SERVERS) {
            val answer = try {
                post(server, query)
            } catch (e: Exception) {
                null
            }
            if (answer != null && answer.size >= 12) {
                failsInRow.set(0)
                answered.incrementAndGet()
                return answer
            }
        }
        if (failsInRow.incrementAndGet() >= FAILS_BEFORE_PAUSE) {
            pausedUntil.set(System.currentTimeMillis() + PAUSE_MS)
            failsInRow.set(0)
        }
        fellBack.incrementAndGet()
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
            if (conn.responseCode != 200) return null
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
