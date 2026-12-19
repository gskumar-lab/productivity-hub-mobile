package com.productivityhub.mobile.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.data.TimerPreset
import com.productivityhub.mobile.data.TimersRepository
import com.productivityhub.mobile.timers.ActiveTimerState

@Composable
fun TimersScreen(
    activeTimer: ActiveTimerState,
    presets: List<TimerPreset>,
    onStartCountdown: (label: String, seconds: Int) -> Unit,
    onStartPomodoro: (label: String) -> Unit,
    onTogglePauseResume: () -> Unit,
    onExtend: (Int) -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var durationInput by remember { mutableStateOf("") }
    var labelInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (activeTimer.totalSeconds > 0) {
            item {
                val progress = if (activeTimer.totalSeconds > 0) {
                    (activeTimer.totalSeconds - activeTimer.remainingSeconds).toFloat() / activeTimer.totalSeconds
                } else 0f
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(activeTimer.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            TimersRepository.formatTime(activeTimer.remainingSeconds),
                            style = MaterialTheme.typography.displaySmall,
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onTogglePauseResume) {
                                Text(if (activeTimer.running) "Pause" else "Resume")
                            }
                            OutlinedButton(onClick = { onExtend(60) }) { Text("+1m") }
                            OutlinedButton(onClick = { onExtend(300) }) { Text("+5m") }
                            OutlinedButton(onClick = onStop) { Text("Stop") }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Start Timer", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = durationInput,
                            onValueChange = { durationInput = it },
                            placeholder = { Text("10m, 1h30m, 45s") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        val parsed = TimersRepository.parseDuration(durationInput)
                        Button(
                            enabled = parsed > 0,
                            onClick = {
                                onStartCountdown(
                                    labelInput.ifBlank { "Timer (${durationInput.trim()})" },
                                    parsed,
                                )
                                durationInput = ""
                                labelInput = ""
                            },
                        ) {
                            Text("Start")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("1m" to 60, "5m" to 300, "10m" to 600, "25m" to 1500, "1h" to 3600).forEach { (txt, secs) ->
                            AssistChip(
                                onClick = { onStartCountdown(labelInput.ifBlank { "Timer ($txt)" }, secs) },
                                label = { Text(txt) },
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onStartPomodoro(labelInput.ifBlank { "Pomodoro" }) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Start Pomodoro (25m / 5m)")
                    }
                }
            }
        }

        if (presets.isNotEmpty()) {
            item {
                Text("Saved Presets", style = MaterialTheme.typography.titleMedium)
            }
            items(presets, key = { "${it.name}_${it.seconds}" }) { preset ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(preset.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                preset.formatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = { onStartCountdown(preset.name, preset.seconds) }) {
                            Text("Start")
                        }
                    }
                }
            }
        }
    }
}
