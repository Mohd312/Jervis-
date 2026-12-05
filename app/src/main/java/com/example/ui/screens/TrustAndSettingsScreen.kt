package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.JarvisPreferences
import com.example.data.model.ActivityLog
import com.example.data.model.JarvisCatalog
import com.example.data.model.MemoryEntry
import com.example.data.model.UiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalJarvisColors

@Composable
fun TrustAndSettingsScreen(
    userEmail: String?,
    preferences: JarvisPreferences,
    memoriesState: UiState<List<MemoryEntry>>,
    activityLogsState: UiState<List<ActivityLog>>,
    exportedJson: String?,
    onSetDarkTheme: (Boolean) -> Unit,
    onSelectModel: (String) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetContinuousVoice: (Boolean) -> Unit,
    onSetVoiceLocale: (String) -> Unit,
    onSetConfirmSensitive: (Boolean) -> Unit,
    onSaveCustomProvider: (String, String, String) -> Unit,
    onAddMemory: (String, String) -> Unit,
    onToggleMemoryPin: (MemoryEntry) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onExportData: () -> Unit,
    onDismissExport: () -> Unit,
    onWipeAllData: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val jarvisColors = LocalJarvisColors.current

    var memoryInput by remember { mutableStateOf("") }
    var memoryCategory by remember { mutableStateOf("Preference") }
    var showCustomProviderDialog by remember { mutableStateOf(false) }

    val memories = (memoriesState as? UiState.Success)?.data.orEmpty()
    val logs = (activityLogsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Security, Trust & Configuration", style = MaterialTheme.typography.headlineMedium)
            if (!userEmail.isNullOrBlank()) {
                Text("Signed in as $userEmail", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Theme & Security Controls
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("INTERFACE & TRUST CONTROLS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

                    ToggleRow("Dark Obsidian Theme", "Switch between futuristic dark and clean light modes", preferences.darkTheme, onSetDarkTheme)
                    ToggleRow("Voice Auto-Speak", "Speak JARVIS replies aloud automatically", preferences.autoSpeakReplies, onSetAutoSpeak)
                    ToggleRow("Continuous Voice Loop", "Automatically re-listen after speaking ends", preferences.continuousConversation, onSetContinuousVoice)
                    ToggleRow("Confirm Sensitive Actions", "Require explicit approval before Dialer, SMS, Gmail, or data wipe", preferences.confirmSensitiveActions, onSetConfirmSensitive)

                    Text("Voice Language & Accent", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("en-US" to "English (US)", "en-GB" to "English (UK)", "ja-JP" to "Japanese", "es-ES" to "Spanish", "fr-FR" to "French", "hi-IN" to "Hindi", "de-DE" to "German").forEach { (tag, label) ->
                            FilterChip(
                                selected = preferences.voiceLocaleTag == tag,
                                onClick = { onSetVoiceLocale(tag) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Multi-Model AI Architecture Selector
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AI BRAIN & MODEL PROVIDER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    JarvisCatalog.models.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.selectedModelId == option.id,
                                onClick = { onSelectModel(option.id) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(option.displayName, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(option.badge, style = MaterialTheme.typography.labelSmall, color = jarvisColors.goldAccent)
                                }
                                Text(option.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showCustomProviderDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Configure Custom API Provider (BYO Key)")
                    }
                }
            }
        }

        // User-Controlled Memory
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("USER-CONTROLLED MEMORY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Add or remove facts JARVIS remembers across conversations.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = memoryInput,
                            onValueChange = { memoryInput = it },
                            placeholder = { Text("e.g. I prefer concise Kotlin examples") },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onAddMemory(memoryInput, memoryCategory)
                                memoryInput = ""
                            },
                            enabled = memoryInput.isNotBlank()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Save memory")
                        }
                    }

                    memories.forEach { mem ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.fact, style = MaterialTheme.typography.bodyMedium)
                                Text(mem.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onToggleMemoryPin(mem) }) {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = "Pin memory",
                                    tint = if (mem.pinned) jarvisColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteMemory(mem.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete memory")
                            }
                        }
                    }
                }
            }
        }

        // Data Export, Wipe & Sign Out
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("PRIVACY, EXPORT & ACCOUNT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportData,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export Data")
                        }
                        Button(
                            onClick = onWipeAllData,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Erase Cloud Data")
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out of Google Account")
                    }
                }
            }
        }

        // Transparent Activity History
        item {
            Text("TRANSPARENT ACTIVITY HISTORY", style = MaterialTheme.typography.labelMedium, color = jarvisColors.goldAccent)
        }
        items(logs.take(20), key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(log.actionType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(log.description, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (showCustomProviderDialog) {
        var endpoint by remember { mutableStateOf(preferences.customProviderEndpoint) }
        var model by remember { mutableStateOf(preferences.customProviderModel) }
        var apiKey by remember { mutableStateOf(preferences.customProviderApiKey) }

        AlertDialog(
            onDismissRequest = { showCustomProviderDialog = false },
            title = { Text("Custom API Provider") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Stored privately in on-device DataStore Preferences. Never hardcoded or shared.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("Base URL (e.g. https://api.openai.com/v1)") })
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model Name") })
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("API Key") },
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCustomProvider(endpoint, model, apiKey)
                    showCustomProviderDialog = false
                }) { Text("Save Config") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomProviderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onDismissExport,
            title = { Text("Exported JARVIS Data (JSON)") },
            text = {
                Text(
                    text = exportedJson.take(2500),
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "JARVIS Data Export")
                        putExtra(Intent.EXTRA_TEXT, exportedJson)
                    }
                    context.startActivity(Intent.createChooser(share, "Share JARVIS Export"))
                    onDismissExport()
                }) { Text("Share JSON") }
            },
            dismissButton = {
                TextButton(onClick = onDismissExport) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
