package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.AutomationWorkflow
import com.example.data.model.ConnectedAppInfo
import com.example.data.model.ProductivityItem
import com.example.data.model.UiState
import com.example.ui.theme.LocalJarvisColors

@Composable
fun ProductivityAndAutomationScreen(
    initialTab: Int,
    productivityState: UiState<List<ProductivityItem>>,
    automationsState: UiState<List<AutomationWorkflow>>,
    appCatalog: List<ConnectedAppInfo>,
    onAddProductivityItem: (String, String, String, String, String) -> Unit,
    onToggleProductivity: (ProductivityItem) -> Unit,
    onDeleteProductivity: (String) -> Unit,
    onLaunchApp: (ConnectedAppInfo, String) -> Unit,
    onCreateAutomation: (String) -> Unit,
    onSetAutomationStatus: (String, String, Boolean) -> Unit,
    onDeleteAutomation: (String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Planner & Notes") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Automation Engine") })
        }

        if (selectedTab == 0) {
            PlannerSection(
                productivityState = productivityState,
                appCatalog = appCatalog,
                onAddItem = onAddProductivityItem,
                onToggleItem = onToggleProductivity,
                onDeleteItem = onDeleteProductivity,
                onLaunchApp = onLaunchApp
            )
        } else {
            AutomationEngineSection(
                automationsState = automationsState,
                onCreateAutomation = onCreateAutomation,
                onSetStatus = onSetAutomationStatus,
                onDeleteAutomation = onDeleteAutomation
            )
        }
    }
}

@Composable
private fun PlannerSection(
    productivityState: UiState<List<ProductivityItem>>,
    appCatalog: List<ConnectedAppInfo>,
    onAddItem: (String, String, String, String, String) -> Unit,
    onToggleItem: (ProductivityItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onLaunchApp: (ConnectedAppInfo, String) -> Unit
) {
    val jarvisColors = LocalJarvisColors.current
    var itemType by remember { mutableStateOf("task") }
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var dueLabel by remember { mutableStateOf("Today") }
    var priority by remember { mutableStateOf("medium") }

    val items = (productivityState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Personal Productivity Hub", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                appCatalog.find { it.id == "google_calendar" }?.let { cal ->
                    AssistChip(
                        onClick = { onLaunchApp(cal, title) },
                        leadingIcon = { Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Open Calendar") }
                    )
                }
                appCatalog.find { it.id == "clock" }?.let { clk ->
                    AssistChip(
                        onClick = { onLaunchApp(clk, "timer") },
                        leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Set 5m Timer") }
                    )
                }
                appCatalog.find { it.id == "gmail" }?.let { gmail ->
                    AssistChip(
                        onClick = { onLaunchApp(gmail, title) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Draft in Gmail") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("task" to "To-Do", "reminder" to "Reminder", "note" to "Note", "event" to "Calendar", "email_draft" to "Email Draft").forEach { (id, label) ->
                    FilterChip(selected = itemType == id, onClick = { itemType = id }, label = { Text(label) })
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (task, reminder, note, or email subject)") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("planner_title_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text("Notes / meeting summary / draft body") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = dueLabel,
                    onValueChange = { dueLabel = it },
                    label = { Text("When") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                listOf("low", "medium", "high").forEach { p ->
                    FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.uppercase()) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onAddItem(itemType, title, details, dueLabel, priority)
                    title = ""
                    details = ""
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_planner_item_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save to Cloud Planner")
            }
        }

        items(items, key = { it.id }) { item ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onToggleItem(item) }) {
                        Icon(
                            imageVector = if (item.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = "Toggle completion",
                            tint = if (item.completed) jarvisColors.success else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            text = "${item.itemType.uppercase()} • ${item.dueLabel} • ${item.priority.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (item.details.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(item.details, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                        }
                    }
                    IconButton(onClick = { onDeleteItem(item.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete item")
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomationEngineSection(
    automationsState: UiState<List<AutomationWorkflow>>,
    onCreateAutomation: (String) -> Unit,
    onSetStatus: (String, String, Boolean) -> Unit,
    onDeleteAutomation: (String) -> Unit
) {
    val jarvisColors = LocalJarvisColors.current
    var ruleInput by remember { mutableStateOf("") }
    val workflows = (automationsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("JARVIS Automation Engine", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Create workflows in plain English. All automations require your explicit review & approval before activation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "When I wake up, tell me today's weather and schedule.",
                    "Every evening, summarize my calendar.",
                    "When I save a website, summarize it and save the notes."
                ).forEach { ex ->
                    AssistChip(onClick = { ruleInput = ex }, label = { Text(ex.take(32) + "...") })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = ruleInput,
                onValueChange = { ruleInput = it },
                label = { Text("Describe automation rule in natural language...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("automation_rule_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onCreateAutomation(ruleInput)
                    ruleInput = ""
                },
                enabled = ruleInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_automation_button")
            ) {
                Text("Draft Workflow for Approval")
            }
        }

        items(workflows, key = { it.id }) { flow ->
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
                        Text(flow.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when (flow.status) {
                                "active" -> jarvisColors.success.copy(alpha = 0.2f)
                                "pending_approval" -> jarvisColors.goldAccent.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = flow.status.replace("_", " ").uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text("Trigger: ${flow.triggerDescription}", style = MaterialTheme.typography.bodyMedium)
                    Text("Action: ${flow.actionSummary}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Runs: ${flow.runCount}", style = MaterialTheme.typography.labelSmall)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (flow.status != "active") {
                            Button(onClick = { onSetStatus(flow.id, "active", false) }) {
                                Text(if (flow.status == "pending_approval") "Approve & Activate" else "Resume")
                            }
                        } else {
                            OutlinedButton(onClick = { onSetStatus(flow.id, "paused", false) }) {
                                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pause")
                            }
                            Button(onClick = { onSetStatus(flow.id, "active", true) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run")
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { onDeleteAutomation(flow.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete workflow")
                        }
                    }
                }
            }
        }
    }
}
