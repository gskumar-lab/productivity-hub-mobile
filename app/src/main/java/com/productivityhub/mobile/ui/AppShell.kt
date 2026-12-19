package com.productivityhub.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.core.FeatureModule

sealed class AppDestination(val label: String, val icon: ImageVector) {
    data object Overview : AppDestination("Overview", Icons.Default.Home)
    data object Tasks : AppDestination("Tasks", Icons.Default.CheckCircle)
    data object Routine : AppDestination("Routine", Icons.Default.Repeat)
    data object Notes : AppDestination("Notes", Icons.Default.Description)
    data object Timers : AppDestination("Timers", Icons.Default.Timer)
    data object Reminders : AppDestination("Reminders", Icons.Default.Notifications)
    data object Settings : AppDestination("Settings", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    enabledModules: Set<FeatureModule>,
    onToggleModule: (FeatureModule, Boolean) -> Unit,
    onResetDefaults: () -> Unit,
) {
    val activeDestinations = remember(enabledModules) {
        buildList {
            add(AppDestination.Overview)
            if (FeatureModule.TASKS in enabledModules) add(AppDestination.Tasks)
            if (FeatureModule.ROUTINE in enabledModules) add(AppDestination.Routine)
            if (FeatureModule.NOTES in enabledModules) add(AppDestination.Notes)
            if (FeatureModule.TIMERS in enabledModules) add(AppDestination.Timers)
            if (FeatureModule.REMINDERS in enabledModules) add(AppDestination.Reminders)
            add(AppDestination.Settings)
        }
    }

    var current by remember { mutableStateOf<AppDestination>(AppDestination.Overview) }
    var overflowExpanded by remember { mutableStateOf(false) }

    // If the currently open destination gets disabled, fall back to Overview.
    LaunchedEffect(activeDestinations) {
        if (current !in activeDestinations) {
            current = AppDestination.Overview
        }
    }

    // Keep bottom bar to at most 5 items (4 primary + More when needed).
    val barDestinations = if (activeDestinations.size <= 5) {
        activeDestinations
    } else {
        activeDestinations.take(4)
    }
    val overflowDestinations = if (activeDestinations.size <= 5) {
        emptyList()
    } else {
        activeDestinations.drop(4)
    }

    val canQuickCapture = FeatureModule.NOTES in enabledModules ||
        FeatureModule.TASKS in enabledModules ||
        FeatureModule.REMINDERS in enabledModules

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current.label) },
                actions = {
                    if (current != AppDestination.Settings) {
                        IconButton(onClick = { current = AppDestination.Settings }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (canQuickCapture && current != AppDestination.Settings) {
                FloatingActionButton(onClick = { /* Phase 3: Quick Capture sheet */ }) {
                    Icon(Icons.Default.Add, contentDescription = "Quick Capture")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                barDestinations.forEach { dest ->
                    NavigationBarItem(
                        selected = current == dest,
                        onClick = { current = dest },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                    )
                }
                if (overflowDestinations.isNotEmpty()) {
                    Box {
                        NavigationBarItem(
                            selected = current in overflowDestinations,
                            onClick = { overflowExpanded = true },
                            icon = { Icon(Icons.Default.MoreHoriz, contentDescription = "More") },
                            label = { Text("More") },
                        )
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                        ) {
                            overflowDestinations.forEach { dest ->
                                DropdownMenuItem(
                                    text = { Text(dest.label) },
                                    leadingIcon = { Icon(dest.icon, contentDescription = null) },
                                    onClick = {
                                        current = dest
                                        overflowExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (current) {
            AppDestination.Settings -> SettingsModulesScreen(
                enabledModules = enabledModules,
                onToggleModule = onToggleModule,
                onResetDefaults = onResetDefaults,
                modifier = contentModifier,
            )
            else -> ModulePlaceholderScreen(
                title = current.label,
                enabledModules = enabledModules,
                modifier = contentModifier,
            )
        }
    }
}

@Composable
private fun ModulePlaceholderScreen(
    title: String,
    enabledModules: Set<FeatureModule>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Enabled modules: ${enabledModules.size}/${FeatureModule.entries.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
