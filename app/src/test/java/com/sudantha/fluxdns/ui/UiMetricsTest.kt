package com.sudantha.fluxdns.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class UiMetricsTest {
    @Test fun navigationUsesTabOrder() {
        assertEquals(1, navigationDirection(0, 4))
        assertEquals(-1, navigationDirection(4, 1))
        assertEquals(0, navigationDirection(2, 2))
    }

    @Test fun metricsDifferentiateUnavailableFromZero() {
        assertEquals("—", dashboardMetric(0L, false) { it.toString() })
        assertEquals("0", dashboardMetric(0L, true) { it.toString() })
        assertEquals("42", dashboardMetric(42L, true) { it.toString() })
    }

    @Test fun ratioIsBoundedAndHandlesEmptyTraffic() {
        assertEquals(0f, dashboardRatio(0L, 0L), 0f)
        assertEquals(0f, dashboardRatio(20L, 0L), 0f)
        assertEquals(0.25f, dashboardRatio(25L, 100L), 0.0001f)
        assertEquals(1f, dashboardRatio(200L, 100L), 0f)
        assertEquals(0f, dashboardRatio(-1L, 100L), 0f)
    }
}
