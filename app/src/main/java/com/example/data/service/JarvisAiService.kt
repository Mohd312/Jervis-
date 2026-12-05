package com.example.data.service

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.CodingStudioOutput
import com.example.data.model.ProblemSolverPlan
import com.example.data.model.WebSearchResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val AI_TAG = "JarvisAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class JarvisAiService {
    private val customHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPrompt?.let { content { text(it) } }
    )

    private val defaultPrimaryModel by lazy {
        buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val defaultFallbackModel by lazy {
        buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val problemSolverSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Concise title for the solution plan"),
            "problemUnderstanding" to Schema.string("Clear restatement of root problem, constraints, and goals"),
            "clarifyingQuestions" to Schema.array(Schema.string(), "2-4 high-leverage clarifying questions"),
            "optionsComparison" to Schema.array(Schema.string(), "2-3 viable approaches comparing pros, cons, and effort"),
            "stepByStepPlan" to Schema.array(Schema.string(), "Ordered actionable execution steps"),
            "recommendedTools" to Schema.array(Schema.string(), "Tools, Android apps, or APIs to connect"),
            "artifactType" to Schema.string("Type of artifact generated: App, Website, Document, Workflow, or Strategy"),
            "generatedBlueprint" to Schema.string("Concrete generated code, wireframe, template, or document draft"),
            "verificationChecks" to Schema.array(Schema.string(), "How to test and validate the solution"),
            "finalOutcome" to Schema.string("Expected measurable result once executed")
        )
    )

    private fun structuredConfig(schema: Schema, level: ThinkingLevel, maxTokens: Int = 4096) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySolverModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(problemSolverSchema, ThinkingLevel.LOW, 8192)
        )
    }

    private val fallbackSolverModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(problemSolverSchema, ThinkingLevel.MINIMAL, 8192)
        )
    }

    private val codingSchema = Schema.obj(
        properties = mapOf(
            "projectName" to Schema.string("Short project name"),
            "targetType" to Schema.enumeration(listOf("web", "android", "python", "kotlin", "script"), "Target platform"),
            "language" to Schema.string("Primary language e.g. HTML/CSS/JS, Kotlin, Python"),
            "summary" to Schema.string("Concise overview of architecture and problem solved"),
            "architectureAndDb" to Schema.string("Database structure, API routes, and state management"),
            "fileTree" to Schema.array(Schema.string(), "List of project folders and files"),
            "primaryCode" to Schema.string("Complete runnable primary source file (for web, a single self-contained HTML+CSS+JS page)"),
            "testAndPublishGuide" to Schema.string("How to preview, test, build APK/web bundle, and publish")
        )
    )

    private val primaryCodingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(codingSchema, ThinkingLevel.LOW, 8192)
        )
    }

    private val fallbackCodingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(codingSchema, ThinkingLevel.MINIMAL, 8192)
        )
    }

    private val automationSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string("Short automation name"),
            "triggerDescription" to Schema.string("When or what triggers this workflow"),
            "actionSummary" to Schema.string("Step-by-step action JARVIS performs after approval")
        )
    )

    private val primaryAutomationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(automationSchema, ThinkingLevel.LOW, 2048)
        )
    }

    private val fallbackAutomationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(automationSchema, ThinkingLevel.MINIMAL, 2048)
        )
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = defaultPrimaryModel,
        fallback: GenerativeModel = defaultFallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun selectModelForId(modelId: String, systemPrompt: String): Pair<GenerativeModel, GenerativeModel> {
        return when (modelId) {
            "gemini-3.5-flash-lite" -> buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt) to
                buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
            "gemini-3.8-flash" -> buildTextModel("gemini-3.8-flash", ThinkingLevel.LOW, systemPrompt) to
                buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
            "gemini-4-argon" -> buildTextModel("gemini-4-argon", ThinkingLevel.LOW, systemPrompt) to
                buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
            else -> buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt) to
                buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        }
    }

    fun streamChatReply(
        modelId: String,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
        attachedImage: Bitmap? = null,
        customEndpoint: String = "",
        customModel: String = "",
        customApiKey: String = ""
    ): Flow<String> = flow {
        if (modelId == "custom-openai-compatible") {
            val reply = callCustomOpenAiCompatible(
                endpoint = customEndpoint,
                model = customModel,
                apiKey = customApiKey,
                systemPrompt = systemPrompt,
                history = history,
                userMessage = userMessage
            )
            emit(reply)
            return@flow
        }

        val (primary, fallback) = selectModelForId(modelId, systemPrompt)
        val chatHistory: List<Content> = history.takeLast(14).map { (role, text) ->
            val mappedRole = if (role == "assistant" || role == "model") "model" else "user"
            content(mappedRole) { text(text) }
        }
        val userContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(userMessage)
        }

        val buffer = StringBuilder()
        var succeeded = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primary.startChat(history = chatHistory)
                chat.sendMessageStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(buffer.toString())
                    }
                }
            }
            succeeded = true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Chat stream primary timeout; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Chat stream transient failure; falling back", e)
        }

        if (!succeeded) {
            buffer.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallback.startChat(history = chatHistory)
                chat.sendMessageStream(userContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(buffer.toString())
                    }
                }
            }
        }
    }

    suspend fun synthesizeResearch(
        query: String,
        deepResearch: Boolean,
        sources: List<WebSearchResult>,
        fetchedPageText: String? = null
    ): String {
        val sourcesBlock = if (sources.isEmpty()) {
            "No live web snippets returned; rely on verified knowledge and clearly mark any uncertainties."
        } else {
            sources.mapIndexed { idx, s ->
                "[${idx + 1}] ${s.title} (${s.url})\nSnippet: ${s.snippet}"
            }.joinToString("\n\n")
        }

        val depthInstruction = if (deepResearch) {
            "Provide an exhaustive, multi-angle Deep Research briefing: Executive Summary, Key Findings with inline source citations [1], [2], Cross-Source Comparison & Trade-offs, Open Questions / Caveats, and Actionable Recommendations."
        } else {
            "Provide a crisp, direct Quick Research answer with key takeaways and inline source citations [1], [2]. Note if any details may require checking latest official updates."
        }

        val prompt = buildString {
            appendLine("You are JARVIS Research Engine (Perplexity + Grok style).")
            appendLine(depthInstruction)
            appendLine("\nQuery: $query")
            appendLine("\nRetrieved Web Sources:\n$sourcesBlock")
            if (!fetchedPageText.isNullOrBlank()) {
                appendLine("\nExtracted Page Content:\n${fetchedPageText.take(8000)}")
            }
        }

        val response = runWithFallback { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        return response.ifBlank { throw IllegalStateException("Research model returned an empty response.") }
    }

    suspend fun solveAnyProblem(problemDescription: String): ProblemSolverPlan {
        val prompt = """
            You are JARVIS Universal Problem Solver.
            Analyze the user's real-world or technical problem and produce a complete, practical solution:
            1. Understand root problem & constraints.
            2. Identify 2-4 clarifying questions.
            3. Compare 2-3 options with trade-offs.
            4. Create a concrete step-by-step plan.
            5. Recommend connected tools/apps.
            6. Generate a ready-to-use artifact blueprint (code, schema, template, or schedule).
            7. List verification/testing steps and expected final outcome.
            Problem: $problemDescription
        """.trimIndent()

        val jsonStr = runWithFallback(primarySolverModel, fallbackSolverModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Problem solver returned empty response.")
        val json = JSONObject(jsonStr)
        return ProblemSolverPlan(
            title = json.optString("title", "Solution Blueprint"),
            problemUnderstanding = json.optString("problemUnderstanding"),
            clarifyingQuestions = json.optJSONArray("clarifyingQuestions").toStringList(),
            optionsComparison = json.optJSONArray("optionsComparison").toStringList(),
            stepByStepPlan = json.optJSONArray("stepByStepPlan").toStringList(),
            recommendedTools = json.optJSONArray("recommendedTools").toStringList(),
            artifactType = json.optString("artifactType", "Action Plan"),
            generatedBlueprint = json.optString("generatedBlueprint"),
            verificationChecks = json.optJSONArray("verificationChecks").toStringList(),
            finalOutcome = json.optString("finalOutcome")
        )
    }

    suspend fun generateCodingProject(
        promptText: String,
        targetType: String,
        existingCode: String? = null
    ): CodingStudioOutput {
        val modeNote = if (!existingCode.isNullOrBlank()) {
            "Debug, fix, explain, and improve the existing code below based on the user's request.\nExisting code:\n$existingCode"
        } else {
            "Design and generate a complete, production-structured $targetType solution from scratch. If targetType is 'web', primaryCode MUST be a complete self-contained HTML5 document with embedded CSS and JS ready for live WebView preview."
        }
        val prompt = """
            You are JARVIS Coding Studio (Claude-level software engineering).
            Target type: $targetType
            Request: $promptText
            $modeNote
        """.trimIndent()

        val jsonStr = runWithFallback(primaryCodingModel, fallbackCodingModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (jsonStr.isBlank()) throw IllegalStateException("Coding Studio returned empty response.")
        val json = JSONObject(jsonStr)
        return CodingStudioOutput(
            projectName = json.optString("projectName", "JARVIS Project"),
            targetType = json.optString("targetType", targetType),
            language = json.optString("language", "Kotlin"),
            summary = json.optString("summary"),
            architectureAndDb = json.optString("architectureAndDb"),
            fileTree = json.optJSONArray("fileTree").toStringList(),
            primaryCode = json.optString("primaryCode"),
            testAndPublishGuide = json.optString("testAndPublishGuide")
        )
    }

    suspend fun parseAutomationRule(naturalLanguageRule: String): Triple<String, String, String> {
        val prompt = """
            Parse this natural-language JARVIS automation request into a clear workflow name, trigger condition, and concrete safe action summary.
            Request: "$naturalLanguageRule"
        """.trimIndent()

        val jsonStr = runWithFallback(primaryAutomationModel, fallbackAutomationModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val json = JSONObject(jsonStr)
        return Triple(
            json.optString("name", "JARVIS Automation"),
            json.optString("triggerDescription", "Scheduled trigger"),
            json.optString("actionSummary", naturalLanguageRule)
        )
    }

    suspend fun generateOrEditImage(promptText: String, sourceBitmap: Bitmap? = null): Bitmap {
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (sourceBitmap != null) {
                imageModel.generateContent(
                    content {
                        image(sourceBitmap)
                        text(promptText)
                    }
                )
            } else {
                imageModel.generateContent(promptText)
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image
                ?: throw IllegalStateException("No image was returned by Gemini Nano Banana 2.1. Ensure Firebase Blaze billing is active for image generation.")
        }
    }

    suspend fun analyzeImageMultimodal(bitmap: Bitmap, question: String): String {
        val prompt = content {
            image(bitmap)
            text(question.ifBlank { "Analyze this image in detail, extract any visible text, and describe key elements." })
        }
        val text = runWithFallback { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        return text.ifBlank { throw IllegalStateException("Vision model returned empty output.") }
    }

    private suspend fun callCustomOpenAiCompatible(
        endpoint: String,
        model: String,
        apiKey: String,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String
    ): String = withContext(Dispatchers.IO) {
        require(endpoint.isNotBlank() && apiKey.isNotBlank()) {
            "Custom API Provider selected, but Endpoint URL or API Key is missing. Configure it in Trust & Config."
        }
        val url = if (endpoint.endsWith("/chat/completions")) endpoint else "${endpoint.trimEnd('/')}/chat/completions"
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.takeLast(10).forEach { (r, c) ->
                put(JSONObject().put("role", if (r == "assistant") "assistant" else "user").put("content", c))
            }
            put(JSONObject().put("role", "user").put("content", userMessage))
        }
        val bodyJson = JSONObject().apply {
            put("model", model.ifBlank { "gpt-4o-mini" })
            put("messages", messages)
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        customHttpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Custom provider HTTP ${resp.code}: ${raw.take(200)}")
            }
            val parsed = JSONObject(raw)
            parsed.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
    }
}
