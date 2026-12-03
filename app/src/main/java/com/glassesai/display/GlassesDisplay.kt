package com.glassesai.display

/**
 * One screen the assistant can draw on. Every pair of glasses gets its own adapter;
 * the rest of the app never needs to know which one is in use.
 */
interface GlassesDisplay {
    /** Shown in the app so you know where output is going. */
    val name: String

    /** Short status line, e.g. "connected" or why it isn't. */
    fun status(): String

    fun isReady(): Boolean

    /** Draw one page of already-wrapped lines (for displays we control line by line). */
    fun showPage(lines: List<String>, pageIndex: Int, pageCount: Int) {}

    /** Show a whole reply at once (for displays that do their own wrapping). */
    fun showMessage(text: String) {}

    fun clear() {}
}
