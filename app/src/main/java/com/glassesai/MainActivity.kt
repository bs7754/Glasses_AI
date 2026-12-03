package com.glassesai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.glassesai.brain.ClaudeBrain
import com.glassesai.display.GlassesDisplay
import com.glassesai.display.HudFormatter
import com.glassesai.display.HudView
import com.glassesai.display.NotificationDisplay
import com.glassesai.display.PhonePreviewDisplay
import com.glassesai.display.RayNeoIoDisplay
import com.glassesai.voice.SpeechInput
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var brain: ClaudeBrain
    private lateinit var speech: SpeechInput
    private lateinit var hud: HudView
    private lateinit var displays: List<GlassesDisplay>

    private lateinit var statusText: TextView
    private lateinit var heardText: TextView
    private lateinit var talkButton: Button
    private lateinit var typeBox: EditText

    private val ui = Handler(Looper.getMainLooper())
    private var pages: List<List<String>> = emptyList()
    private var page = 0
    private var busy = false
    private val advance = Runnable { nextPage(auto = true) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        brain = ClaudeBrain(prefs)
        buildUi()
        displays = listOf(
            PhonePreviewDisplay(hud),
            NotificationDisplay(this) { prefs.sendToGlasses },
            RayNeoIoDisplay(),
        )
        speech = SpeechInput(
            this,
            onPartial = { heardText.text = "You: $it…" },
            onFinal = { heard -> setTalking(false); handleQuestion(heard) },
            onError = { msg -> setTalking(false); render(msg) },
        )
        render(if (prefs.apiKey.isBlank()) "Open Settings and add your API key." else "Tap to talk.")
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIFY)
    }

    override fun onResume() {
        super.onResume()
        hud.cols = prefs.hudCols
        hud.rows = prefs.hudRows
        hud.requestLayout()
        refreshStatus()
    }

    override fun onDestroy() {
        speech.destroy()
        ui.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    // ---- flow: voice/text -> Claude -> display ----

    private fun onTalkPressed() {
        if (busy) return
        if (speech.listening) { speech.stop(); return }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        heardText.text = "Listening…"
        setTalking(true)
        speech.start()
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code == REQ_MIC && results.firstOrNull() == PackageManager.PERMISSION_GRANTED) onTalkPressed()
        else if (code == REQ_MIC) render("Microphone permission is needed to talk.")
        refreshStatus()
    }

    private fun handleQuestion(question: String) {
        if (question.isBlank() || busy) return
        busy = true
        heardText.text = "You: $question"
        render("Thinking…")
        thread {
            val answer = brain.ask(question)
            ui.post {
                busy = false
                render(answer)
                for (d in displays) if (d.isReady()) d.showMessage(answer)
            }
        }
    }

    private fun render(text: String) {
        ui.removeCallbacks(advance)
        pages = HudFormatter.paginate(text, prefs.hudCols, prefs.hudRows)
        page = 0
        showCurrentPage()
    }

    private fun showCurrentPage() {
        val lines = pages.getOrElse(page) { emptyList() }
        for (d in displays) if (d.isReady()) d.showPage(lines, page, pages.size)
        ui.removeCallbacks(advance)
        if (prefs.pageSeconds > 0 && page < pages.size - 1) {
            ui.postDelayed(advance, prefs.pageSeconds * 1000L)
        }
    }

    private fun nextPage(auto: Boolean = false) {
        if (page < pages.size - 1) { page++; showCurrentPage() }
        else if (!auto && pages.size > 1) { page = 0; showCurrentPage() }
    }

    private fun prevPage() {
        if (page > 0) { page--; showCurrentPage() }
    }

    private fun setTalking(on: Boolean) {
        talkButton.text = if (on) "Listening… tap to stop" else "Tap to talk"
        talkButton.setBackgroundColor(if (on) Color.rgb(180, 40, 40) else Color.rgb(30, 110, 60))
    }

    private fun refreshStatus() {
        statusText.text = displays.joinToString("\n") { "${it.name}: ${it.status()}" } +
            "\nModel: ${prefs.model}"
    }

    // ---- layout (built in code to keep the project small) ----

    private fun buildUi() {
        val dp = resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 18, 18))
            setPadding(px(16), px(24), px(16), px(16))
        }

        root.addView(TextView(this).apply {
            text = "Glasses AI"
            textSize = 22f
            setTextColor(Color.WHITE)
        })
        statusText = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.GRAY)
            setPadding(0, px(4), 0, px(12))
        }
        root.addView(statusText)

        hud = HudView(this).apply { setOnClickListener { nextPage() } }
        root.addView(hud, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        val pager = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        pager.addView(smallButton("◀ Prev") { prevPage() }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        pager.addView(smallButton("Next ▶") { nextPage() }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        root.addView(pager)

        heardText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(0, px(12), 0, px(12))
        }
        root.addView(ScrollView(this).apply { addView(heardText) },
            LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        talkButton = Button(this).apply {
            textSize = 20f
            setTextColor(Color.WHITE)
            setOnClickListener { onTalkPressed() }
        }
        setTalking(false)
        root.addView(talkButton, LinearLayout.LayoutParams(MATCH_PARENT, px(96)))

        val typeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(8), 0, 0)
        }
        typeBox = EditText(this).apply {
            hint = "…or type a question"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            imeOptions = EditorInfo.IME_ACTION_SEND
            isSingleLine = true
            setOnEditorActionListener { _, _, _ -> sendTyped(); true }
        }
        typeRow.addView(typeBox, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        typeRow.addView(smallButton("Send") { sendTyped() })
        root.addView(typeRow)

        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bottom.addView(smallButton("New chat") {
            brain.newConversation(); heardText.text = ""; render("New conversation.")
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        bottom.addView(smallButton("Settings") {
            startActivity(Intent(this, SettingsActivity::class.java))
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        root.addView(bottom)

        setContentView(root)
    }

    private fun sendTyped() {
        val q = typeBox.text.toString().trim()
        if (q.isEmpty()) return
        typeBox.setText("")
        handleQuestion(q)
    }

    private fun smallButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    companion object {
        private const val REQ_MIC = 1
        private const val REQ_NOTIFY = 2
    }
}
