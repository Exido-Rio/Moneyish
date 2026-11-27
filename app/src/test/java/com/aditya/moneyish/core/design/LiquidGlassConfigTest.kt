package com.aditya.moneyish.core.design

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidGlassConfigTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun clamped_enforcesValidParameterRanges() {
        val outOfBounds = LiquidGlassConfig(
            enabled = true,
            vibrancy = 5.0f,
            blurRadiusDp = -10f,
            refractionHeightDp = 99f,
            refractionAmountDp = -3f,
            tintOpacity = 0.0f,
            specularIntensity = 4.2f,
        ).clamped()

        assertEquals(1.8f, outOfBounds.vibrancy, 0.0001f)
        assertEquals(0f, outOfBounds.blurRadiusDp, 0.0001f)
        assertEquals(28f, outOfBounds.refractionHeightDp, 0.0001f)
        assertEquals(0f, outOfBounds.refractionAmountDp, 0.0001f)
        assertEquals(0.05f, outOfBounds.tintOpacity, 0.0001f)
        assertEquals(1.0f, outOfBounds.specularIntensity, 0.0001f)
    }

    @Test
    fun forPreset_producesDistinctCalibratedProfiles() {
        val subtle = LiquidGlassConfig.forPreset(GlassPreset.SUBTLE)
        val balanced = LiquidGlassConfig.forPreset(GlassPreset.BALANCED)
        val crystal = LiquidGlassConfig.forPreset(
            preset = GlassPreset.CRYSTAL,
            ambientMode = GlassAmbientMode.LIVE_FLOW,
            backdropStyle = GlassBackdropStyle.PURE,
        )

        assertFalse(subtle.chromaticAberration)
        assertTrue(subtle.tintOpacity > balanced.tintOpacity)
        assertTrue(balanced.tintOpacity > crystal.tintOpacity)
        assertTrue(crystal.refractionAmountDp > balanced.refractionAmountDp)
        assertEquals(GlassAmbientMode.LIVE_FLOW, crystal.ambientMode)
        assertEquals(GlassBackdropStyle.PURE, crystal.backdropStyle)
        assertEquals(GlassAmbientMode.MINIMAL_BATTERY, balanced.ambientMode)
        assertEquals(GlassBackdropStyle.SILK_GLOW, balanced.backdropStyle)
    }

    @Test
    fun jsonRoundTrip_preservesAllSettingsAndDefaultsOnPartialPayload() {
        val original = LiquidGlassConfig(
            enabled = true,
            vibrancy = 1.4f,
            blurRadiusDp = 22f,
            refractionHeightDp = 16f,
            refractionAmountDp = 30f,
            chromaticAberration = false,
            depthEffect = true,
            tintOpacity = 0.19f,
            specularIntensity = 0.9f,
            ambientMode = GlassAmbientMode.LIVE_FLOW,
            backdropStyle = GlassBackdropStyle.AURORA,
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<LiquidGlassConfig>(encoded)
        assertEquals(original, decoded)

        val partialDecoded = json.decodeFromString<LiquidGlassConfig>("""{"enabled":true,"blurRadiusDp":12.0}""")
        assertTrue(partialDecoded.enabled)
        assertEquals(12.0f, partialDecoded.blurRadiusDp, 0.0001f)
        assertEquals(1.25f, partialDecoded.vibrancy, 0.0001f)
        assertEquals(GlassAmbientMode.MINIMAL_BATTERY, partialDecoded.ambientMode)
        assertEquals(GlassBackdropStyle.SILK_GLOW, partialDecoded.backdropStyle)
    }
}

