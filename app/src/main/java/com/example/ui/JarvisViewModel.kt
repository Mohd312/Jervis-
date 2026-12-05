package com.example.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.JarvisPreferences
import com.example.core.SettingsPreferences
import com.example.data.model.ActivityLog
import com.example.data.model.AutomationWorkflow
import com.example.data.model.ChatMessage
import com.example.data.model.CodingProject
import com.example.data.model.CodingStudioOutput
import com.example.data.model.ConnectedAppInfo
import com.example.data.model.ConversationThread
import com.example.data.model.CustomSkill
import com.example.data.model.JarvisCatalog
import com.example.data.model.JarvisSection
import com.example.data.model.MemoryEntry
import com.example.data.model.PendingSensitiveAction
import com.example.data.model.ProblemSolverPlan
import com.example.data.model.ProductivityItem
import com.example.data.model.ResearchReport
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VoiceState
import com.example.data.model.WebSearchResult
import com.example.data.repository.JarvisFirestoreRepository
import com.example.data.service.AppLauncherService
import com.example.data.service.JarvisAiService
import com.example.data.service.VoiceAssistantManager
import com.example.data.service.WebResearchClient
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "JarvisVM"

class JarvisViewModel(
    val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String?,
    private val repository: JarvisFirestoreRepository,
    private val aiService: JarvisAiService,
    private val webResearchClient: WebResearchClient,
    val appLauncher: AppLauncherService,
    private val settingsPrefs: SettingsPreferences,
    val voiceManager: VoiceAssistantManager
) : ViewModel() {

    val preferences: StateFlow<JarvisPreferences> = settingsPrefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, JarvisPreferences())

    val voiceState: StateFlow<VoiceState> = voiceManager.voiceState
    val rmsLevel: StateFlow<Float> = voiceManager.rmsLevel
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val voiceStatusNote: StateFlow<String?> = voiceManager.voiceStatusNote

    private val _activeSection = MutableStateFlow(JarvisSection.COMMAND_HUB)
    val activeSection: StateFlow<JarvisSection> = _activeSection.asStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _chatBusy = MutableStateFlow(false)
    val chatBusy: StateFlow<Boolean> = _chatBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingSensitiveAction?>(null)
    val pendingAction: StateFlow<PendingSensitiveAction?> = _pendingAction.asStateFlow()

    // Connected apps user-enabled map (in-memory toggle backed by preferences/activity log)
    private val _disconnectedAppIds = MutableStateFlow<Set<String>>(emptySet())
    val disconnectedAppIds: StateFlow<Set<String>> = _disconnectedAppIds.asStateFlow()

    // Research Engine State
    private val _researchState = MutableStateFlow<UiState<Pair<String, List<WebSearchResult>>>?>(null)
    val researchState: StateFlow<UiState<Pair<String, List<WebSearchResult>>>?> = _researchState.asStateFlow()

    // Coding Studio State
    private val _codingState = MutableStateFlow<UiState<CodingStudioOutput>?>(null)
    val codingState: StateFlow<UiState<CodingStudioOutput>?> = _codingState.asStateFlow()

    // Creative Studio State
    private val _creativeImageState = MutableStateFlow<UiState<Bitmap>?>(null)
    val creativeImageState: StateFlow<UiState<Bitmap>?> = _creativeImageState.asStateFlow()
    private val _visionAnalysisState = MutableStateFlow<UiState<String>?>(null)
    val visionAnalysisState: StateFlow<UiState<String>?> = _visionAnalysisState.asStateFlow()

    // Universal Problem Solver State
    private val _problemSolverState = MutableStateFlow<UiState<ProblemSolverPlan>?>(null)
    val problemSolverState: StateFlow<UiState<ProblemSolverPlan>?> = _problemSolverState.asStateFlow()

    // Exported Data JSON Preview
    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(VM_TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toUiState("profile")

    val conversationsState: StateFlow<UiState<List<ConversationThread>>> =
        repository.observeConversations(currentUserId).toUiState("conversations")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedConversationId
            .flatMapLatest { convId ->
                if (convId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeMessages(currentUserId, convId)
            }
            .toUiState("messages")

    val memoriesState: StateFlow<UiState<List<MemoryEntry>>> =
        repository.observeMemories(currentUserId).toUiState("memories")

    val productivityState: StateFlow<UiState<List<ProductivityItem>>> =
        repository.observeProductivity(currentUserId).toUiState("productivity")

    val automationsState: StateFlow<UiState<List<AutomationWorkflow>>> =
        repository.observeAutomations(currentUserId).toUiState("automations")

    val skillsState: StateFlow<UiState<List<CustomSkill>>> =
        repository.observeSkills(currentUserId).toUiState("skills")

    val projectsState: StateFlow<UiState<List<CodingProject>>> =
        repository.observeProjects(currentUserId).toUiState("projects")

    val reportsState: StateFlow<UiState<List<ResearchReport>>> =
        repository.observeReports(currentUserId).toUiState("reports")

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        repository.observeActivityLogs(currentUserId).toUiState("activity")

    private var seededInitialSkills = false

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, userDisplayName, userEmail)
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                voiceManager.updateVoiceSettings(prefs.voiceLocaleTag, prefs.speechRate)
            }
        }
        viewModelScope.launch {
            skillsState.collect { state ->
                if (!seededInitialSkills && state is UiState.Success && state.data.isEmpty()) {
                    seededInitialSkills = true
                    seedDefaultSkillsInternal()
                }
            }
        }
        viewModelScope.launch {
            conversationsState.collect { state ->
                if (_selectedConversationId.value == null && state is UiState.Success && state.data.isNotEmpty()) {
                    _selectedConversationId.value = state.data.first().id
                }
            }
        }
    }

    fun navigateTo(section: JarvisSection) {
        _activeSection.value = section
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun dismissPendingAction() {
        _pendingAction.value = null
    }

    fun selectConversation(conversationId: String) {
        _selectedConversationId.value = conversationId
        _activeSection.value = JarvisSection.COMMAND_HUB
    }

    fun startNewConversation() {
        viewModelScope.launch {
            val model = preferences.value.selectedModelId
            repository.createConversation(currentUserId, "Briefing ${java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}", model)
                .onSuccess { newId ->
                    _selectedConversationId.value = newId
                    _activeSection.value = JarvisSection.COMMAND_HUB
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to create conversation"
                }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(currentUserId, conversationId)
            if (_selectedConversationId.value == conversationId) {
                _selectedConversationId.value = null
            }
        }
    }

    fun handleVoiceTranscript(transcript: String) {
        sendUserCommand(transcript, attachedImage = null, fromVoice = true)
    }

    fun onVoiceTtsFinished() {
        if (preferences.value.continuousConversation && _activeSection.value == JarvisSection.COMMAND_HUB) {
            voiceManager.startListening()
        }
    }

    fun sendUserCommand(
        rawInput: String,
        attachedImage: Bitmap? = null,
        fromVoice: Boolean = false
    ) {
        val text = rawInput.trim()
        if (text.isBlank() && attachedImage == null) return
        if (_chatBusy.value) return

        viewModelScope.launch {
            _chatBusy.value = true
            val modelId = preferences.value.selectedModelId
            try {
                var convId = _selectedConversationId.value
                if (convId.isNullOrBlank()) {
                    val created = repository.createConversation(
                        currentUserId,
                        text.take(48).ifBlank { "Multimodal Briefing" },
                        modelId
                    )
                    convId = created.getOrElse {
                        _statusBanner.value = it.localizedMessage ?: "Could not start thread"
                        return@launch
                    }
                    _selectedConversationId.value = convId
                }

                val displayUserMsg = if (attachedImage != null && text.isBlank()) "Analyze this image." else text
                repository.addChatMessage(
                    uid = currentUserId,
                    conversationId = convId,
                    role = "user",
                    content = displayUserMsg,
                    modelUsed = modelId,
                    actionLabel = if (fromVoice) "Voice Input" else if (attachedImage != null) "Multimodal" else null
                )

                // Check for direct device / app / productivity commands
                val lower = displayUserMsg.lowercase()
                if (attachedImage == null && tryHandleDirectAssistantCommand(convId, displayUserMsg, lower, modelId)) {
                    return@launch
                }

                // Otherwise run full AI chat with pinned memories + active skills
                val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
                val activeSkills = (skillsState.value as? UiState.Success)?.data.orEmpty().filter { it.active }
                val historyMsgs = (messagesState.value as? UiState.Success)?.data.orEmpty()
                    .takeLast(12)
                    .map { it.role to it.content }

                val systemPrompt = buildJarvisSystemPrompt(memories, activeSkills)
                val prefs = preferences.value

                _streamingReply.value = ""
                val buffer = StringBuilder()
                aiService.streamChatReply(
                    modelId = modelId,
                    systemPrompt = systemPrompt,
                    history = historyMsgs,
                    userMessage = displayUserMsg,
                    attachedImage = attachedImage,
                    customEndpoint = prefs.customProviderEndpoint,
                    customModel = prefs.customProviderModel,
                    customApiKey = prefs.customProviderApiKey
                ).collect { accumulated ->
                    buffer.clear()
                    buffer.append(accumulated)
                    _streamingReply.value = accumulated
                }

                val finalReply = buffer.toString().trim()
                _streamingReply.value = null
                if (finalReply.isNotBlank()) {
                    repository.addChatMessage(
                        uid = currentUserId,
                        conversationId = convId,
                        role = "assistant",
                        content = finalReply,
                        modelUsed = modelId
                    )
                    if (fromVoice || prefs.autoSpeakReplies) {
                        voiceManager.speak(finalReply)
                    }
                } else {
                    _statusBanner.value = "JARVIS returned an empty response."
                }
            } catch (e: TimeoutCancellationException) {
                _streamingReply.value = null
                _statusBanner.value = "Request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _streamingReply.value = null
                Log.e(VM_TAG, "Chat error", e)
                _statusBanner.value = e.localizedMessage ?: "AI request failed."
            } finally {
                _chatBusy.value = false
                voiceManager.setIdle()
            }
        }
    }

    private suspend fun tryHandleDirectAssistantCommand(
        convId: String,
        originalText: String,
        lower: String,
        modelId: String
    ): Boolean {
        // 1. Voice/Text App Launch detection
        val launchTriggers = listOf("open ", "launch ", "start ", "play music", "play spotify")
        if (launchTriggers.any { it in lower }) {
            val matchedApp = matchConnectedApp(lower)
            if (matchedApp != null) {
                val query = extractQueryAfterApp(originalText, matchedApp.name)
                if (matchedApp.sensitiveConfirmation && preferences.value.confirmSensitiveActions) {
                    _pendingAction.value = PendingSensitiveAction(
                        title = "Confirm ${matchedApp.name} Action",
                        description = "JARVIS wants to open ${matchedApp.name}${if (query.isNotBlank()) " with \"$query\"" else ""}. Approve?",
                        actionType = "APP_LAUNCH_${matchedApp.id.uppercase()}",
                        onConfirm = {
                            val outcome = appLauncher.launchApp(matchedApp.id, query)
                            viewModelScope.launch {
                                repository.logActivity(
                                    currentUserId,
                                    "APP_LAUNCH",
                                    "Confirmed & launched ${matchedApp.name}: ${outcome.message}",
                                    confirmationRequired = true,
                                    approved = true
                                )
                                _statusBanner.value = outcome.message
                            }
                        }
                    )
                    val reply = "I've prepared ${matchedApp.name}. Please confirm the prompt on screen to proceed."
                    repository.addChatMessage(currentUserId, convId, "assistant", reply, modelId, actionLabel = "Awaiting Confirmation")
                    if (preferences.value.autoSpeakReplies) voiceManager.speak(reply)
                    return true
                } else {
                    val outcome = appLauncher.launchApp(matchedApp.id, query)
                    repository.logActivity(currentUserId, "APP_LAUNCH", outcome.message, confirmationRequired = false, approved = true)
                    repository.addChatMessage(currentUserId, convId, "assistant", outcome.message, modelId, actionLabel = "Launched ${matchedApp.name}")
                    if (preferences.value.autoSpeakReplies) voiceManager.speak(outcome.message)
                    return true
                }
            }
        }

        // 2. Quick Reminder / Task creation
        if (lower.startsWith("create a reminder") || lower.startsWith("remind me") || lower.startsWith("add reminder")) {
            val title = originalText
                .replace(Regex("^(jarvis[,\\s]+)?(create a reminder|remind me|add reminder)(\\s+to)?\\s*", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { originalText }
            val due = if ("tomorrow" in lower) "Tomorrow" else "Upcoming"
            repository.addProductivityItem(currentUserId, "reminder", title, "Created via JARVIS assistant", due, "medium")
            repository.logActivity(currentUserId, "REMINDER_CREATED", "Created reminder: $title")
            val reply = "Reminder saved to your Planner: \"$title\" ($due)."
            repository.addChatMessage(currentUserId, convId, "assistant", reply, modelId, actionLabel = "Reminder Saved")
            if (preferences.value.autoSpeakReplies) voiceManager.speak(reply)
            return true
        }

        // 3. Direct Image prompt shortcut
        if (lower.startsWith("create an image") || lower.startsWith("generate an image") || lower.startsWith("draw ")) {
            _activeSection.value = JarvisSection.CREATIVE_STUDIO
            generateCreativeImage(originalText)
            val reply = "Routing to Creative Studio to synthesize: \"$originalText\"."
            repository.addChatMessage(currentUserId, convId, "assistant", reply, modelId, actionLabel = "Creative Studio")
            return true
        }

        return false
    }

    private fun matchConnectedApp(lower: String): ConnectedAppInfo? {
        if ("youtube music" in lower) return appLauncher.catalog.find { it.id == "youtube_music" }
        if ("youtube" in lower) return appLauncher.catalog.find { it.id == "youtube" }
        if ("spotify" in lower || "play my music" in lower || "play music" in lower) return appLauncher.catalog.find { it.id == "spotify" }
        if ("google maps" in lower || "maps" in lower) return appLauncher.catalog.find { it.id == "google_maps" }
        if ("calendar" in lower) return appLauncher.catalog.find { it.id == "google_calendar" }
        if ("gmail" in lower || "email" in lower) return appLauncher.catalog.find { it.id == "gmail" }
        if ("drive" in lower) return appLauncher.catalog.find { it.id == "google_drive" }
        if ("canva" in lower) return appLauncher.catalog.find { it.id == "canva" }
        if ("github" in lower) return appLauncher.catalog.find { it.id == "github" }
        if ("clock" in lower || "alarm" in lower || "timer" in lower) return appLauncher.catalog.find { it.id == "clock" }
        if ("camera" in lower) return appLauncher.catalog.find { it.id == "camera" }
        if ("contacts" in lower) return appLauncher.catalog.find { it.id == "contacts" }
        if ("gallery" in lower || "photos" in lower) return appLauncher.catalog.find { it.id == "gallery" }
        if ("file manager" in lower || "files" in lower) return appLauncher.catalog.find { it.id == "file_manager" }
        if ("browser" in lower) return appLauncher.catalog.find { it.id == "browser" }
        if ("dialer" in lower || "phone" in lower) return appLauncher.catalog.find { it.id == "dialer" }
        if ("message" in lower || "sms" in lower) return appLauncher.catalog.find { it.id == "messages" }
        return null
    }

    private fun extractQueryAfterApp(raw: String, appName: String): String {
        val idx = raw.lowercase().indexOf(appName.lowercase())
        if (idx >= 0) {
            val tail = raw.substring(idx + appName.length).trim()
            return tail.removePrefix("for").removePrefix("to").removePrefix("and search").trim()
        }
        return ""
    }

    private fun buildJarvisSystemPrompt(memories: List<MemoryEntry>, activeSkills: List<CustomSkill>): String {
        return buildString {
            appendLine("You are JARVIS, a brilliant, calm, witty, and highly capable personal AI assistant.")
            appendLine("Capabilities: Coding & debugging, live web research, multimodal vision, mathematical derivations, multilingual translation, productivity planning, and universal problem solving.")
            appendLine("Rules:")
            appendLine("- Be concise, structured, and factual. Clearly indicate if something cannot be verified in real time or if AI-generated info could be inaccurate.")
            appendLine("- Never pretend to execute background financial trades or secret device actions.")
            if (memories.isNotEmpty()) {
                appendLine("\nUser-Controlled Memory Context:")
                memories.sortedByDescending { it.pinned }.take(12).forEach {
                    appendLine("- [${it.category}] ${it.fact}")
                }
            }
            if (activeSkills.isNotEmpty()) {
                appendLine("\nActivated JARVIS Skills:")
                activeSkills.take(8).forEach { skill ->
                    appendLine("- ${skill.name}: ${skill.systemPromptAddon}")
                }
            }
        }
    }

    // App Launch with Confirmation Gate
    fun requestAppLaunch(app: ConnectedAppInfo, query: String = "") {
        if (app.id in _disconnectedAppIds.value) {
            _statusBanner.value = "${app.name} is currently disconnected. Re-enable it in Connect Apps."
            return
        }
        if (app.id == "voice_recorder") {
            _activeSection.value = JarvisSection.COMMAND_HUB
            voiceManager.startListening()
            return
        }
        if (app.sensitiveConfirmation && preferences.value.confirmSensitiveActions) {
            _pendingAction.value = PendingSensitiveAction(
                title = "Confirm ${app.name} Launch",
                description = "Approve opening ${app.name}? ${app.permissionsNote}",
                actionType = "APP_LAUNCH_${app.id.uppercase()}",
                onConfirm = {
                    val outcome = appLauncher.launchApp(app.id, query)
                    viewModelScope.launch {
                        repository.logActivity(currentUserId, "APP_LAUNCH", "User approved ${app.name}: ${outcome.message}", true, true)
                    }
                    _statusBanner.value = outcome.message
                }
            )
        } else {
            val outcome = appLauncher.launchApp(app.id, query)
            viewModelScope.launch {
                repository.logActivity(currentUserId, "APP_LAUNCH", outcome.message, false, true)
            }
            _statusBanner.value = outcome.message
        }
    }

    fun toggleAppConnection(appId: String) {
        val current = _disconnectedAppIds.value
        val disconnecting = appId !in current
        _disconnectedAppIds.value = if (disconnecting) current + appId else current - appId
        viewModelScope.launch {
            repository.logActivity(
                currentUserId,
                if (disconnecting) "APP_DISCONNECTED" else "APP_CONNECTED",
                "${if (disconnecting) "Disconnected" else "Connected"} integration: $appId"
            )
        }
    }

    // Research Engine
    fun runResearch(queryOrUrl: String, deepResearch: Boolean) {
        val clean = queryOrUrl.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _researchState.value = UiState.Loading
            try {
                val isUrl = clean.startsWith("http://") || clean.startsWith("https://") ||
                    (clean.contains(".") && !clean.contains(" "))
                val sources: List<WebSearchResult>
                var pageText: String? = null

                if (isUrl) {
                    val (title, text) = webResearchClient.fetchUrlReadableText(clean)
                    val normalizedUrl = if (clean.startsWith("http")) clean else "https://$clean"
                    sources = listOf(WebSearchResult(title, normalizedUrl, text.take(240)))
                    pageText = text
                } else {
                    sources = webResearchClient.searchWebSources(clean)
                }

                val summary = aiService.synthesizeResearch(clean, deepResearch, sources, pageText)
                _researchState.value = UiState.Success(summary to sources)
                repository.logActivity(currentUserId, "WEB_RESEARCH", "Researched: $clean (${sources.size} sources)")
            } catch (e: TimeoutCancellationException) {
                _researchState.value = UiState.Error("Research timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Research failed", e)
                _researchState.value = UiState.Error(e.localizedMessage ?: "Research failed.")
            }
        }
    }

    fun saveResearchReport(title: String, query: String, summary: String, sources: List<String>) {
        viewModelScope.launch {
            repository.saveReport(currentUserId, "research", title, query, summary, sources, emptyList())
                .onSuccess { _statusBanner.value = "Research report saved to cloud." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save report." }
        }
    }

    // Coding Studio
    fun runCodingStudio(prompt: String, targetType: String, existingCode: String? = null) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _codingState.value = UiState.Loading
            try {
                val output = aiService.generateCodingProject(prompt, targetType, existingCode)
                _codingState.value = UiState.Success(output)
                repository.logActivity(currentUserId, "CODING_STUDIO", "Generated ${output.targetType} project: ${output.projectName}")
            } catch (e: TimeoutCancellationException) {
                _codingState.value = UiState.Error("Code generation timed out. Try a more focused prompt.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Coding Studio failed", e)
                _codingState.value = UiState.Error(e.localizedMessage ?: "Code generation failed.")
            }
        }
    }

    fun saveCodingProject(output: CodingStudioOutput) {
        viewModelScope.launch {
            repository.saveCodingProject(
                uid = currentUserId,
                name = output.projectName,
                targetType = output.targetType,
                summary = "${output.summary}\n\nArchitecture & DB:\n${output.architectureAndDb}".take(2000),
                filesSummary = output.fileTree.joinToString("\n"),
                primaryCode = output.primaryCode,
                language = output.language
            ).onSuccess {
                _statusBanner.value = "Saved '${output.projectName}' to Coding Studio."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save project."
            }
        }
    }

    fun deleteCodingProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(currentUserId, projectId)
        }
    }

    // Creative Studio
    fun generateCreativeImage(prompt: String, sourceBitmap: Bitmap? = null) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _creativeImageState.value = UiState.Loading
            try {
                val bmp = aiService.generateOrEditImage(prompt, sourceBitmap)
                _creativeImageState.value = UiState.Success(bmp)
                repository.logActivity(
                    currentUserId,
                    if (sourceBitmap != null) "IMAGE_EDIT" else "IMAGE_GEN",
                    "Creative Studio: ${prompt.take(120)}"
                )
            } catch (e: TimeoutCancellationException) {
                _creativeImageState.value = UiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Creative image failed", e)
                _creativeImageState.value = UiState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun analyzeSelectedPhoto(bitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _visionAnalysisState.value = UiState.Loading
            try {
                val analysis = aiService.analyzeImageMultimodal(bitmap, question)
                _visionAnalysisState.value = UiState.Success(analysis)
                repository.logActivity(currentUserId, "VISION_ANALYSIS", "Analyzed uploaded image")
            } catch (e: TimeoutCancellationException) {
                _visionAnalysisState.value = UiState.Error("Vision analysis timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Vision failed", e)
                _visionAnalysisState.value = UiState.Error(e.localizedMessage ?: "Vision analysis failed.")
            }
        }
    }

    // Universal Problem Solver
    fun solveAnyProblem(problemDescription: String) {
        if (problemDescription.isBlank()) return
        viewModelScope.launch {
            _problemSolverState.value = UiState.Loading
            try {
                val plan = aiService.solveAnyProblem(problemDescription)
                _problemSolverState.value = UiState.Success(plan)
                repository.logActivity(currentUserId, "PROBLEM_SOLVER", "Solved: ${plan.title}")
            } catch (e: TimeoutCancellationException) {
                _problemSolverState.value = UiState.Error("Problem solver timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Problem solver failed", e)
                _problemSolverState.value = UiState.Error(e.localizedMessage ?: "Problem solving failed.")
            }
        }
    }

    fun saveProblemSolverPlan(query: String, plan: ProblemSolverPlan) {
        viewModelScope.launch {
            val fullSummary = buildString {
                appendLine("Understanding:\n${plan.problemUnderstanding}\n")
                appendLine("Options:\n${plan.optionsComparison.joinToString("\n• ", "• ")}\n")
                appendLine("Blueprint (${plan.artifactType}):\n${plan.generatedBlueprint}\n")
                appendLine("Verification:\n${plan.verificationChecks.joinToString("\n• ", "• ")}\n")
                appendLine("Outcome:\n${plan.finalOutcome}")
            }
            repository.saveReport(
                uid = currentUserId,
                reportType = "problem_solver",
                title = plan.title,
                query = query,
                summary = fullSummary,
                sources = plan.recommendedTools,
                steps = plan.stepByStepPlan
            ).onSuccess {
                _statusBanner.value = "Solution blueprint saved."
            }
        }
    }

    // Productivity
    fun addProductivityItem(type: String, title: String, details: String, due: String, priority: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addProductivityItem(currentUserId, type, title, details, due, priority)
                .onSuccess { _statusBanner.value = "Added to Planner." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add item." }
        }
    }

    fun toggleProductivityCompleted(item: ProductivityItem) {
        viewModelScope.launch {
            repository.toggleProductivityCompleted(currentUserId, item.id, !item.completed)
        }
    }

    fun deleteProductivityItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteProductivityItem(currentUserId, itemId)
        }
    }

    // Automations
    fun createNaturalLanguageAutomation(ruleText: String) {
        if (ruleText.isBlank()) return
        viewModelScope.launch {
            try {
                val (name, trigger, action) = aiService.parseAutomationRule(ruleText)
                repository.addAutomation(currentUserId, name, trigger, action, ruleText, status = "pending_approval")
                    .onSuccess {
                        _statusBanner.value = "Workflow drafted. Review and approve it to activate."
                        repository.logActivity(currentUserId, "AUTOMATION_DRAFT", "Drafted automation: $name")
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.addAutomation(
                    currentUserId,
                    ruleText.take(36),
                    "Custom trigger",
                    ruleText,
                    ruleText,
                    status = "pending_approval"
                )
            }
        }
    }

    fun setAutomationStatus(automationId: String, status: String, runNow: Boolean = false) {
        viewModelScope.launch {
            repository.updateAutomationStatus(currentUserId, automationId, status, incrementRun = runNow)
            if (runNow) {
                repository.logActivity(currentUserId, "AUTOMATION_RUN", "Executed approved automation $automationId")
                _statusBanner.value = "Automation executed and logged."
            }
        }
    }

    fun deleteAutomation(automationId: String) {
        viewModelScope.launch {
            repository.deleteAutomation(currentUserId, automationId)
        }
    }

    // Skills
    private suspend fun seedDefaultSkillsInternal() {
        JarvisCatalog.builtInSkillTemplates.forEachIndexed { idx, seed ->
            repository.addSkill(
                uid = currentUserId,
                name = seed.name,
                category = seed.category,
                description = seed.description,
                systemPromptAddon = seed.promptAddon,
                active = idx < 3,
                builtin = true
            )
        }
    }

    fun toggleSkill(skill: CustomSkill) {
        viewModelScope.launch {
            repository.toggleSkillActive(currentUserId, skill.id, !skill.active)
        }
    }

    fun createCustomSkill(name: String, category: String, description: String, promptAddon: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addSkill(currentUserId, name, category, description, promptAddon, active = true, builtin = false)
                .onSuccess { _statusBanner.value = "Custom skill '$name' added and activated." }
        }
    }

    fun deleteSkill(skillId: String) {
        viewModelScope.launch {
            repository.deleteSkill(currentUserId, skillId)
        }
    }

    // Memories
    fun addMemory(fact: String, category: String) {
        if (fact.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(currentUserId, fact, category, pinned = true)
                .onSuccess { _statusBanner.value = "Memory saved." }
        }
    }

    fun toggleMemoryPin(memory: MemoryEntry) {
        viewModelScope.launch {
            repository.toggleMemoryPin(currentUserId, memory.id, !memory.pinned)
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(currentUserId, memoryId)
        }
    }

    // Settings, Preferences, Export & Wipe
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            settingsPrefs.setDarkTheme(enabled)
            repository.updateProfilePreferences(currentUserId, darkTheme = enabled)
        }
    }

    fun setSelectedModel(modelId: String) {
        viewModelScope.launch {
            settingsPrefs.setSelectedModel(modelId)
            repository.updateProfilePreferences(currentUserId, preferredModel = modelId)
        }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setAutoSpeak(enabled) }
    }

    fun setContinuousConversation(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setContinuousConversation(enabled) }
    }

    fun setVoiceLocale(localeTag: String) {
        viewModelScope.launch {
            settingsPrefs.setVoiceLocale(localeTag)
            repository.updateProfilePreferences(currentUserId, voiceName = localeTag)
        }
    }

    fun setConfirmSensitiveActions(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setConfirmSensitiveActions(enabled) }
    }

    fun saveCustomProvider(endpoint: String, model: String, apiKey: String) {
        viewModelScope.launch {
            settingsPrefs.updateCustomProvider(endpoint, model, apiKey)
            _statusBanner.value = "Custom provider settings saved locally in DataStore."
        }
    }

    fun exportAllData() {
        viewModelScope.launch {
            repository.exportUserDataAsJson(currentUserId)
                .onSuccess { json -> _exportedJson.value = json }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Export failed." }
        }
    }

    fun dismissExportPreview() {
        _exportedJson.value = null
    }

    fun wipeAllCloudData() {
        _pendingAction.value = PendingSensitiveAction(
            title = "Delete All JARVIS Cloud Data?",
            description = "This permanently deletes all conversations, memories, notes, automations, skills, coding projects, and reports from Firestore.",
            actionType = "DATA_WIPE",
            onConfirm = {
                viewModelScope.launch {
                    repository.deleteAllUserData(currentUserId)
                        .onSuccess {
                            _selectedConversationId.value = null
                            _statusBanner.value = "All cloud data erased."
                        }
                        .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
                }
            }
        )
    }

    fun deleteReport(reportId: String) {
        viewModelScope.launch { repository.deleteReport(currentUserId, reportId) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }
}
