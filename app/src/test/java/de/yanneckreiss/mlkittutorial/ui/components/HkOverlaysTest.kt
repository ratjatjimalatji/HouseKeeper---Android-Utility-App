package de.yanneckreiss.mlkittutorial.ui.components

import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Destructive dialog behaviour and the scrim must match design-system.html › Sheets & dialogs. */
class HkOverlaysTest {

    @Test
    fun idleDialogCanBeCancelledAndDismissed() {
        val s = hkConfirmDialogState(loading = false)
        assertTrue(s.cancelEnabled)
        assertTrue(s.dismissOnBackOrOutside)
    }

    @Test
    fun busyDialogCantBeCancelledOrDismissed() {
        val s = hkConfirmDialogState(loading = true)
        assertFalse(s.cancelEnabled)
        assertFalse(s.dismissOnBackOrOutside)
    }

    @Test
    fun dialogDimMatchesScrimToken() {
        assertEquals(AmberDaylight.scrim.alpha, HkDialogDimAmount, 0.01f)
    }
}
