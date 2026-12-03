package com.glassesai

import android.content.Context

/** All user settings, stored privately on the phone. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("glasses_ai", Context.MODE_PRIVATE)

    var apiKey: String
        get() = sp.getString("api_key", "") ?: ""
        set(v) = sp.edit().putString("api_key", v.trim()).apply()

    var model: String
        get() = sp.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(v) = sp.edit().putString("model", v.trim().ifEmpty { DEFAULT_MODEL }).apply()

    /** low | medium | high. Low keeps replies fast, which matters on glasses. */
    var effort: String
        get() = sp.getString("effort", "low") ?: "low"
        set(v) = sp.edit().putString("effort", v).apply()

    var systemPrompt: String
        get() = sp.getString("system_prompt", DEFAULT_SYSTEM_PROMPT) ?: DEFAULT_SYSTEM_PROMPT
        set(v) = sp.edit().putString("system_prompt", v.ifBlank { DEFAULT_SYSTEM_PROMPT }).apply()

    /** Characters per line on the glasses display. */
    var hudCols: Int
        get() = sp.getInt("hud_cols", 30)
        set(v) = sp.edit().putInt("hud_cols", v.coerceIn(10, 80)).apply()

    /** Lines per screen on the glasses display. */
    var hudRows: Int
        get() = sp.getInt("hud_rows", 4)
        set(v) = sp.edit().putInt("hud_rows", v.coerceIn(1, 12)).apply()

    /** Seconds each page stays up before auto-advancing (0 = tap to advance). */
    var pageSeconds: Int
        get() = sp.getInt("page_seconds", 4)
        set(v) = sp.edit().putInt("page_seconds", v.coerceIn(0, 30)).apply()

    /** Post each reply as a notification so the glasses' companion app shows it. */
    var sendToGlasses: Boolean
        get() = sp.getBoolean("send_to_glasses", true)
        set(v) = sp.edit().putBoolean("send_to_glasses", v).apply()

    companion object {
        const val DEFAULT_MODEL = "claude-opus-5-5"
        const val DEFAULT_SYSTEM_PROMPT =
            "You are an assistant whose replies are shown on a tiny heads-up display in smart glasses. " +
            "Answer in plain text only: no markdown, lists, emoji or code blocks. " +
            "Keep answers to one to three short sentences unless the user asks for more detail. " +
            "Lead with the answer itself. The user is speaking to you, so their text may contain " +
            "speech-recognition mistakes; interpret it sensibly."
    }
}
