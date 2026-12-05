package com.example.data.model

import android.graphics.Bitmap

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class JarvisSection(val route: String, val label: String) {
    COMMAND_HUB("command_hub", "JARVIS"),
    RESEARCH("research", "Research"),
    CODING_STUDIO("coding_studio", "Code Studio"),
    CREATIVE_STUDIO("creative_studio", "Creative"),
    PROBLEM_SOLVER("problem_solver", "Solve Any"),
    PRODUCTIVITY("productivity", "Planner"),
    AUTOMATIONS("automations", "Automate"),
    SKILLS("skills", "Skills"),
    CONNECT_APPS("connect_apps", "Apps"),
    SECURITY_SETTINGS("security_settings", "Trust & Config")
}

data class AiModelOption(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val requiresCustomKey: Boolean = false
)

object JarvisCatalog {
    val models = listOf(
        AiModelOption(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            badge = "DEFAULT",
            description = "Fast flagship intelligence for coding, multimodal vision, and reasoning."
        ),
        AiModelOption(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            badge = "ULTRA FAST",
            description = "Sub-second responses for rapid voice commands and quick notes."
        ),
        AiModelOption(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            badge = "BALANCED",
            description = "Versatile general-purpose synthesis and structured research."
        ),
        AiModelOption(
            id = "gemini-4-argon",
            displayName = "Gemini 4 Argon",
            badge = "DEEP REASONING",
            description = "Maximum reasoning capacity for complex engineering and math (Blaze plan)."
        ),
        AiModelOption(
            id = "custom-openai-compatible",
            displayName = "Custom API Provider",
            badge = "BYO KEY",
            description = "Connect an OpenAI-compatible or custom endpoint configured in Settings.",
            requiresCustomKey = true
        )
    )

    val builtInSkillTemplates = listOf(
        SkillSeed("Programming", "Programming", "Clean code generation, architecture, and debugging across Python, Kotlin, JS, and Java.", "Act as a senior staff software engineer writing clean, well-tested code."),
        SkillSeed("Website Development", "Website Development", "Responsive HTML/CSS/JS, React, and Tailwind full-stack web creation.", "Design responsive, accessible modern web applications with complete runnable code."),
        SkillSeed("App Development", "App Development", "Android Jetpack Compose, MVVM, Material 3, and mobile database architecture.", "Design production-ready Android Jetpack Compose architectures."),
        SkillSeed("Trading Education", "Trading Education", "Educational market structure analysis, risk ratios, and chart literacy (educational only, no trade execution).", "Provide strictly educational financial market concepts and risk management frameworks. Never execute or recommend live financial transactions."),
        SkillSeed("Financial Literacy", "Financial Literacy", "Budgeting, compound growth, debt strategy, and personal cashflow modeling.", "Explain personal finance concepts clearly with transparent assumptions."),
        SkillSeed("Animation", "Animation", "Motion choreography, keyframe planning, CSS/Compose springs, and storyboarding.", "Assist with motion timing curves, keyframes, and animation pipelines."),
        SkillSeed("Drawing", "Drawing", "Composition, perspective, anatomy proportions, and digital illustration prompts.", "Guide artistic composition, lighting, perspective, and linework."),
        SkillSeed("Graphic Design", "Graphic Design", "Brand identity, typography pairing, poster hierarchy, and color systems.", "Apply Swiss grid precision, strong typographic hierarchy, and cohesive color palettes."),
        SkillSeed("Photography", "Photography", "Exposure triangle, framing, lighting setups, and photo editing guidance.", "Offer practical camera, lighting, and color-grading direction."),
        SkillSeed("Video Editing", "Video Editing", "Pacing, cut rhythm, B-roll structure, audio mixing, and script timing.", "Structure compelling video edits, shot lists, and narrative pacing."),
        SkillSeed("Music Production", "Music Production", "Chord progressions, arrangement, synth layering, and mixing fundamentals.", "Help compose chord structures, tempo maps, and sound design ideas."),
        SkillSeed("Writing", "Writing", "Executive briefs, essays, storytelling, speeches, and technical documentation.", "Write crisp, clear, well-structured prose tailored to the audience."),
        SkillSeed("Translation", "Translation", "Nuanced multilingual translation preserving tone, idioms, and context.", "Translate accurately across languages while noting cultural nuances."),
        SkillSeed("Mathematics", "Mathematics", "Step-by-step algebra, calculus, linear algebra, probability, and verification.", "Show rigorous step-by-step mathematical derivations and verify final answers."),
        SkillSeed("Science", "Science", "Physics, chemistry, biology, and empirical methodology explanations.", "Explain scientific principles accurately with clear real-world analogies."),
        SkillSeed("Education", "Education", "Adaptive tutoring, Socratic quizzes, flashcards, and study roadmaps.", "Teach through clear intuition checks, examples, and active recall exercises."),
        SkillSeed("Business Planning", "Business Planning", "Lean canvas, unit economics, go-to-market strategy, and pitch structure.", "Structure actionable business models with clear risks and milestones."),
        SkillSeed("Marketing", "Marketing", "Positioning, messaging, launch campaigns, and ethical growth loops.", "Craft high-clarity positioning and audience-focused messaging."),
        SkillSeed("Research", "Research", "Cross-source synthesis, source verification, and executive briefings.", "Compare multiple perspectives, highlight evidence quality, and cite sources."),
        SkillSeed("Productivity", "Productivity", "Time-blocking, prioritization matrices, meeting summaries, and workflow design.", "Convert chaotic inputs into clear prioritized action plans.")
    )
}

data class SkillSeed(
    val name: String,
    val category: String,
    val description: String,
    val promptAddon: String
)

enum class AppCategory(val label: String) {
    ENTERTAINMENT("Entertainment"),
    PRODUCTIVITY("Productivity"),
    COMMUNICATION("Communication"),
    DEVICE("Device & Utilities")
}

data class ConnectedAppInfo(
    val id: String,
    val name: String,
    val category: AppCategory,
    val packageName: String?,
    val description: String,
    val permissionsNote: String,
    val availableActions: List<String>,
    val sensitiveConfirmation: Boolean = false,
    val fallbackUrl: String? = null
)

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

data class ProblemSolverPlan(
    val title: String,
    val problemUnderstanding: String,
    val clarifyingQuestions: List<String>,
    val optionsComparison: List<String>,
    val stepByStepPlan: List<String>,
    val recommendedTools: List<String>,
    val artifactType: String,
    val generatedBlueprint: String,
    val verificationChecks: List<String>,
    val finalOutcome: String
)

data class CodingStudioOutput(
    val projectName: String,
    val targetType: String,
    val language: String,
    val summary: String,
    val architectureAndDb: String,
    val fileTree: List<String>,
    val primaryCode: String,
    val testAndPublishGuide: String
)

data class WebSearchResult(
    val title: String,
    val url: String,
    val snippet: String
)

data class PendingSensitiveAction(
    val title: String,
    val description: String,
    val actionType: String,
    val onConfirm: () -> Unit
)

data class ImageStudioResult(
    val bitmap: Bitmap,
    val promptUsed: String
)
