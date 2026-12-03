package com.glassesai.display

/** Shows output on the phone in a glasses-sized preview. Always available. */
class PhonePreviewDisplay(private val view: HudView) : GlassesDisplay {
    override val name = "Phone preview"
    override fun status() = "ready"
    override fun isReady() = true
    override fun showPage(lines: List<String>, pageIndex: Int, pageCount: Int) =
        view.setPage(lines, pageIndex, pageCount)
    override fun clear() = view.setPage(emptyList(), 0, 1)
}
