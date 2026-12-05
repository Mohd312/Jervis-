package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.ResearchReport
import com.example.data.model.UiState
import com.example.data.model.WebSearchResult
import com.example.ui.theme.LocalJarvisColors

@Composable
fun ResearchEngineScreen(
    researchState: UiState<Pair<String, List<WebSearchResult>>>?,
    reportsState: UiState<List<ResearchReport>>,
    onRunResearch: (String, Boolean) -> Unit,
    onSaveReport: (String, String, String, List<String>) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteReport: (String) -> Unit
) {
    val jarvisColors = LocalJarvisColors.current
    var queryInput by remember { mutableStateOf("") }
    var deepMode by remember { mutableStateOf(false) }

    val savedReports = (reportsState as? UiState.Success)?.data
        ?.filter { it.reportType == "research" }
        .orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Browser & Research Engine", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Live web search, URL webpage extraction, source comparison, and citation-backed briefings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = queryInput,
                onValueChange = { queryInput = it },
                label = { Text("Enter topic, current event, or webpage URL (https://...)") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("research_query_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !deepMode,
                    onClick = { deepMode = false },
                    label = { Text("Quick Answer") }
                )
                FilterChip(
                    selected = deepMode,
                    onClick = { deepMode = true },
                    label = { Text("Deep Research") }
                )
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { onRunResearch(queryInput, deepMode) },
                    enabled = queryInput.isNotBlank() && researchState !is UiState.Loading,
                    modifier = Modifier.testTag("run_research_button")
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Research")
                }
            }
        }

        when (researchState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Fetching live web sources & synthesizing citations...")
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = researchState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val (summary, sources) = researchState.data
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (deepMode) "DEEP RESEARCH REPORT" else "QUICK BRIEFING",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = {
                                        onSaveReport(
                                            queryInput.take(80),
                                            queryInput,
                                            summary,
                                            sources.map { "${it.title} — ${it.url}" }
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Report")
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(summary, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                if (sources.isNotEmpty()) {
                    item {
                        Text("VERIFIED SOURCES & CITATIONS", style = MaterialTheme.typography.labelMedium, color = jarvisColors.goldAccent)
                    }
                    items(sources) { src ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUrl(src.url) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(src.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        src.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (src.snippet.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(src.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                                    }
                                }
                                Icon(Icons.Default.OpenInBrowser, contentDescription = "Open source in browser")
                            }
                        }
                    }
                }
            }
            null -> Unit
        }

        if (savedReports.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text("SAVED RESEARCH REPORTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(savedReports, key = { it.id }) { report ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(report.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteReport(report.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete report")
                            }
                        }
                        Text(report.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                    }
                }
            }
        }
    }
}
