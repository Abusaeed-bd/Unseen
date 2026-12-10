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

import java.time.LocalDate

/**
 * Today's connections in full traffic mode, by app and server. Kept in memory only:
 * it starts empty each day and when Unseen restarts.
 */
object Connections {

    class Entry(val target: String) {
        var count = 0
        var up = 0L
        var down = 0L
        /** Opened without a DNS lookup Unseen saw (a fixed address, or the app's own private DNS). */
        var noLookup = false
        var cut = 0
    }

    class AppConnections(val app: String, val entries: List<Entry>) {
        val total: Int get() = entries.sumOf { it.count }
        val noLookup: Int get() = entries.filter { it.noLookup }.sumOf { it.count }
    }

    private var day = LocalDate.now().toString()
    private val apps = HashMap<String, HashMap<String, Entry>>()

    /** Address -> the name it was looked up as, most recent first out. */
    private val names = object : LinkedHashMap<String, String>(1024, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 8192
    }

    @Synchronized
    fun rememberLookup(name: String, addresses: List<String>) {
        for (a in addresses) names[a] = name.lowercase()
    }

    @Synchronized
    fun nameFor(ip: String): String? = names[ip]

    private fun rollDay() {
        val today = LocalDate.now().toString()
        if (today != day) { day = today; apps.clear() }
    }

    private fun entry(flow: TrafficEngine.Flow): Entry {
        rollDay()
        val byTarget = apps.getOrPut(flow.app) { HashMap() }
        val target = flow.name ?: flow.dstIp
        byTarget[target]?.let { return it }
        if (byTarget.size >= 300) {
            // Keep memory in check: fold the rest into one line.
            return byTarget.getOrPut("other") { Entry("other") }
        }
        return Entry(target).also { byTarget[target] = it }
    }

    @Synchronized
    fun opened(flow: TrafficEngine.Flow, lookedUp: Boolean) {
        if (flow.name == null) return   // counted when closed, once the name may be known
        val e = entry(flow)
        e.count++
        if (!lookedUp) e.noLookup = true
    }

    @Synchronized
    fun closed(flow: TrafficEngine.Flow, lookedUp: Boolean, countedAtOpen: Boolean, wasCut: Boolean) {
        val e = entry(flow)
        if (!countedAtOpen) {
            e.count++
            if (!lookedUp) e.noLookup = true
        }
        e.up += flow.bytesUp
        e.down += flow.bytesDown
        if (wasCut) e.cut++
    }

    @Synchronized
    fun today(): List<AppConnections> {
        rollDay()
        return apps.map { (app, m) -> AppConnections(app, m.values.sortedByDescending { it.count }) }
            .sortedByDescending { it.total }
    }

    @Synchronized
    fun clear() = apps.clear()
}
