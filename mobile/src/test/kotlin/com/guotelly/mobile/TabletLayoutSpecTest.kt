// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TabletLayoutSpecTest {

    @Test
    fun phoneAndTabletBreakpointsWork() {
        assertFalse(TabletLayoutSpec.isTablet(360))
        assertTrue(TabletLayoutSpec.isTablet(600))
        assertTrue(TabletLayoutSpec.isTablet(800))

        // Phone portrait -> bottom bar, single-pane player
        assertFalse(TabletLayoutSpec.useSideRail(390, 844, 390))
        assertFalse(TabletLayoutSpec.useDualPanePlayer(390, 844, 390))

        // Tablet portrait -> left rail, single-pane vertical player
        assertTrue(TabletLayoutSpec.useSideRail(800, 1280, 800))
        assertFalse(TabletLayoutSpec.useDualPanePlayer(800, 1280, 800))

        // Tablet landscape -> left rail + dual-pane cinema player
        assertTrue(TabletLayoutSpec.useSideRail(1280, 800, 800))
        assertTrue(TabletLayoutSpec.useDualPanePlayer(1280, 800, 800))
        assertEquals(420, TabletLayoutSpec.playerSidebarWidthDp(1280))
        assertEquals(306, TabletLayoutSpec.playerSidebarWidthDp(900))
    }

    @Test
    fun posterAndShelfColumnsScaleWithWidth() {
        assertEquals(3, TabletLayoutSpec.posterColumns(390))
        assertEquals(4, TabletLayoutSpec.posterColumns(560))
        assertEquals(5, TabletLayoutSpec.posterColumns(760))
        assertEquals(6, TabletLayoutSpec.posterColumns(960))
        assertEquals(7, TabletLayoutSpec.posterColumns(1200))

        assertEquals(1, TabletLayoutSpec.shelfColumns(400))
        assertEquals(2, TabletLayoutSpec.shelfColumns(760))
    }

    @Test
    fun normalizeTvHostHandlesCommonInputs() {
        assertNull(TabletLayoutSpec.normalizeTvHost(""))
        assertNull(TabletLayoutSpec.normalizeTvHost("   "))
        assertNull(TabletLayoutSpec.normalizeTvHost("bad host"))
        assertEquals("http://192.168.1.88:8991", TabletLayoutSpec.normalizeTvHost("192.168.1.88"))
        assertEquals("http://192.168.1.88:8991", TabletLayoutSpec.normalizeTvHost("  192.168.1.88:8991/  "))
        assertEquals("http://10.0.0.5:9000", TabletLayoutSpec.normalizeTvHost("http://10.0.0.5:9000/"))
    }

    @Test
    fun formatTimestampFormatsMinutesAndSeconds() {
        assertEquals("00:00", TabletLayoutSpec.formatTimestamp(-500))
        assertEquals("00:42", TabletLayoutSpec.formatTimestamp(42_000))
        assertEquals("02:05", TabletLayoutSpec.formatTimestamp(125_000))
    }
}
