package com.productivityhub.mobile.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureModuleTest {
    @Test
    fun allModuleIdsAreUnique() {
        val ids = FeatureModule.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun allModulesEnabledByDefault() {
        assertTrue(FeatureModule.entries.all { it.defaultEnabled })
    }
}
