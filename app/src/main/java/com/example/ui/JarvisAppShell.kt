package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.signOutUser
import com.example.data.model.JarvisSection
import com.example.data.model.UiState
import com.example.data.model.VoiceState
import com.example.ui.screens.CodingStudioScreen
import com.example.ui.screens.CommandHubScreen
import com.example.ui.screens.CreativeStudioScreen
import com.example.ui.screens.ProblemSolverScreen
import com.example.ui.screens.ProductivityAndAutomationScreen
import com.example.ui.screens.ResearchEngineScreen
import com.example.ui.screens.SkillsAndAppsScreen
import com.example.ui.screens.TrustAndSettingsScreen
import com.example.ui.theme.LocalJarvisColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisAppShell(
    viewModel: JarvisViewModel,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember { CredentialManager.create(context) }
    val jarvisColors = LocalJarvisColors.current

    val activeSection by viewModel.activeSection.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val voiceStatusNote by viewModel.voiceStatusNote.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val chatBusy by viewModel.chatBusy.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val disconnectedAppIds by viewModel.disconnectedAppIds.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val codingState by viewModel.codingState.collectAsStateWithLifecycle()
    val creativeImageState by viewModel.creativeImageState.collectAsStateWithLifecycle()
    val visionAnalysisState by viewModel.visionAnalysisState.collectAsStateWithLifecycle()
    val problemSolverState by viewModel.problemSolverState.collectAsStateWithLifecycle()
    val productivityState by viewModel.productivityState.collectAsStateWithLifecycle()
    val automationsState by viewModel.automationsState.collectAsStateWithLifecycle()
    val skillsState by viewModel.skillsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceManager.startListening()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission denied. Type commands anytime or grant permission in Settings.")
            }
        }
    }

    val handleOrbClick: () -> Unit = {
        when (voiceState) {
            VoiceState.LISTENING -> viewModel.voiceManager.stopListening()
            VoiceState.SPEAKING -> viewModel.voiceManager.stopSpeaking()
            VoiceState.PROCESSING -> Unit
            VoiceState.IDLE -> {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.voiceManager.startListening()
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    BackHandler(enabled = activeSection != JarvisSection.COMMAND_HUB) {
        viewModel.navigateTo(JarvisSection.COMMAND_HUB)
    }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                Column(modifier = Modifier.fillMaxHeight().padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("J.A.R.V.I.S.", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Neural Command OS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            viewModel.startNewConversation()
                            scope.launch { drawerState.close() }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "New briefing")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        item {
                            Text("MODULES", style = MaterialTheme.typography.labelSmall, color = jarvisColors.goldAccent, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                        items(JarvisSection.entries) { section ->
                            NavigationDrawerItem(
                                icon = { Icon(sectionIcon(section), contentDescription = null) },
                                label = { Text(section.label) },
                                selected = activeSection == section,
                                onClick = {
                                    viewModel.navigateTo(section)
                                    scope.launch { drawerState.close() }
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("CHAT HISTORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                        items(conversations, key = { it.id }) { conv ->
                            NavigationDrawerItem(
                                label = {
                                    Text(conv.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                },
                                selected = selectedConversationId == conv.id && activeSection == JarvisSection.COMMAND_HUB,
                                badge = {
                                    IconButton(
                                        onClick = { viewModel.deleteConversation(conv.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete conversation", modifier = Modifier.size(16.dp))
                                    }
                                },
                                onClick = {
                                    viewModel.selectConversation(conv.id)
                                    scope.launch { drawerState.close() }
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
        }
    ) {
        val primaryTabs = listOf(
            JarvisSection.COMMAND_HUB,
            JarvisSection.RESEARCH,
            JarvisSection.CODING_STUDIO,
            JarvisSection.CREATIVE_STUDIO,
            JarvisSection.PROBLEM_SOLVER
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(jarvisColors.panelGradientTop, jarvisColors.panelGradientBottom)
                    )
                )
        ) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_menu_button")
                            ) {
                                Icon(Icons.Default.Menu, contentDescription = "Open JARVIS drawer")
                            }
                        },
                        title = {
                            Text(
                                text = activeSection.label,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.setDarkTheme(!preferences.darkTheme) },
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (preferences.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Toggle dark or light theme"
                                )
                            }
                            IconButton(
                                onClick = { viewModel.navigateTo(JarvisSection.CONNECT_APPS) },
                                modifier = Modifier.testTag("quick_apps_button")
                            ) {
                                Icon(Icons.Default.Apps, contentDescription = "Connected apps")
                            }
                            IconButton(
                                onClick = { viewModel.navigateTo(JarvisSection.SECURITY_SETTINGS) },
                                modifier = Modifier.testTag("quick_settings_button")
                            ) {
                                Icon(Icons.Default.Security, contentDescription = "Trust and settings")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ) {
                            primaryTabs.forEach { sec ->
                                NavigationBarItem(
                                    selected = activeSection == sec,
                                    onClick = { viewModel.navigateTo(sec) },
                                    icon = { Icon(sectionIcon(sec), contentDescription = sec.label) },
                                    label = { Text(sec.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            primaryTabs.forEach { sec ->
                                NavigationRailItem(
                                    selected = activeSection == sec,
                                    onClick = { viewModel.navigateTo(sec) },
                                    icon = { Icon(sectionIcon(sec), contentDescription = sec.label) },
                                    label = { Text(sec.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 860.dp)
                                .fillMaxSize()
                        ) {
                            when (activeSection) {
                                JarvisSection.COMMAND_HUB -> CommandHubScreen(
                                    voiceState = voiceState,
                                    rmsLevel = rmsLevel,
                                    partialTranscript = partialTranscript,
                                    voiceStatusNote = voiceStatusNote,
                                    messagesState = messagesState,
                                    streamingReply = streamingReply,
                                    chatBusy = chatBusy,
                                    preferences = preferences,
                                    skillsState = skillsState,
                                    onOrbClick = handleOrbClick,
                                    onSendCommand = { text, bmp -> viewModel.sendUserCommand(text, bmp) },
                                    onQuickNavigate = { viewModel.navigateTo(it) },
                                    onSpeakText = { viewModel.voiceManager.speak(it) }
                                )
                                JarvisSection.RESEARCH -> ResearchEngineScreen(
                                    researchState = researchState,
                                    reportsState = reportsState,
                                    onRunResearch = { q, deep -> viewModel.runResearch(q, deep) },
                                    onSaveReport = { t, q, s, srcs -> viewModel.saveResearchReport(t, q, s, srcs) },
                                    onOpenUrl = { url -> viewModel.appLauncher.launchUrl(url) },
                                    onDeleteReport = { viewModel.deleteReport(it) }
                                )
                                JarvisSection.CODING_STUDIO -> CodingStudioScreen(
                                    codingState = codingState,
                                    projectsState = projectsState,
                                    onGenerateProject = { p, target, existing -> viewModel.runCodingStudio(p, target, existing) },
                                    onSaveProject = { viewModel.saveCodingProject(it) },
                                    onDeleteProject = { viewModel.deleteCodingProject(it) }
                                )
                                JarvisSection.CREATIVE_STUDIO -> CreativeStudioScreen(
                                    imageState = creativeImageState,
                                    visionState = visionAnalysisState,
                                    onGenerateOrEditImage = { p, bmp -> viewModel.generateCreativeImage(p, bmp) },
                                    onAnalyzePhoto = { bmp, q -> viewModel.analyzeSelectedPhoto(bmp, q) }
                                )
                                JarvisSection.PROBLEM_SOLVER -> ProblemSolverScreen(
                                    solverState = problemSolverState,
                                    reportsState = reportsState,
                                    onSolveProblem = { viewModel.solveAnyProblem(it) },
                                    onSavePlan = { q, plan -> viewModel.saveProblemSolverPlan(q, plan) },
                                    onSendToCodingStudio = { codePrompt ->
                                        viewModel.navigateTo(JarvisSection.CODING_STUDIO)
                                        viewModel.runCodingStudio(codePrompt, "android", null)
                                    },
                                    onDeleteReport = { viewModel.deleteReport(it) }
                                )
                                JarvisSection.PRODUCTIVITY -> ProductivityAndAutomationScreen(
                                    initialTab = 0,
                                    productivityState = productivityState,
                                    automationsState = automationsState,
                                    appCatalog = viewModel.appLauncher.catalog,
                                    onAddProductivityItem = { type, title, det, due, pri -> viewModel.addProductivityItem(type, title, det, due, pri) },
                                    onToggleProductivity = { viewModel.toggleProductivityCompleted(it) },
                                    onDeleteProductivity = { viewModel.deleteProductivityItem(it) },
                                    onLaunchApp = { app, q -> viewModel.requestAppLaunch(app, q) },
                                    onCreateAutomation = { viewModel.createNaturalLanguageAutomation(it) },
                                    onSetAutomationStatus = { id, status, run -> viewModel.setAutomationStatus(id, status, run) },
                                    onDeleteAutomation = { viewModel.deleteAutomation(it) }
                                )
                                JarvisSection.AUTOMATIONS -> ProductivityAndAutomationScreen(
                                    initialTab = 1,
                                    productivityState = productivityState,
                                    automationsState = automationsState,
                                    appCatalog = viewModel.appLauncher.catalog,
                                    onAddProductivityItem = { type, title, det, due, pri -> viewModel.addProductivityItem(type, title, det, due, pri) },
                                    onToggleProductivity = { viewModel.toggleProductivityCompleted(it) },
                                    onDeleteProductivity = { viewModel.deleteProductivityItem(it) },
                                    onLaunchApp = { app, q -> viewModel.requestAppLaunch(app, q) },
                                    onCreateAutomation = { viewModel.createNaturalLanguageAutomation(it) },
                                    onSetAutomationStatus = { id, status, run -> viewModel.setAutomationStatus(id, status, run) },
                                    onDeleteAutomation = { viewModel.deleteAutomation(it) }
                                )
                                JarvisSection.SKILLS -> SkillsAndAppsScreen(
                                    initialTab = 0,
                                    skillsState = skillsState,
                                    appLauncher = viewModel.appLauncher,
                                    disconnectedAppIds = disconnectedAppIds,
                                    onToggleSkill = { viewModel.toggleSkill(it) },
                                    onCreateSkill = { n, c, d, p -> viewModel.createCustomSkill(n, c, d, p) },
                                    onDeleteSkill = { viewModel.deleteSkill(it) },
                                    onLaunchApp = { app, q -> viewModel.requestAppLaunch(app, q) },
                                    onToggleAppConnection = { viewModel.toggleAppConnection(it) }
                                )
                                JarvisSection.CONNECT_APPS -> SkillsAndAppsScreen(
                                    initialTab = 1,
                                    skillsState = skillsState,
                                    appLauncher = viewModel.appLauncher,
                                    disconnectedAppIds = disconnectedAppIds,
                                    onToggleSkill = { viewModel.toggleSkill(it) },
                                    onCreateSkill = { n, c, d, p -> viewModel.createCustomSkill(n, c, d, p) },
                                    onDeleteSkill = { viewModel.deleteSkill(it) },
                                    onLaunchApp = { app, q -> viewModel.requestAppLaunch(app, q) },
                                    onToggleAppConnection = { viewModel.toggleAppConnection(it) }
                                )
                                JarvisSection.SECURITY_SETTINGS -> TrustAndSettingsScreen(
                                    userEmail = userEmail,
                                    preferences = preferences,
                                    memoriesState = memoriesState,
                                    activityLogsState = activityLogsState,
                                    exportedJson = exportedJson,
                                    onSetDarkTheme = { viewModel.setDarkTheme(it) },
                                    onSelectModel = { viewModel.setSelectedModel(it) },
                                    onSetAutoSpeak = { viewModel.setAutoSpeak(it) },
                                    onSetContinuousVoice = { viewModel.setContinuousConversation(it) },
                                    onSetVoiceLocale = { viewModel.setVoiceLocale(it) },
                                    onSetConfirmSensitive = { viewModel.setConfirmSensitiveActions(it) },
                                    onSaveCustomProvider = { e, m, k -> viewModel.saveCustomProvider(e, m, k) },
                                    onAddMemory = { f, c -> viewModel.addMemory(f, c) },
                                    onToggleMemoryPin = { viewModel.toggleMemoryPin(it) },
                                    onDeleteMemory = { viewModel.deleteMemory(it) },
                                    onExportData = { viewModel.exportAllData() },
                                    onDismissExport = { viewModel.dismissExportPreview() },
                                    onWipeAllData = { viewModel.wipeAllCloudData() },
                                    onSignOut = {
                                        signOutUser(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingAction() },
            title = { Text(action.title) },
            text = { Text(action.description) },
            confirmButton = {
                Button(onClick = {
                    viewModel.dismissPendingAction()
                    action.onConfirm()
                }) {
                    Text("Approve")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPendingAction() }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun sectionIcon(section: JarvisSection): ImageVector = when (section) {
    JarvisSection.COMMAND_HUB -> Icons.Default.AutoAwesome
    JarvisSection.RESEARCH -> Icons.Default.TravelExplore
    JarvisSection.CODING_STUDIO -> Icons.Default.Code
    JarvisSection.CREATIVE_STUDIO -> Icons.Default.Palette
    JarvisSection.PROBLEM_SOLVER -> Icons.Default.Psychology
    JarvisSection.PRODUCTIVITY -> Icons.Default.CalendarMonth
    JarvisSection.AUTOMATIONS -> Icons.Default.Bolt
    JarvisSection.SKILLS -> Icons.Default.Extension
    JarvisSection.CONNECT_APPS -> Icons.Default.Apps
    JarvisSection.SECURITY_SETTINGS -> Icons.Default.Security
}
