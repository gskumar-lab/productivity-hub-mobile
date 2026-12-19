package com.productivityhub.mobile.update

import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {
    @Test
    fun comparesSemanticVersionsCorrectly() {
        assertTrue(AppUpdater.compareVersions("0.1.1", "0.1.0") > 0)
        assertTrue(AppUpdater.compareVersions("v0.2.0", "0.1.9") > 0)
        assertTrue(AppUpdater.compareVersions("0.1.0", "v0.1.0") == 0)
        assertTrue(AppUpdater.compareVersions("0.1.0", "0.1.1") < 0)
    }
}
