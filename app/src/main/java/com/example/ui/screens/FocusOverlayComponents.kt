package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FocusAudioState
import com.example.core.FocusSoundscape
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.FocusTimerState
import kotlinx.coroutines.delay

@Composable
fun FocusSoundscapesCard(
    audioState: FocusAudioState,
    onSelectSoundscape: (FocusSoundscape) -> Unit,
    onTogglePlayPause: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Focus soundscapes",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Focus Soundscapes",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "FREE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (audioState.isPlaying) {
                                "Playing: ${audioState.activeSoundscape.title}"
                            } else {
                                "Offline science-backed study audio"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (audioState.isPlaying) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .testTag("soundscape_play_toggle")
                ) {
                    Icon(
                        imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (audioState.isPlaying) "Pause ambient audio" else "Play ambient audio",
                        tint = if (audioState.isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FocusSoundscape.entries) { sound ->
                    val selected = audioState.activeSoundscape == sound && (audioState.isPlaying || sound == FocusSoundscape.OFF)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSoundscape(sound) },
                        label = { Text(sound.title) },
                        modifier = Modifier.testTag("soundscape_${sound.name.lowercase()}")
                    )
                }
            }

            if (audioState.activeSoundscape != FocusSoundscape.OFF) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (audioState.volume <= 0.1f) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = "Soundscape volume",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = audioState.volume,
                        onValueChange = onVolumeChange,
                        valueRange = 0.05f..1.0f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun StrictFocusOverlay(
    timerState: FocusTimerState,
    audioState: FocusAudioState,
    mindfulPauseSeconds: Int,
    onStartOrPause: () -> Unit,
    onCompleteEarly: () -> Unit,
    onEmergencyExitStrict: () -> Unit,
    onExitNormal: () -> Unit,
    onSelectSoundscape: (FocusSoundscape) -> Unit
) {
    var showStrictChallenge by remember { mutableStateOf(false) }
    var strictNudgeText by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (timerState.strictModeEnabled && timerState.running) {
            strictNudgeText = "Strict Focus Lock is active! Complete the Emergency Unlock challenge if you really must leave."
        } else {
            onExitNormal()
        }
    }

    val displaySeconds = if (timerState.preset.isStopwatch) {
        timerState.elapsedStopwatchSeconds
    } else {
        timerState.remainingSeconds
    }
    val mins = displaySeconds / 60
    val secs = displaySeconds % 60

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1614), Color(0xFF132A24), Color(0xFF0C1A1F))
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (timerState.strictModeEnabled) {
                        Color(0xFFF59E0B).copy(alpha = 0.22f)
                    } else {
                        Color(0xFF74C69D).copy(alpha = 0.16f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (timerState.strictModeEnabled) Icons.Default.Lock else Icons.Default.DoNotDisturbOn,
                            contentDescription = null,
                            tint = if (timerState.strictModeEnabled) Color(0xFFFDE68A) else Color(0xFFD8F3DC),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (timerState.strictModeEnabled) "STRICT LOCK FOCUS MODE" else "DISTRACTION-FREE MODE",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (timerState.strictModeEnabled) Color(0xFFFDE68A) else Color(0xFFD8F3DC)
                        )
                    }
                }
                if (timerState.dndActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF38BDF8).copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "DND ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFBAE6FD),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = timerState.selectedSubject,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = (if (timerState.preset.isStopwatch) "+" else "") + "%02d:%02d".format(mins, secs),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 68.sp
                ),
                color = Color(0xFFFBBF24)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strictNudgeText
                    ?: if (timerState.strictModeEnabled) {
                        "No loopholes, no pausing — stay locked in until your goal is done."
                    } else {
                        "Put your phone down and stay in flow. Every minute builds your streak."
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB5C7BE),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Quick Ambient Soundscape Switcher inside Overlay
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FocusSoundscape.entries) { sound ->
                    val active = audioState.activeSoundscape == sound && (audioState.isPlaying || sound == FocusSoundscape.OFF)
                    Surface(
                        onClick = { onSelectSoundscape(sound) },
                        shape = RoundedCornerShape(50),
                        color = if (active) Color(0xFF74C69D) else Color.White.copy(alpha = 0.10f)
                    ) {
                        Text(
                            text = sound.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color(0xFF062115) else Color(0xFFD8F3DC),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!timerState.strictModeEnabled || !timerState.running) {
                    Button(
                        onClick = onStartOrPause,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF74C69D),
                            contentColor = Color(0xFF062115)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(if (timerState.running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (timerState.running) "Pause" else "Resume")
                    }
                }
                if (!timerState.strictModeEnabled || timerState.preset.isStopwatch) {
                    OutlinedButton(
                        onClick = onCompleteEarly,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Log & Finish", color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (timerState.strictModeEnabled && timerState.running) {
                TextButton(
                    onClick = { showStrictChallenge = true },
                    modifier = Modifier.testTag("strict_emergency_unlock_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = Color(0xFFFCA5A5),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Emergency Unlock Challenge", color = Color(0xFFFCA5A5))
                }
            } else {
                OutlinedButton(
                    onClick = onExitNormal,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Exit Focus Overlay", color = Color(0xFFD8F3DC))
                }
            }
        }
    }

    if (showStrictChallenge) {
        StrictUnlockChallengeDialog(
            pauseSeconds = mindfulPauseSeconds,
            onStayFocused = { showStrictChallenge = false },
            onConfirmedUnlock = {
                showStrictChallenge = false
                onEmergencyExitStrict()
            }
        )
    }
}

@Composable
private fun StrictUnlockChallengeDialog(
    pauseSeconds: Int,
    onStayFocused: () -> Unit,
    onConfirmedUnlock: () -> Unit
) {
    var countdown by remember { mutableIntStateOf(pauseSeconds.coerceAtLeast(3)) }
    var pledgeInput by remember { mutableStateOf("") }
    val requiredPhrase = "BREAK FOCUS"

    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000L)
            countdown--
        }
    }

    AlertDialog(
        onDismissRequest = onStayFocused,
        icon = { Icon(Icons.Default.Lock, contentDescription = null) },
        title = { Text("Strict Lock Active") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (countdown > 0) {
                        "Take a mindful breath ($countdown s). Are you sure you want to break your study flow?"
                    } else {
                        "To exit Strict Focus early, type \"$requiredPhrase\" below."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (countdown == 0) {
                    OutlinedTextField(
                        value = pledgeInput,
                        onValueChange = { pledgeInput = it },
                        label = { Text("Type: $requiredPhrase") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("strict_unlock_phrase_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onStayFocused,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Stay Focused")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onConfirmedUnlock,
                enabled = countdown == 0 && pledgeInput.trim().equals(requiredPhrase, ignoreCase = true)
            ) {
                Text("Unlock Early")
            }
        }
    )
}

@Composable
fun MindfulBreathingPauseDialog(
    durationSeconds: Int,
    contextLabel: String = "Distracting App / Short-Form Feed",
    onReturnToStudy: () -> Unit,
    onDismiss: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(durationSeconds.coerceIn(3, 20)) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val infinite = rememberInfiniteTransition(label = "breath")
    val pulse by infinite.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.SelfImprovement,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Mindful Pause")
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(pulse)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (secondsLeft > 0) "${secondsLeft}s" else "Ready",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (secondsLeft > 0) {
                        "Take a slow breath before opening $contextLabel."
                    } else {
                        "Pause complete. Do you want to return to your study goal instead?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onReturnToStudy,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Return to Study")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = secondsLeft == 0
            ) {
                Text(if (secondsLeft > 0) "Wait (${secondsLeft}s)" else "Close")
            }
        }
    )
}
