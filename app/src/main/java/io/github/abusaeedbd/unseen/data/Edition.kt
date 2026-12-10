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

import io.github.abusaeedbd.unseen.BuildConfig

/** Which edition this is: "full" (GitHub / F-Droid) or "play" (Google Play, no ad blocking). */
object Edition {
    val adBlocking: Boolean = BuildConfig.AD_BLOCKING
    val name: String get() = if (adBlocking) "full" else "play"
}
