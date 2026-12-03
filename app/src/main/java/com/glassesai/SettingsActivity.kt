package com.glassesai

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        val dp = resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(24), px(16), px(24))
        }
        fun label(t: String) = col.addView(TextView(this).apply {
            text = t; textSize = 14f; setTextColor(Color.LTGRAY); setPadding(0, px(16), 0, px(4))
        })
        fun field(value: String, type: Int, lines: Int = 1) = EditText(this).apply {
            setText(value); inputType = type; setTextColor(Color.WHITE)
            if (lines > 1) { minLines = lines; isSingleLine = false } else isSingleLine = true
        }.also { col.addView(it) }

        label("Anthropic API key (stored only on this phone)")
        val key = field(prefs.apiKey, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)

        label("Model")
        val model = field(prefs.model, InputType.TYPE_CLASS_TEXT)

        label("Effort (lower = faster replies)")
        val effort = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val effortIds = mutableMapOf<String, Int>()
        for (e in listOf("low", "medium", "high")) {
            val rb = RadioButton(this).apply { text = e; setTextColor(Color.WHITE); id = android.view.View.generateViewId() }
            effort.addView(rb); effortIds[e] = rb.id
        }
        effort.check(effortIds[prefs.effort] ?: effortIds.getValue("low"))
        col.addView(effort)

        val toGlasses = CheckBox(this).apply {
            text = "Send replies to glasses (as notifications RayNeo's app forwards)"
            setTextColor(Color.WHITE); isChecked = prefs.sendToGlasses
        }
        col.addView(toGlasses)

        label("Display: characters per line")
        val cols = field(prefs.hudCols.toString(), InputType.TYPE_CLASS_NUMBER)
        label("Display: lines per screen")
        val rows = field(prefs.hudRows.toString(), InputType.TYPE_CLASS_NUMBER)
        label("Seconds per page (0 = tap to turn)")
        val secs = field(prefs.pageSeconds.toString(), InputType.TYPE_CLASS_NUMBER)

        label("Assistant instructions (system prompt)")
        val sys = field(prefs.systemPrompt, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE, lines = 5)

        col.addView(Button(this).apply {
            text = "Reset instructions to default"; isAllCaps = false
            setOnClickListener { sys.setText(Prefs.DEFAULT_SYSTEM_PROMPT) }
        })
        col.addView(Button(this).apply {
            text = "Save"; textSize = 18f
            setOnClickListener {
                prefs.apiKey = key.text.toString()
                prefs.model = model.text.toString()
                prefs.effort = effortIds.entries.firstOrNull { it.value == effort.checkedRadioButtonId }?.key ?: "low"
                prefs.hudCols = cols.text.toString().toIntOrNull() ?: prefs.hudCols
                prefs.hudRows = rows.text.toString().toIntOrNull() ?: prefs.hudRows
                prefs.pageSeconds = secs.text.toString().toIntOrNull() ?: prefs.pageSeconds
                prefs.systemPrompt = sys.text.toString()
                prefs.sendToGlasses = toGlasses.isChecked
                Toast.makeText(this@SettingsActivity, "Saved", Toast.LENGTH_SHORT).show()
                finish()
            }
        })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.rgb(18, 18, 18))
            addView(col)
        })
    }
}
