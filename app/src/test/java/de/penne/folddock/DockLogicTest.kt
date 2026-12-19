package de.penne.folddock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockLogicTest {
    private val home = "ginlemon.flowerfree"
    private fun v(current: Boolean, pkg: String?, onlyHome: Boolean = true, onlyUnfolded: Boolean = true, unfolded: Boolean = true) =
        DockLogic.visibleAfter(current, pkg, home, setOf("com.whatsapp", "com.android.settings"), onlyHome, onlyUnfolded, unfolded)

    @Test fun showsOnHomeHidesInApps() {
        assertTrue(v(false, home))
        assertFalse(v(true, "com.whatsapp"))
    }

    @Test fun nonAppWindowsKeepState() {
        assertTrue(v(true, "com.android.systemui"))
        assertFalse(v(false, "com.android.systemui"))
        assertTrue(v(true, "com.samsung.android.honeyboard"))
        assertTrue(v(true, "com.sec.android.app.launcher"))
        assertTrue(v(true, "android"))
        assertTrue(v(true, BuildInfo.PACKAGE))
        assertTrue(v(true, null))
        assertFalse(v(true, "com.android.settings"))
    }

    @Test fun options() {
        assertFalse(v(true, home, unfolded = false))
        assertTrue(v(false, home, onlyUnfolded = false, unfolded = false))
        assertTrue(v(false, "com.whatsapp", onlyHome = false))
    }

    @Test fun unfoldedMeansBothSidesWide() {
        assertTrue(DockLogic.isUnfolded(900, 800))
        assertFalse(DockLogic.isUnfolded(400, 900))
    }

    @Test fun moveAndToggle() {
        assertEquals(listOf("b", "a", "c"), DockLogic.move(listOf("a", "b", "c"), 1, 0))
        assertEquals(listOf("a", "b"), DockLogic.toggle(listOf("a", "b"), "c", 2))
        assertEquals(listOf("b"), DockLogic.toggle(listOf("a", "b"), "a", 2))
    }
}
