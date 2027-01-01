// SPDX-License-Identifier: GPL-3.0-only
package com.guotelly.mobile

/**
 * Pure-JVM responsive layout and utility rules for GuoTelly's unified
 * Phone / Foldable / Android Tablet build.
 */
object TabletLayoutSpec {
    const val REPO_DISPLAY = "github.com/qaqmin/guotelly"
    const val REPO_URL = "https://github.com/qaqmin/guotelly"
    const val CODEBERG_URL = "https://codeberg.org/min09577/guotelly"

    /** Android standard sw600dp threshold for tablets and unfolded foldables. */
    fun isTablet(smallestWidthDp: Int): Boolean = smallestWidthDp >= 600

    /** Use a left Navigation Rail instead of a bottom bar on tablets or wide landscape screens. */
    fun useSideRail(widthDp: Int, heightDp: Int, smallestWidthDp: Int): Boolean =
        smallestWidthDp >= 600 || (widthDp >= 720 && widthDp > heightDp)

    /** Left Navigation Rail width on tablet / wide screens. */
    fun sideRailWidthDp(widthDp: Int): Int = if (widthDp >= 1000) 172 else 148

    /** Dynamic poster grid columns based on available content width in dp. */
    fun posterColumns(contentWidthDp: Int): Int = when {
        contentWidthDp >= 1120 -> 7
        contentWidthDp >= 900 -> 6
        contentWidthDp >= 700 -> 5
        contentWidthDp >= 520 -> 4
        else -> 3
    }

    /** Shelf list columns: 1 on phones, 2 on tablets / wide screens. */
    fun shelfColumns(contentWidthDp: Int): Int = if (contentWidthDp >= 640) 2 else 1

    /** Dual-pane cinema player (left 9:16 ambient video + right collapsible sidebar). */
    fun useDualPanePlayer(widthDp: Int, heightDp: Int, smallestWidthDp: Int): Boolean =
        widthDp >= 700 && widthDp > heightDp && (smallestWidthDp >= 540 || widthDp >= 840)

    /** Right sidebar width in dp for the tablet dual-pane player. */
    fun playerSidebarWidthDp(totalWidthDp: Int): Int =
        (totalWidthDp * 0.34f).toInt().coerceIn(300, 420)

    /** Normalize user-entered GuoTelly TV LAN console address (defaults to :8991). */
    fun normalizeTvHost(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        val scheme = withScheme.substringBefore("://").lowercase()
        val hostPort = withScheme.substringAfter("://").substringBefore("/")
        if (hostPort.isBlank() || hostPort.any { it.isWhitespace() }) return null
        val finalHostPort = if (hostPort.contains(":")) hostPort else "$hostPort:8991"
        return "$scheme://$finalHostPort"
    }

    /** Format millisecond timestamp for episode comment jump badges. */
    fun formatTimestamp(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(totalSec / 60L, totalSec % 60L)
    }
}
