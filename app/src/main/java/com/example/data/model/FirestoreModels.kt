package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val email: String? = null,
    val preferredModel: String = "gemini-4-hydrogen",
    val voiceName: String = "en-US",
    val darkTheme: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Briefing",
    val lastMessagePreview: String = "",
    val modelUsed: String = "gemini-4-hydrogen",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val modelUsed: String = "",
    val citations: List<String> = emptyList(),
    val actionLabel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fact: String = "",
    val category: String = "Preference",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductivityItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "task",
    val title: String = "",
    val details: String = "",
    val completed: Boolean = false,
    val dueLabel: String = "",
    val priority: String = "medium",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutomationWorkflow(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val triggerDescription: String = "",
    val actionSummary: String = "",
    val naturalLanguageRule: String = "",
    val status: String = "pending_approval",
    val runCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomSkill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Programming",
    val description: String = "",
    val systemPromptAddon: String = "",
    val active: Boolean = false,
    val builtin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CodingProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetType: String = "web",
    val summary: String = "",
    val filesSummary: String = "",
    val primaryCode: String = "",
    val language: String = "HTML/JS",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResearchReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportType: String = "research",
    val title: String = "",
    val query: String = "",
    val summary: String = "",
    val sources: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actionType: String = "",
    val description: String = "",
    val confirmationRequired: Boolean = false,
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)
