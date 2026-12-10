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
