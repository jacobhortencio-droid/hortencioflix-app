package com.hortencioflix.tv.data

import org.junit.Assert.*
import org.junit.Test

class VodPolicyTest {
    @Test fun exclusiveModesNeverMixProviders() {
        val providers = listOf("xtream", "m3u", "addons")
        for (type in listOf("movie", "series")) for (mode in providers) for (provider in providers) {
            assertEquals("$type/$mode/$provider", mode == provider, VodPolicy.allows(type, mode, provider, false))
        }
    }

    @Test fun hybridAndLegacyInvalidSettingsKeepSupportedProviders() {
        for (provider in listOf("xtream", "m3u", "addons")) {
            assertTrue(VodPolicy.allows("movie", "hybrid", provider, false))
            assertTrue(VodPolicy.allows("series", "invalid", provider, false))
        }
        assertFalse(VodPolicy.allows("movie", "hybrid", "unknown", false))
    }

    @Test fun childrenNeverReceiveDirectProviders() {
        for (mode in listOf("hybrid", "xtream", "m3u", "addons")) {
            assertFalse(VodPolicy.allows("movie", mode, "xtream", true))
            assertFalse(VodPolicy.allows("series", mode, "m3u", true))
            assertTrue(VodPolicy.allows("movie", mode, "addons", true))
        }
    }
}
