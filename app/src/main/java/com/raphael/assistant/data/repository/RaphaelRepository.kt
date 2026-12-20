package com.raphael.assistant.data.repository

import android.content.Context
import android.net.Uri
import com.raphael.assistant.data.local.*
import com.raphael.assistant.data.model.*
import com.raphael.assistant.data.remote.RaphaelAiClient
import com.raphael.assistant.data.remote.WebSearchClient
import com.raphael.assistant.security.SecretStore
import com.raphael.assistant.workspace.FileWorkspace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class RaphaelRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = RaphaelDatabase.get(appContext)
    private val settings = SettingsStore(appContext)
    private val secrets = SecretStore(appContext)
    private val ai = RaphaelAiClient()
    private val web = WebSearchClient()
    private val files = FileWorkspace(appContext)

    // --- Settings / providers ---
    val providersFlow: Flow<List<ProviderConfig>> = settings.providersFlow
    val activeProviderIdFlow: Flow<String?> = settings.activeProviderIdFlow
    val voiceEnabledFlow = settings.voiceEnabledFlow
    val safeModeFlow = settings.safeModeFlow
    val autoReadFilesFlow = settings.autoReadFilesFlow
    val workspaceUriFlow = settings.workspaceUriFlow
    val systemPromptFlow = settings.systemPromptFlow

    suspend fun ensureDefaultProviders() {
        val current = settings.providersFlow.first()
        if (current.isEmpty()) {
            val defaults = ProviderPresets().presets
            settings.saveProviders(defaults)
            settings.setActiveProvider(defaults.first { it.isDefault }.id)
        }
    }

    suspend fun saveProviders(list: List<ProviderConfig>) = settings.saveProviders(list)
    suspend fun setActiveProvider(id: String) = settings.setActiveProvider(id)
    suspend fun setVoiceEnabled(v: Boolean) = settings.setVoiceEnabled(v)
    suspend fun setSafeMode(v: Boolean) = settings.setSafeMode(v)
    suspend fun setAutoReadFiles(v: Boolean) = settings.setAutoReadFiles(v)
    suspend fun setWorkspaceUri(uri: String?) = settings.setWorkspaceUri(uri)
    suspend fun setSystemPrompt(v: String) = settings.setSystemPrompt(v)

    fun setApiKey(alias: String, value: String) = secrets.setSecret(alias, value)
    fun getApiKey(alias: String): String? = secrets.getSecret(alias)
    fun hasApiKey(alias: String): Boolean = secrets.hasSecret(alias)
    fun maskedApiKey(alias: String): String = secrets.masked(alias)
    fun removeApiKey(alias: String) = secrets.removeSecret(alias)

    fun activeProviderFlow(): Flow<ProviderConfig?> = combine(providersFlow, activeProviderIdFlow) { list, activeId ->
        list.firstOrNull { it.id == activeId } ?: list.firstOrNull { it.isDefault } ?: list.firstOrNull()
    }

    suspend fun getActiveProvider(): ProviderConfig? {
        val list = providersFlow.first()
        val activeId = activeProviderIdFlow.first()
        return list.firstOrNull { it.id == activeId } ?: list.firstOrNull { it.isDefault } ?: list.firstOrNull()
    }

    // --- Chat / AI ---
    val messagesFlow: Flow<List<ChatMessage>> = db.messages().observeAll().map { list ->
        list.map { ChatMessage(id = it.id, role = Role.valueOf(it.role), content = it.content, timestamp = it.timestamp, isError = it.isError) }
    }

    suspend fun persistMessage(msg: ChatMessage) {
        db.messages().upsert(MessageEntity(msg.id, msg.role.name, msg.content, msg.timestamp, msg.isError))
    }

    suspend fun clearMessages() = db.messages().clear()

    suspend fun sendChat(history: List<ChatMessage>, userText: String): Result<String> {
        val provider = getActiveProvider() ?: return Result.failure(IllegalStateException("No provider configured"))
        val key = getApiKey(provider.apiKeyAlias).orEmpty()
        if (provider.baseUrl.contains("openai.com") && key.isBlank()) {
            return Result.failure(IllegalStateException("API key is not set for ${provider.name}"))
        }
        val system = systemPromptFlow.first()
        val wire = buildList {
            add(WireMessage("system", system))
            history.takeLast(20).forEach { add(WireMessage(it.role.toWire(), it.content)) }
            add(WireMessage("user", userText))
        }
        return ai.complete(provider, key, wire)
    }

    fun streamChat(history: List<ChatMessage>, userText: String, systemPrompt: String, provider: ProviderConfig, key: String) =
        ai.stream(
            provider, key, buildList {
                add(WireMessage("system", systemPrompt))
                history.takeLast(20).forEach { add(WireMessage(it.role.toWire(), it.content)) }
                add(WireMessage("user", userText))
            }
        )

    // --- Tasks ---
    val tasksFlow: Flow<List<TaskItem>> = db.tasks().observeAll().map { list ->
        list.map { TaskItem(it.id, it.title, it.details, TaskStatus.valueOf(it.status), it.createdAt, it.updatedAt) }
    }

    suspend fun upsertTask(task: TaskItem) {
        db.tasks().upsert(TaskEntity(task.id, task.title, task.details, task.status.name, task.createdAt, System.currentTimeMillis()))
    }
    suspend fun setTaskStatus(id: Long, status: TaskStatus) = db.tasks().updateStatus(id, status.name)
    suspend fun deleteTask(task: TaskItem) = db.tasks().delete(TaskEntity(task.id, task.title, task.details, task.status.name, task.createdAt, task.updatedAt))
    suspend fun clearDoneTasks() = db.tasks().clearDone()

    // --- Activity ---
    val activityFlow: Flow<List<ActivityEvent>> = db.activity().observeRecent().map { list ->
        list.map { ActivityEvent(it.id, ActivityKind.valueOf(it.kind), it.title, it.detail, it.time) }
    }

    suspend fun log(kind: ActivityKind, title: String, detail: String = "") {
        db.activity().insert(ActivityEntity(kind = kind.name, title = title, detail = detail.take(1000)))
    }
    suspend fun clearActivity() = db.activity().clear()

    // --- Files / workspace ---
    fun persistWorkspacePermission(uri: Uri) = files.persistPermission(uri)
    suspend fun listWorkspace(uri: Uri) = files.listChildren(uri)
    suspend fun readFile(uri: Uri) = files.readText(uri)
    suspend fun writeFile(treeUri: Uri, name: String, mime: String, content: String) = files.writeText(treeUri, name, mime, content)
    suspend fun overwriteFile(uri: Uri, content: String) = files.overwriteText(uri, content)
    suspend fun deleteFile(uri: Uri) = files.delete(uri)

    // --- Web research ---
    suspend fun searchWeb(query: String) = web.search(query)

    private fun Role.toWire() = when (this) {
        Role.USER -> "user"
        Role.ASSISTANT -> "assistant"
        Role.SYSTEM -> "system"
        Role.TOOL -> "tool"
    }
}
