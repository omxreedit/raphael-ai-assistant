package com.raphael.assistant.data.model

import java.util.UUID

enum class Role { USER, ASSISTANT, SYSTEM, TOOL }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: Role,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

enum class TaskStatus { TODO, IN_PROGRESS, DONE }

data class TaskItem(
    val id: Long = 0,
    val title: String,
    val details: String = "",
    val status: TaskStatus = TaskStatus.TODO,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class ActivityKind { INFO, ACTION, WARNING, ERROR, NETWORK, FILE, AI }

data class ActivityEvent(
    val id: Long = 0,
    val kind: ActivityKind,
    val title: String,
    val detail: String = "",
    val time: Long = System.currentTimeMillis()
)

data class ProviderConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val baseUrl: String,
    val model: String,
    val apiKeyAlias: String, // key stored in encrypted prefs under this alias
    val enabled: Boolean = true,
    val isDefault: Boolean = false
)

data class ProviderPresets(
    val presets: List<ProviderConfig> = listOf(
        ProviderConfig(
            id = "openai",
            name = "OpenAI-compatible",
            baseUrl = "https://api.openai.com/v1",
            model = "gpt-4o-mini",
            apiKeyAlias = "provider_openai",
            isDefault = true
        ),
        ProviderConfig(
            id = "openrouter",
            name = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            model = "openai/gpt-4o-mini",
            apiKeyAlias = "provider_openrouter"
        ),
        ProviderConfig(
            id = "local",
            name = "Local / Custom",
            baseUrl = "http://127.0.0.1:11434/v1",
            model = "llama3.1",
            apiKeyAlias = "provider_local",
            enabled = false
        )
    )
)

data class ManagedFile(
    val uri: String,
    val name: String,
    val mimeType: String?,
    val size: Long?,
    val isDirectory: Boolean = false,
    val lastModified: Long? = null
)

data class CommandProposal(
    val command: String,
    val reason: String,
    val workDir: String? = null,
    val destructive: Boolean = false
)

data class PendingAction(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val confirmLabel: String = "Confirm",
    val destructive: Boolean = false,
    val payload: Any? = null
)

/** Simple OpenAI-compatible wire models */
data class ChatCompletionRequest(
    val model: String,
    val messages: List<WireMessage>,
    val stream: Boolean = false,
    val temperature: Double = 0.4
)

data class WireMessage(val role: String, val content: String)

data class ChatCompletionResponse(
    val choices: List<Choice> = emptyList()
)

data class Choice(
    val index: Int = 0,
    val message: WireMessage? = null,
    val delta: WireDelta? = null,
    val finish_reason: String? = null
)

data class WireDelta(val role: String? = null, val content: String? = null)

data class WebSearchResult(
    val title: String,
    val url: String,
    val snippet: String
)
