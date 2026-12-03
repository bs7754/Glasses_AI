package com.glassesai.display

/** Word-wraps text to the display width and splits it into screen-sized pages. */
object HudFormatter {
    fun paginate(text: String, cols: Int, rows: Int): List<List<String>> {
        val lines = mutableListOf<String>()
        for (paragraph in text.replace("\r", "").split("\n")) {
            if (paragraph.isBlank()) continue
            var line = StringBuilder()
            for (word in paragraph.trim().split(Regex("\\s+"))) {
                var w = word
                // Break words longer than a whole line.
                while (w.length > cols) {
                    if (line.isNotEmpty()) { lines += line.toString(); line = StringBuilder() }
                    lines += w.substring(0, cols)
                    w = w.substring(cols)
                }
                if (line.isEmpty()) line.append(w)
                else if (line.length + 1 + w.length <= cols) line.append(' ').append(w)
                else { lines += line.toString(); line = StringBuilder(w) }
            }
            if (line.isNotEmpty()) lines += line.toString()
        }
        if (lines.isEmpty()) return listOf(emptyList())
        return lines.chunked(rows)
    }
}
