package com.example.ui.screens

import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.CodingProject
import com.example.data.model.CodingStudioOutput
import com.example.data.model.UiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalJarvisColors

@Composable
fun CodingStudioScreen(
    codingState: UiState<CodingStudioOutput>?,
    projectsState: UiState<List<CodingProject>>,
    onGenerateProject: (String, String, String?) -> Unit,
    onSaveProject: (CodingStudioOutput) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    val context = LocalContext.current
    val jarvisColors = LocalJarvisColors.current

    var promptText by remember { mutableStateOf("") }
    var existingCode by remember { mutableStateOf("") }
    var showDebugBox by remember { mutableStateOf(false) }
    var targetType by remember { mutableStateOf("web") }
    var outputTab by remember { mutableIntStateOf(0) }

    val savedProjects = (projectsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("JARVIS Coding Studio", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Build websites with live preview, Android Jetpack Compose apps, Python tools, or debug existing code.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("web" to "Website (Live Preview)", "android" to "Android App", "kotlin" to "Kotlin", "python" to "Python", "script" to "JS / Script").forEach { (id, label) ->
                    FilterChip(
                        selected = targetType == id,
                        onClick = { targetType = id },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                label = { Text("Describe app, website, or coding task...") },
                placeholder = { Text("e.g. Build an educational solar system explorer website or a FoodShare Android app") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coding_prompt_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { showDebugBox = !showDebugBox }) {
                    Text(if (showDebugBox) "Hide Existing Code" else "Paste Code to Debug/Explain")
                }

                Button(
                    onClick = {
                        onGenerateProject(
                            promptText,
                            targetType,
                            existingCode.takeIf { showDebugBox && it.isNotBlank() }
                        )
                    },
                    enabled = promptText.isNotBlank() && codingState !is UiState.Loading,
                    modifier = Modifier.testTag("generate_code_button")
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate")
                }
            }

            if (showDebugBox) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = existingCode,
                    onValueChange = { existingCode = it },
                    label = { Text("Paste existing source code to debug or refactor") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        when (codingState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Architecting files, database structure, and source code...")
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
                        Text(codingState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            is UiState.Success -> {
                val out = codingState.data
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, jarvisColors.glassBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(out.projectName, style = MaterialTheme.typography.titleLarge)
                                    Text("${out.language} • ${out.targetType.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Row {
                                    IconButton(onClick = { onSaveProject(out) }) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Save project")
                                    }
                                    IconButton(onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, out.projectName)
                                            putExtra(Intent.EXTRA_TEXT, out.primaryCode)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Export Source Code"))
                                    }) {
                                        Icon(Icons.Default.Share, contentDescription = "Export source code")
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(out.summary, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(10.dp))

                            val tabs = if (out.targetType == "web") {
                                listOf("Live Preview", "Source Code", "Architecture & DB", "Publish Guide")
                            } else {
                                listOf("Source Code", "Architecture & DB", "Files", "Test & Publish")
                            }
                            TabRow(selectedTabIndex = outputTab.coerceAtMost(tabs.lastIndex)) {
                                tabs.forEachIndexed { idx, title ->
                                    Tab(
                                        selected = outputTab == idx,
                                        onClick = { outputTab = idx },
                                        text = { Text(title, maxLines = 1) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            val activeLabel = tabs.getOrElse(outputTab) { "Source Code" }
                            when (activeLabel) {
                                "Live Preview" -> {
                                    AndroidView(
                                        factory = { ctx ->
                                            WebView(ctx).apply {
                                                settings.javaScriptEnabled = true
                                                webViewClient = WebViewClient()
                                                loadDataWithBaseURL(null, out.primaryCode, "text/html", "UTF-8", null)
                                            }
                                        },
                                        update = { webView ->
                                            webView.loadDataWithBaseURL(null, out.primaryCode, "text/html", "UTF-8", null)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(340.dp)
                                    )
                                }
                                "Source Code" -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = out.primaryCode,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                "Architecture & DB" -> {
                                    Text(out.architectureAndDb, style = MaterialTheme.typography.bodyLarge)
                                }
                                "Files" -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        out.fileTree.forEach { f ->
                                            Text("• $f", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                                else -> {
                                    Text(out.testAndPublishGuide, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
            null -> Unit
        }

        if (savedProjects.isNotEmpty()) {
            item {
                Text("SAVED STUDIO PROJECTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            items(savedProjects, key = { it.id }) { proj ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, style = MaterialTheme.typography.titleMedium)
                                Text("${proj.language} • ${proj.targetType.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, proj.name)
                                    putExtra(Intent.EXTRA_TEXT, proj.primaryCode)
                                }
                                context.startActivity(Intent.createChooser(share, "Export ${proj.name}"))
                            }) {
                                Icon(Icons.Default.Share, contentDescription = "Share project")
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete project")
                            }
                        }
                        Text(proj.summary, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
                    }
                }
            }
        }
    }
}
