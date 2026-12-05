package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ActivityLog
import com.example.data.model.AutomationWorkflow
import com.example.data.model.ChatMessage
import com.example.data.model.CodingProject
import com.example.data.model.ConversationThread
import com.example.data.model.CustomSkill
import com.example.data.model.MemoryEntry
import com.example.data.model.ProductivityItem
import com.example.data.model.ResearchReport
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class JarvisFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing JARVIS data.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        uid: String,
        collectionName: String,
        clazz: Class<T>,
        orderByField: String = "updatedAt"
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$collectionName"
        db.collection("users").document(uid).collection(collectionName)
            .orderBy(orderByField, Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun ensureUserProfile(uid: String, displayName: String, email: String?): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Authenticated user mismatch." }
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Commander" }.take(100),
                    "email" to email?.take(160),
                    "preferredModel" to "gemini-4-hydrogen",
                    "voiceName" to "en-US",
                    "darkTheme" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        userDoc(uid).snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun updateProfilePreferences(
        uid: String,
        preferredModel: String? = null,
        darkTheme: Boolean? = null,
        voiceName: String? = null
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            preferredModel?.let { updates["preferredModel"] = it.take(80) }
            darkTheme?.let { updates["darkTheme"] = it }
            voiceName?.let { updates["voiceName"] = it.take(60) }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Conversations & Messages
    fun observeConversations(uid: String): Flow<List<ConversationThread>> =
        observeSubcollection(uid, "conversations", ConversationThread::class.java)

    fun observeMessages(uid: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$uid/conversations/$conversationId/messages"
        userDoc(uid).collection("conversations").document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun createConversation(uid: String, title: String, modelUsed: String): Result<String> {
        val path = "users/$uid/conversations"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val docRef = userDoc(uid).collection("conversations").document()
            val payload = mapOf(
                "userId" to uid,
                "title" to title.ifBlank { "JARVIS Session" }.take(160),
                "lastMessagePreview" to "Session initialized",
                "modelUsed" to modelUsed.ifBlank { "gemini-4-hydrogen" }.take(80),
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addChatMessage(
        uid: String,
        conversationId: String,
        role: String,
        content: String,
        modelUsed: String,
        citations: List<String> = emptyList(),
        actionLabel: String? = null
    ): Result<Unit> {
        val msgPath = "users/$uid/conversations/$conversationId/messages"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            val safeRole = if (role in listOf("user", "assistant", "system")) role else "user"
            val msgPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to safeRole,
                "content" to content.ifBlank { " " }.take(50000),
                "modelUsed" to modelUsed.take(80),
                "citations" to citations.take(20),
                "actionLabel" to actionLabel?.take(120),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            msgRef.set(msgPayload).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to content.replace("\n", " ").take(280),
                    "modelUsed" to modelUsed.ifBlank { "gemini-4-hydrogen" }.take(80),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(uid: String, conversationId: String): Result<Unit> {
        val path = "users/$uid/conversations/$conversationId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val convRef = userDoc(uid).collection("conversations").document(conversationId)
            val msgs = convRef.collection("messages").get().await()
            for (doc in msgs.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Memories
    fun observeMemories(uid: String): Flow<List<MemoryEntry>> =
        observeSubcollection(uid, "memories", MemoryEntry::class.java)

    suspend fun addMemory(uid: String, fact: String, category: String, pinned: Boolean = false): Result<Unit> {
        val path = "users/$uid/memories"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val ref = userDoc(uid).collection("memories").document()
            val payload = mapOf(
                "userId" to uid,
                "fact" to fact.trim().take(1000),
                "category" to category.ifBlank { "General" }.take(60),
                "pinned" to pinned,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryPin(uid: String, memoryId: String, pinned: Boolean): Result<Unit> {
        val path = "users/$uid/memories/$memoryId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("memories").document(memoryId)
                .update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(uid: String, memoryId: String): Result<Unit> {
        val path = "users/$uid/memories/$memoryId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("memories").document(memoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Productivity
    fun observeProductivity(uid: String): Flow<List<ProductivityItem>> =
        observeSubcollection(uid, "productivity", ProductivityItem::class.java)

    suspend fun addProductivityItem(
        uid: String,
        itemType: String,
        title: String,
        details: String,
        dueLabel: String = "",
        priority: String = "medium"
    ): Result<Unit> {
        val path = "users/$uid/productivity"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val safeType = if (itemType in listOf("task", "note", "reminder", "event", "email_draft")) itemType else "task"
            val safePriority = if (priority in listOf("low", "medium", "high")) priority else "medium"
            val ref = userDoc(uid).collection("productivity").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "itemType" to safeType,
                    "title" to title.trim().ifBlank { "Untitled" }.take(200),
                    "details" to details.take(20000),
                    "completed" to false,
                    "dueLabel" to dueLabel.take(100),
                    "priority" to safePriority,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleProductivityCompleted(uid: String, itemId: String, completed: Boolean): Result<Unit> {
        val path = "users/$uid/productivity/$itemId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("productivity").document(itemId)
                .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProductivityItem(uid: String, itemId: String): Result<Unit> {
        val path = "users/$uid/productivity/$itemId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("productivity").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Automations
    fun observeAutomations(uid: String): Flow<List<AutomationWorkflow>> =
        observeSubcollection(uid, "automations", AutomationWorkflow::class.java)

    suspend fun addAutomation(
        uid: String,
        name: String,
        triggerDescription: String,
        actionSummary: String,
        naturalLanguageRule: String,
        status: String = "pending_approval"
    ): Result<Unit> {
        val path = "users/$uid/automations"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val safeStatus = if (status in listOf("pending_approval", "active", "paused")) status else "pending_approval"
            val ref = userDoc(uid).collection("automations").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { "Custom Workflow" }.take(120),
                    "triggerDescription" to triggerDescription.ifBlank { "Manual or scheduled" }.take(500),
                    "actionSummary" to actionSummary.ifBlank { naturalLanguageRule }.take(1000),
                    "naturalLanguageRule" to naturalLanguageRule.take(1000),
                    "status" to safeStatus,
                    "runCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAutomationStatus(uid: String, automationId: String, status: String, incrementRun: Boolean = false): Result<Unit> {
        val path = "users/$uid/automations/$automationId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val safeStatus = if (status in listOf("pending_approval", "active", "paused")) status else "paused"
            val updates = mutableMapOf<String, Any>(
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (incrementRun) {
                updates["runCount"] = FieldValue.increment(1L)
            }
            userDoc(uid).collection("automations").document(automationId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAutomation(uid: String, automationId: String): Result<Unit> {
        val path = "users/$uid/automations/$automationId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("automations").document(automationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Skills
    fun observeSkills(uid: String): Flow<List<CustomSkill>> =
        observeSubcollection(uid, "skills", CustomSkill::class.java)

    suspend fun addSkill(
        uid: String,
        name: String,
        category: String,
        description: String,
        systemPromptAddon: String,
        active: Boolean = true,
        builtin: Boolean = false
    ): Result<Unit> {
        val path = "users/$uid/skills"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val ref = userDoc(uid).collection("skills").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { "Custom Skill" }.take(100),
                    "category" to category.ifBlank { "Custom" }.take(80),
                    "description" to description.ifBlank { name }.take(1000),
                    "systemPromptAddon" to systemPromptAddon.take(4000),
                    "active" to active,
                    "builtin" to builtin,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSkillActive(uid: String, skillId: String, active: Boolean): Result<Unit> {
        val path = "users/$uid/skills/$skillId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("skills").document(skillId)
                .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSkill(uid: String, skillId: String): Result<Unit> {
        val path = "users/$uid/skills/$skillId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("skills").document(skillId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Coding Projects
    fun observeProjects(uid: String): Flow<List<CodingProject>> =
        observeSubcollection(uid, "projects", CodingProject::class.java)

    suspend fun saveCodingProject(
        uid: String,
        name: String,
        targetType: String,
        summary: String,
        filesSummary: String,
        primaryCode: String,
        language: String
    ): Result<Unit> {
        val path = "users/$uid/projects"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val safeTarget = if (targetType in listOf("web", "android", "python", "kotlin", "script")) targetType else "web"
            val ref = userDoc(uid).collection("projects").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { "JARVIS Project" }.take(120),
                    "targetType" to safeTarget,
                    "summary" to summary.ifBlank { "Generated project" }.take(2000),
                    "filesSummary" to filesSummary.take(50000),
                    "primaryCode" to primaryCode.take(100000),
                    "language" to language.ifBlank { "Kotlin" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(uid: String, projectId: String): Result<Unit> {
        val path = "users/$uid/projects/$projectId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("projects").document(projectId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Research & Problem Solver Reports
    fun observeReports(uid: String): Flow<List<ResearchReport>> =
        observeSubcollection(uid, "reports", ResearchReport::class.java)

    suspend fun saveReport(
        uid: String,
        reportType: String,
        title: String,
        query: String,
        summary: String,
        sources: List<String>,
        steps: List<String>
    ): Result<Unit> {
        val path = "users/$uid/reports"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val safeType = if (reportType in listOf("research", "problem_solver")) reportType else "research"
            val ref = userDoc(uid).collection("reports").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reportType" to safeType,
                    "title" to title.trim().ifBlank { "JARVIS Report" }.take(200),
                    "query" to query.ifBlank { title }.take(2000),
                    "summary" to summary.ifBlank { "Report generated" }.take(50000),
                    "sources" to sources.take(25),
                    "steps" to steps.take(25),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(uid: String, reportId: String): Result<Unit> {
        val path = "users/$uid/reports/$reportId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            userDoc(uid).collection("reports").document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // Activity Logs
    fun observeActivityLogs(uid: String): Flow<List<ActivityLog>> =
        observeSubcollection(uid, "activity", ActivityLog::class.java, orderByField = "createdAt")

    suspend fun logActivity(
        uid: String,
        actionType: String,
        description: String,
        confirmationRequired: Boolean = false,
        approved: Boolean = true
    ): Result<Unit> {
        val path = "users/$uid/activity"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val ref = userDoc(uid).collection("activity").document()
            ref.set(
                mapOf(
                    "userId" to uid,
                    "actionType" to actionType.ifBlank { "SYSTEM" }.take(80),
                    "description" to description.ifBlank { "Action executed" }.take(500),
                    "confirmationRequired" to confirmationRequired,
                    "approved" to approved,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // Security & Trust: Export all user data as JSON and clear user data
    suspend fun exportUserDataAsJson(uid: String): Result<String> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val root = JSONObject()
            root.put("exportedAt", java.util.Date().toString())
            root.put("userId", uid)

            val collections = listOf("memories", "productivity", "automations", "skills", "projects", "reports", "activity", "conversations")
            for (col in collections) {
                val snap = userDoc(uid).collection(col).get().await()
                val arr = JSONArray()
                snap.documents.forEach { doc ->
                    val obj = JSONObject()
                    obj.put("id", doc.id)
                    doc.data?.forEach { (k, v) -> obj.put(k, v?.toString() ?: "") }
                    arr.put(obj)
                }
                root.put(col, arr)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(uid: String): Result<Unit> {
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid)
            val convSnap = userDoc(uid).collection("conversations").get().await()
            for (conv in convSnap.documents) {
                val msgs = conv.reference.collection("messages").get().await()
                for (m in msgs.documents) m.reference.delete().await()
                conv.reference.delete().await()
            }
            val collections = listOf("memories", "productivity", "automations", "skills", "projects", "reports", "activity")
            for (col in collections) {
                val snap = userDoc(uid).collection(col).get().await()
                for (doc in snap.documents) doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
