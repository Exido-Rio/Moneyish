package com.aditya.moneyish.core.design

import com.aditya.moneyish.core.design.components.BrandLogoSpec
import com.aditya.moneyish.core.design.splash.SplashTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandLogoGeometryTest {

    @Test
    fun tildePoints_fitComfortablyInsideInnerCoinSafeRing() {
        val pts = BrandLogoSpec.normalizedTildePoints()
        assertEquals(14, pts.size)

        // Check every normalized X and Y stays strictly within the inner ring diameter bounds
        val center = 0.5f
        val innerRadius = 0.5f * BrandLogoSpec.INNER_RING_RATIO
        for (i in pts.indices step 2) {
            val x = pts[i]
            val y = pts[i + 1]
            assertTrue("X point $x out of safe margin", x in 0.18f..0.82f)
            assertTrue("Y point $y out of safe margin", y in 0.28f..0.72f)
            val dx = x - center
            val dy = y - center
            assertTrue("Control point outside inner ring radius", kotlin.math.hypot(dx, dy) < innerRadius)
        }

        // Midpoint inflection passes directly through coin center (0.5, 0.5)
        assertEquals(0.5f, pts[6], 0.0001f)
        assertEquals(0.5f, pts[7], 0.0001f)
    }

    @Test
    fun splashTiming_staysSnappyUnderOneSecond() {
        assertTrue(SplashTiming.TOTAL_ANIM_TARGET_MS <= 750L)
        assertTrue(SplashTiming.TOTAL_ANIM_TARGET_MS + SplashTiming.CROSSFADE_DURATION_MS <= 950L)
        assertEquals(144f, SplashTiming.COIN_SIZE_DP, 0.0001f)
    }
}

