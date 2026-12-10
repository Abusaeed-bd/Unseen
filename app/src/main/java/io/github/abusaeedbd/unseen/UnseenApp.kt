/*
 * Unseen — tracker, ad and scam blocker for Android
 * Copyright (C) 2026 Abu Saeed (github.com/Abusaeed-bd)
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of
 * the GNU General Public License as published by the Free Software Foundation, either version 3
 * of the License, or (at your option) any later version. It is distributed WITHOUT ANY
 * WARRANTY; see the LICENSE file for details.
 */
package io.github.abusaeedbd.unseen

import android.app.Application
import io.github.abusaeedbd.unseen.data.CrashLog
import io.github.abusaeedbd.unseen.data.EventLog
import io.github.abusaeedbd.unseen.data.ListUpdater
import io.github.abusaeedbd.unseen.data.Stats
import io.github.abusaeedbd.unseen.data.WeeklyReport
import io.github.abusaeedbd.unseen.dns.Blocklist

class UnseenApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        Stats.init(this)
        EventLog.load(this)
        ListUpdater.init(this)
        Blocklist.applySettings(this)
        // The ad list has ~80,000 entries: read it off the main thread so the app opens instantly.
        Thread({
            Blocklist.load(this)
            ListUpdater.schedule(this)
            WeeklyReport.schedule(this)
        }, "unseen-load").start()
    }
}
