package com.sudantha.fluxdns.ui

/** Pure presentation helpers shared by the dashboard and its tests. */
internal fun navigationDirection(from: Int, to: Int): Int = when {
    to > from -> 1
    to < from -> -1
    else -> 0
}

internal fun dashboardMetric(value: Long, available: Boolean, format: (Long) -> String): String =
    if (available) format(value) else "—"

internal fun dashboardRatio(blocked: Long, total: Long): Float =
    if (total > 0L) (blocked.coerceIn(0L, total).toDouble() / total.toDouble()).toFloat() else 0f
