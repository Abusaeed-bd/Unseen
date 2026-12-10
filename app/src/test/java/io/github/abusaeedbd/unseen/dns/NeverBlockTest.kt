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
import org.junit.Assert.*
import org.junit.Test
class NeverBlockTest {
    @Test fun updatesAllowed() {
        assertTrue(Blocklist.isNeverBlocked("sau-server-in.allawnos.com"))
        assertTrue(Blocklist.isNeverBlocked("component-ota-in.allawnos.com"))
        assertFalse(Blocklist.isNeverBlocked("moa-upload-in.allawnos.com"))
        assertTrue(Blocklist.isNeverBlocked("shepherd.ff.avast.com"))
    }
}
