package com.productivityhub.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.core.FeaturePreferences
import com.productivityhub.mobile.ui.AppShell
import com.productivityhub.mobile.ui.theme.ProductivityHubTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs = remember { FeaturePreferences(applicationContext) }
            val scope = rememberCoroutineScope()
            val enabledModules by prefs.enabledModules.collectAsStateWithLifecycle(
                initialValue = FeatureModule.entries.toSet()
            )

            ProductivityHubTheme {
                AppShell(
                    enabledModules = enabledModules,
                    onToggleModule = { module, enabled ->
                        scope.launch { prefs.setEnabled(module, enabled) }
                    },
                    onResetDefaults = {
                        scope.launch { prefs.resetDefaults() }
                    },
                )
            }
        }
    }
}
