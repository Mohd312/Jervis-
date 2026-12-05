package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AppCategory
import com.example.data.model.ConnectedAppInfo
import com.example.data.model.CustomSkill
import com.example.data.model.UiState
import com.example.data.service.AppLauncherService
import com.example.ui.theme.LocalJarvisColors

@Composable
fun SkillsAndAppsScreen(
    initialTab: Int,
    skillsState: UiState<List<CustomSkill>>,
    appLauncher: AppLauncherService,
    disconnectedAppIds: Set<String>,
    onToggleSkill: (CustomSkill) -> Unit,
    onCreateSkill: (String, String, String, String) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onLaunchApp: (ConnectedAppInfo, String) -> Unit,
    onToggleAppConnection: (String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Skill Library") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Connect Apps") })
        }

        if (selectedTab == 0) {
            SkillLibrarySection(
                skillsState = skillsState,
                onToggleSkill = onToggleSkill,
                onCreateSkill = onCreateSkill,
                onDeleteSkill = onDeleteSkill
            )
        } else {
            ConnectAppsMarketplace(
                appLauncher = appLauncher,
                disconnectedAppIds = disconnectedAppIds,
                onLaunchApp = onLaunchApp,
                onToggleAppConnection = onToggleAppConnection
            )
        }
    }
}

@Composable
private fun SkillLibrarySection(
    skillsState: UiState<List<CustomSkill>>,
    onToggleSkill: (CustomSkill) -> Unit,
    onCreateSkill: (String, String, String, String) -> Unit,
    onDeleteSkill: (String) -> Unit
) {
    val jarvisColors = LocalJarvisColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    val skills = (skillsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("JARVIS Skill Library", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Activate and combine multiple skills to tailor JARVIS's expertise. Custom skills inject your approved instructions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_skill_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        items(skills, key = { it.id }) { skill ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (skill.active) MaterialTheme.colorScheme.primary else jarvisColors.glassBorder,
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(skill.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (skill.name.contains("Trading", ignoreCase = true)) {
                                "${skill.category.uppercase()} • EDUCATIONAL ONLY"
                            } else {
                                skill.category.uppercase()
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(skill.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!skill.builtin) {
                        IconButton(onClick = { onDeleteSkill(skill.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete custom skill")
                        }
                    }
                    Switch(
                        checked = skill.active,
                        onCheckedChange = { onToggleSkill(skill) }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Custom") }
        var desc by remember { mutableStateOf("") }
        var addon by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Custom Skill") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Skill Name") })
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = addon, onValueChange = { addon = it }, label = { Text("Behavior Instructions") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateSkill(name, category, desc.ifBlank { name }, addon.ifBlank { desc })
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save Skill") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ConnectAppsMarketplace(
    appLauncher: AppLauncherService,
    disconnectedAppIds: Set<String>,
    onLaunchApp: (ConnectedAppInfo, String) -> Unit,
    onToggleAppConnection: (String) -> Unit
) {
    val jarvisColors = LocalJarvisColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Connected Apps Marketplace", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Launch Android apps and web services via official Intents & OAuth-safe workflows. Sensitive actions always prompt for your confirmation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AppCategory.entries.forEach { category ->
            val appsInCat = appLauncher.catalog.filter { it.category == category }
            item {
                Text(
                    text = category.label.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = jarvisColors.goldAccent,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(appsInCat, key = { it.id }) { app ->
                val connected = app.id !in disconnectedAppIds
                val installed = appLauncher.isAppInstalled(app.packageName)

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(if (connected) "CONNECTED" else "DISCONNECTED")
                                        append(" • ")
                                        append(if (installed) "Device Ready" else "Web Fallback")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (connected) jarvisColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = connected,
                                onCheckedChange = { onToggleAppConnection(app.id) }
                            )
                        }

                        Text(app.description, style = MaterialTheme.typography.bodyMedium)
                        Text("Permissions: ${app.permissionsNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLaunchApp(app, "") },
                                enabled = connected
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(app.availableActions.firstOrNull() ?: "Open")
                            }
                            if (app.availableActions.size > 1) {
                                OutlinedButton(
                                    onClick = { onLaunchApp(app, if (app.id == "clock") "timer" else "AI") },
                                    enabled = connected
                                ) {
                                    Text(app.availableActions[1])
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
