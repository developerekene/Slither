package com.devekene.neonsnake.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.neonsnake.domain.model.ControlScheme
import com.devekene.neonsnake.domain.model.GridSizeOption
import com.devekene.neonsnake.domain.model.PlayerSettings
import com.devekene.neonsnake.ui.components.ArcadeStatusPill

@Composable
fun SettingsScreen(
    settings: PlayerSettings,
    isKeystoreSecured: Boolean,
    isOfflineOnlyEnforced: Boolean,
    onUpdateAlias: (String) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetControlScheme: (ControlScheme) -> Unit,
    onSetGridSize: (GridSizeOption) -> Unit,
    onSetPracticeNoSelfCrash: (Boolean) -> Unit,
    onSetCrtScanlines: (Boolean) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetLargeControls: (Boolean) -> Unit,
    onSetColorblindPatterns: (Boolean) -> Unit,
    onClearVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var aliasDraft by remember { mutableStateOf(settings.playerAlias) }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.playerAlias) {
        aliasDraft = settings.playerAlias
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Reset Personal Scores?") },
            text = {
                Text(
                    "This permanently deletes your saved personal high scores and resets your player tag on this device."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearVault()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_vault_button")
                ) {
                    Text("DELETE")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    modifier = Modifier.testTag("cancel_clear_vault_button")
                ) {
                    Text("CANCEL")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Player Alias Card
            item {
                SectionCard(
                    title = "Player Profile",
                    icon = Icons.Filled.Security
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = aliasDraft,
                            onValueChange = { aliasDraft = it.take(12) },
                            label = { Text("Arcade Alias") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("player_alias_input")
                        )
                        Button(
                            onClick = { onUpdateAlias(aliasDraft) },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("save_alias_button")
                        ) {
                            Text("SAVE", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Text(
                        text = "Your player tag and personal scores are stored privately on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Controls & Haptics
            item {
                SectionCard(
                    title = "Controls & Tactile Feedback",
                    icon = Icons.Filled.Tune
                ) {
                    Text(
                        text = "Steering Mode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ControlScheme.entries.forEach { scheme ->
                            FilterChip(
                                selected = scheme == settings.controlScheme,
                                onClick = { onSetControlScheme(scheme) },
                                label = {
                                    Text(
                                        text = scheme.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("control_scheme_${scheme.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Arena Grid Size",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GridSizeOption.entries.forEach { option ->
                            FilterChip(
                                selected = option == settings.gridSizeOption,
                                onClick = { onSetGridSize(option) },
                                label = {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("grid_size_${option.name.lowercase()}")
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Haptic Feedback",
                        subtitle = "Tactile vibration pulses on turns, pellets, and crashes",
                        checked = settings.hapticsEnabled,
                        testTag = "switch_haptics",
                        onCheckedChange = onSetHaptics
                    )
                    SettingsSwitchRow(
                        title = "8-Bit Retro Synth Audio",
                        subtitle = "Lightweight synthesized arcade chiptune cues",
                        checked = settings.soundEnabled,
                        testTag = "switch_sound",
                        onCheckedChange = onSetSound
                    )
                    SettingsSwitchRow(
                        title = "Practice No-Self-Crash",
                        subtitle = "Pass safely through your own tail in Practice Mode",
                        checked = settings.practiceNoSelfCrash,
                        testTag = "switch_practice_no_crash",
                        onCheckedChange = onSetPracticeNoSelfCrash
                    )
                }
            }

            // Accessibility & Display
            item {
                SectionCard(
                    title = "Accessibility & Display",
                    icon = Icons.Filled.AccessibilityNew
                ) {
                    SettingsSwitchRow(
                        title = "High-Contrast Mode",
                        subtitle = "Maximum contrast black/yellow/cyan palette",
                        checked = settings.highContrastEnabled,
                        testTag = "switch_high_contrast",
                        onCheckedChange = onSetHighContrast
                    )
                    SettingsSwitchRow(
                        title = "Large Arcade D-Pad",
                        subtitle = "64dp directional buttons for comfortable reach",
                        checked = settings.largeControlsEnabled,
                        testTag = "switch_large_controls",
                        onCheckedChange = onSetLargeControls
                    )
                    SettingsSwitchRow(
                        title = "Colorblind Pellet Shapes",
                        subtitle = "Distinct geometric cross & star shapes for pellets",
                        checked = settings.colorblindPatternsEnabled,
                        testTag = "switch_colorblind",
                        onCheckedChange = onSetColorblindPatterns
                    )
                    SettingsSwitchRow(
                        title = "Reduced Motion",
                        subtitle = "Disables pulsing glow, CRT scanlines, and sub-cell interpolation",
                        checked = settings.reducedMotionEnabled,
                        testTag = "switch_reduced_motion",
                        onCheckedChange = onSetReducedMotion
                    )
                    SettingsSwitchRow(
                        title = "CRT Scanlines Overlay",
                        subtitle = "Subtle retro monitor lines across the game board",
                        checked = settings.crtScanlinesEnabled,
                        testTag = "switch_crt_scanlines",
                        onCheckedChange = onSetCrtScanlines
                    )
                }
            }

            // Clear Personal Vault
            item {
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("clear_vault_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("CLEAR PERSONAL SCORES", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
