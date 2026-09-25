package io.github.cristianyt700blip.diamondplanner

import org.junit.Assert.assertEquals
import org.junit.Test

class BuildConfigTest {
    @Test
    fun applicationIdUsesApprovedPackage() {
        assertEquals("io.github.cristianyt700blip.diamondplanner", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun versionMetadataMatchesPhaseOne() {
        assertEquals(1, BuildConfig.VERSION_CODE)
        assertEquals("0.1.0", BuildConfig.VERSION_NAME)
    }
}
