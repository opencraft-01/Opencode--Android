package ai.deepseek.dsh.mobile.data

import java.util.UUID

/** The API families the app can talk to. */
enum class ApiProvider(
    val label: String,
    val short: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
) {
    GEMINI(
        label = "Google Gemini",
        short = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com",
        defaultModel = "gemini-2.0-flash",
    ),
    ANTHROPIC(
        label = "Anthropic Claude",
        short = "Claude",
        defaultBaseUrl = "https://api.anthropic.com",
        defaultModel = "claude-sonnet-4-20250514",
    ),
    OPENAI(
        label = "OpenAI compatible",
        short = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
    ),
}

/** One saved provider configuration (endpoint + key + model). */
data class ApiProfile(
    val id: String = UUID.randomUUID().toString(),
    val provider: ApiProvider = ApiProvider.GEMINI,
    val baseUrl: String = ApiProvider.GEMINI.defaultBaseUrl,
    val apiKey: String = "",
    val model: String = ApiProvider.GEMINI.defaultModel,
) {
    val title: String get() = "${provider.short} · ${model.ifBlank { "no model" }}"

    val isReady: Boolean get() = apiKey.isNotBlank() && model.isNotBlank() && baseUrl.isNotBlank()
}

/** A model id returned by the provider's model list endpoint. */
data class ModelOption(val id: String, val free: Boolean) {
    /** Free tiers: OpenRouter `:free`, ids containing "-free", etc. */
    val label: String get() = if (free) "$id  ·  free" else id
}
