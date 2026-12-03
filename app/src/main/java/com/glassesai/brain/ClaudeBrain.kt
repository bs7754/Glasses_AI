package com.glassesai.brain

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import com.glassesai.Prefs

/**
 * Sends what the user said to Claude and returns a short, display-ready reply.
 * Keeps the conversation so follow-up questions work. Call [ask] off the main thread.
 */
class ClaudeBrain(private val prefs: Prefs) {

    private var client: AnthropicClient? = null
    private var clientKey = ""
    private val turns = mutableListOf<Pair<String, String>>() // (user, assistant)

    fun newConversation() = turns.clear()

    fun ask(question: String): String {
        val key = prefs.apiKey
        if (key.isBlank()) return "Add your Anthropic API key in Settings."

        // Start fresh after a while so requests stay small and fast.
        if (turns.size >= MAX_TURNS) turns.clear()

        val builder = MessageCreateParams.builder()
            .model(prefs.model)
            .maxTokens(4000L)
            .system(prefs.systemPrompt)
            .outputConfig(OutputConfig.builder().effort(effortFor(prefs.effort)).build())
            // If a request is declined by a safety check, let the API retry it on its
            // recommended fallback model instead of returning nothing.
            .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
            .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
        for ((u, a) in turns) {
            builder.addUserMessage(u)
            builder.addAssistantMessage(a)
        }
        builder.addUserMessage(question)

        return try {
            val response = client(key).messages().create(builder.build())
            if (response.stopReason().orElse(null) == StopReason.REFUSAL) {
                return "Sorry, I can't help with that one."
            }
            val text = response.content()
                .mapNotNull { block -> block.text().orElse(null)?.text() }
                .joinToString(" ")
                .trim()
            if (text.isEmpty()) return "(No answer, try again.)"
            turns += question to text
            text
        } catch (e: UnauthorizedException) {
            "API key was rejected. Check it in Settings."
        } catch (e: RateLimitException) {
            "Rate limited. Wait a moment and try again."
        } catch (e: AnthropicServiceException) {
            "Claude error ${e.statusCode()}: ${e.message?.take(120)}"
        } catch (e: AnthropicIoException) {
            "No connection to Claude. Check your internet."
        } catch (e: Exception) {
            "Error: ${e.message?.take(120)}"
        }
    }

    private fun client(key: String): AnthropicClient {
        val existing = client
        if (existing != null && key == clientKey) return existing
        existing?.close()
        return AnthropicOkHttpClient.builder().apiKey(key).build().also {
            client = it
            clientKey = key
        }
    }

    private fun effortFor(s: String) = when (s) {
        "medium" -> OutputConfig.Effort.MEDIUM
        "high" -> OutputConfig.Effort.HIGH
        else -> OutputConfig.Effort.LOW
    }

    companion object {
        private const val MAX_TURNS = 20
    }
}
