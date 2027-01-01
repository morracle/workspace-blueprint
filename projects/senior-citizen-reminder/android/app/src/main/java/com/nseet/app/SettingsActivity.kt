package com.nseet.app

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Every option from the prototype's Settings screen. Changing an option saves it at
 * once; options that alter the look or language rebuild the screen immediately.
 */
class SettingsActivity : BaseActivity() {
    private lateinit var scroll: ScrollView
    private var settingsCol: LinearLayout? = null

    private sealed class RowDef {
        data class Toggle(val key: String, val label: Int, val hint: Int) : RowDef()
        data class Choice(
            val key: String,
            val label: Int,
            val hint: Int? = null,
            val options: List<String> = emptyList(),
            val numeric: Boolean = false,
            val labelPrefix: String? = null,
        ) : RowDef()
        object Privacy : RowDef()
    }

    private val groups: List<Pair<Int, List<RowDef>>> by lazy {
        listOf(
            R.string.settings_group_general to listOf(
                RowDef.Choice("lang", R.string.settings_language, options = listOf("ar", "en"), labelPrefix = "language"),
                RowDef.Choice("mode", R.string.settings_mode, options = listOf("dark", "light")),
            ),
            R.string.settings_group_accessibility to listOf(
                RowDef.Choice("textSize", R.string.settings_textSize, options = listOf("small", "medium", "large", "xlarge")),
                RowDef.Toggle("highContrast", R.string.settings_highContrast, R.string.settings_highContrastHint),
                RowDef.Toggle("clearFont", R.string.settings_clearFont, R.string.settings_clearFontHint),
                RowDef.Toggle("moreSpacing", R.string.settings_moreSpacing, R.string.settings_moreSpacingHint),
                RowDef.Toggle("biggerButtons", R.string.settings_biggerButtons, R.string.settings_biggerButtonsHint),
                RowDef.Toggle("reduceMotion", R.string.settings_reduceMotion, R.string.settings_reduceMotionHint),
                RowDef.Toggle("vibrateOnTap", R.string.settings_vibrateOnTap, R.string.settings_vibrateOnTapHint),
                RowDef.Toggle("readAloud", R.string.settings_readAloud, R.string.settings_readAloudHint),
            ),
            R.string.settings_group_input to listOf(
                RowDef.Toggle("voiceEnabled", R.string.settings_voiceEnabled, R.string.settings_voiceEnabledHint),
                RowDef.Toggle("videoEnabled", R.string.settings_videoEnabled, R.string.settings_videoEnabledHint),
                RowDef.Toggle("knobEnabled", R.string.settings_knobEnabled, R.string.settings_knobEnabledHint),
                RowDef.Choice(
                    "durationControl",
                    R.string.settings_durationControl,
                    options = listOf("rotary", "steppers", "both", "number"),
                ),
                RowDef.Choice(
                    "defaultDuration",
                    R.string.settings_defaultDuration,
                    hint = R.string.settings_defaultDurationHint,
                    options = Settings.DEFAULT_DURATION_OPTIONS.map { it.toString() },
                    numeric = true,
                ),
            ),
            R.string.settings_group_feedback to listOf(
                RowDef.Choice(
                    "feedbackMode",
                    R.string.settings_feedbackMode,
                    options = listOf("chime_vibrate", "spoken", "both_video", "chime_only"),
                ),
                RowDef.Choice(
                    "knobSound",
                    R.string.settings_knobSound,
                    hint = R.string.settings_knobSoundHint,
                    options = listOf("woody", "soft", "glassy", "off"),
                ),
            ),
            R.string.settings_group_animations to listOf(
                RowDef.Choice(
                    "voiceAnimation",
                    R.string.settings_voiceAnimation,
                    hint = R.string.settings_voiceAnimationHint,
                    options = listOf("jelly", "liquid", "light", "breath", "glow"),
                ),
            ),
            R.string.settings_group_privacy to listOf(RowDef.Privacy),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = s(R.string.settings_title)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GlowDrawable(palette)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setPadding(dp(16f), dp(12f), dp(16f), 0)
        }

        // Top bar: back + title.
        val head = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val back = button("‹  " + s(R.string.common_back), Btn.GHOST) { finish() }
        back.layoutParams = lp(w = ViewGroup.LayoutParams.WRAP_CONTENT, h = ViewGroup.LayoutParams.WRAP_CONTENT, bottom = 4f)
        head.addView(back)
        head.addView(tv(s(R.string.settings_title), 1.6f, true, palette.ink, Gravity.START).apply {
            layoutParams = lp(top = 2f)

        })
        head.addView(tv(s(R.string.settings_subtitle), 0.98f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 6f, bottom = 8f)
        })
        root.addView(head)

        scroll = ScrollView(this).apply {
            isFillViewport = true
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            clipToPadding = false
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8f), 0, dp(48f))
            settingsCol = this
        }
        scroll.addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(scroll)
        setContentView(root)

        buildSettings(col)
        root.contentDescription = s(R.string.a11y_settings)
        readAloud(s(R.string.settings_title))
        scroll.post { scroll.scrollTo(0, intent.getIntExtra(EXTRA_SCROLL, 0)) }
    }

    private fun buildSettings(col: LinearLayout) {
        for ((titleRes, rows) in groups) {
            col.addView(tv(s(titleRes), 0.95f, true, palette.accent, Gravity.START).apply {
                layoutParams = lp(top = 22f, bottom = 8f, start = 6f, end = 6f)
                letterSpacing = 0.02f
            })
            val card = card(radiusDp = 22f, borderColor = palette.glassBorder)
            var first = true
            for (row in rows) {
                if (!first) {
                    val line = divider(palette.line)
                    line.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1.5f)).apply {
                        topMargin = dp(14f)
                        bottomMargin = dp(14f)
                    }
                    card.addView(line)
                }
                first = false
                when (row) {
                    is RowDef.Toggle -> card.addView(toggleRow(row))
                    is RowDef.Choice -> card.addView(choiceRow(row))
                    is RowDef.Privacy -> card.addView(privacyRow())
                }
            }
            col.addView(card, lp(top = 4f))
        }
    }

    private fun toggleRow(row: RowDef.Toggle): View {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(if (settings.biggerButtons) 84f else 68f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(0, dp(4f), dp(10f), dp(4f))
        }
        textCol.addView(tv(s(row.label), 1.06f, true, palette.ink, Gravity.START))
        textCol.addView(tv(s(row.hint), 0.9f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 3f)
        })

        val on = settings.boolValue(row.key)
        val sw = SwitchView(this).apply {
            palette = this@SettingsActivity.palette
            checked = on
            contentDescription = s(row.label) + ": " + s(if (on) R.string.settings_on else R.string.settings_off)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            onChange = { value -> changeSetting(row.key, value) }
            setOnClickListener {
                // SwitchView.performClick() invokes this listener via super and
                // then toggles + fires onChange. Do NOT call performClick()
                // again here: that re-enters this listener forever (click storm).
                selectionFeedback()
            }
        }
        // Also allow tapping the text to toggle — the switch is the visual indicator.
        textCol.setOnClickListener {
            // sw.performClick() runs the switch's own listener, which already
            // plays selectionFeedback(); don't beep/vibrate a second time here.
            sw.performClick()
        }
        wrap.addView(textCol)
        wrap.addView(sw)
        return wrap
    }

    private fun choiceRow(row: RowDef.Choice): View {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(0, dp(4f), 0, dp(4f))
        }
        wrap.addView(tv(s(row.label), 1.06f, true, palette.ink, Gravity.START))
        if (row.hint != null) {
            wrap.addView(tv(s(row.hint), 0.9f, false, palette.inkSoft, Gravity.START).apply {
                layoutParams = lp(top = 3f)
            })
        }
        val flow = FlowLayout(this).apply {
            hGap = dp(10f)
            vGap = dp(10f)
            layoutParams = lp(top = 12f)
        }
        val current = when {
            row.numeric -> settings.defaultDuration.toString()
            row.key == "lang" -> settings.lang
            row.key == "mode" -> settings.mode
            row.key == "textSize" -> settings.textSize
            row.key == "durationControl" -> settings.durationControl
            row.key == "feedbackMode" -> settings.feedbackMode
            row.key == "voiceAnimation" -> settings.voiceAnimation
            row.key == "knobSound" -> settings.knobSound
            else -> ""
        }
        for (option in row.options) {
            val selected = option == current
            val label = if (row.numeric) {
                formatDuration(option.toInt(), lang)
            } else {
                s(optionLabel(row.key, row.labelPrefix, option))
            }
            val value: Any = if (row.numeric) option.toInt() else option
            val chip = TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                includeFontPadding = false
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, baseSp * 0.98f)
                typeface = Ui.typeface(true, settings.clearFont)
                setTextColor(if (selected) palette.accent else palette.ink)
                minimumHeight = dp(if (settings.biggerButtons) 66f else 54f)
                setPadding(dp(18f), dp(10f), dp(18f), dp(10f))
                background = Ui.pressable(
                    this@SettingsActivity,
                    if (selected) {
                        Ui.gradient(
                            this@SettingsActivity,
                            withAlpha(palette.accent, 0.30f),
                            withAlpha(palette.accent, 0.12f),
                            100f, 2f, palette.accent,
                        )
                    } else {
                        Ui.solid(this@SettingsActivity, palette.well, 100f, 2f, palette.glassBorderSoft)
                    },
                    palette.accentSoft,
                )
                if (selected) contentDescription = label + " ✓"
                setOnClickListener {
                    selectionFeedback()
                    if (!selected) changeSetting(row.key, value)
                }
                layoutParams = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
            }
            flow.addView(chip)
        }
        wrap.addView(flow)
        return wrap
    }

    private fun optionLabel(key: String, prefix: String?, option: String): Int = when (key) {
        "lang" -> if (option == "ar") R.string.settings_language_ar else R.string.settings_language_en
        "mode" -> if (option == "dark") R.string.settings_mode_dark else R.string.settings_mode_light
        "textSize" -> when (option) {
            "small" -> R.string.settings_textSize_small
            "large" -> R.string.settings_textSize_large
            "xlarge" -> R.string.settings_textSize_xlarge
            else -> R.string.settings_textSize_medium
        }
        "durationControl" -> when (option) {
            "steppers" -> R.string.settings_durationControl_steppers
            "both" -> R.string.settings_durationControl_both
            "number" -> R.string.settings_durationControl_number
            else -> R.string.settings_durationControl_rotary
        }
        "feedbackMode" -> when (option) {
            "spoken" -> R.string.settings_feedbackMode_spoken
            "both_video" -> R.string.settings_feedbackMode_both_video
            "chime_only" -> R.string.settings_feedbackMode_chime_only
            else -> R.string.settings_feedbackMode_chime_vibrate
        }
        "knobSound" -> when (option) {
            "soft" -> R.string.settings_knobSound_soft
            "glassy" -> R.string.settings_knobSound_glassy
            "off" -> R.string.settings_knobSound_off
            else -> R.string.settings_knobSound_woody
        }
        "voiceAnimation" -> when (option) {
            "liquid" -> R.string.settings_voiceAnimation_liquid
            "light" -> R.string.settings_voiceAnimation_light
            "breath" -> R.string.settings_voiceAnimation_breath
            "glow" -> R.string.settings_voiceAnimation_glow
            else -> R.string.settings_voiceAnimation_jelly
        }
        else -> R.string.settings_title
    }

    private fun privacyRow(): View {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(0, dp(4f), 0, dp(4f))
        }
        wrap.addView(tv(s(R.string.settings_privacyNote), 0.98f, false, palette.inkSoft, Gravity.START))
        val share = button(s(R.string.settings_shareLog), Btn.PERI) { shareDiagnosticLog() }
        wrap.addView(share, lp(top = 14f))
        val del = button(s(R.string.settings_deleteAll), Btn.DANGER_OUTLINE) { confirmDeleteAll() }
        wrap.addView(del, lp(top = 10f))
        return wrap
    }

    /** Builds the diagnostic/data log and opens the system share sheet. */
    private fun shareDiagnosticLog() {
        try {
            val file = AppLog.buildReport(this)
            val authority = "$packageName.logshare"
            val uri = Uri.parse("content://$authority/${file.name}")
            AppLog.i("ShareLog", "sharing diagnostic report ${file.name} (${file.length()} bytes)")
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, s(R.string.share_logSubject))
                putExtra(Intent.EXTRA_TEXT, s(R.string.share_logText))
                clipData = ClipData.newUri(contentResolver, file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, s(R.string.share_logChooser)).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(chooser)
        } catch (e: Exception) {
            AppLog.e("ShareLog", "failed to share diagnostic log", e)
            toast(s(R.string.share_logFailed))
        }
    }

    // ---------------------------------------------------------------- actions

    private fun changeSetting(key: String, value: Any) {
        settings = settings.update(key, value)
        store.saveSettings(settings)
        when (key) {
            "lang" -> {
                // Restart into the new language; MainActivity will also follow on resume.
                intent.putExtra(EXTRA_SCROLL, scroll.scrollY)
                recreate()
            }
            "mode", "textSize", "highContrast", "clearFont", "moreSpacing", "biggerButtons" -> {
                intent.putExtra(EXTRA_SCROLL, scroll.scrollY)
                recreate()
            }
            "defaultDuration", "feedbackMode", "durationControl", "voiceAnimation", "knobSound" -> {
                // Choice chips must reflect the new selection immediately without
                // recreating the whole Activity; rebuild the list in place.
                palette = paletteFor(settings)
                rebuildSettings()
            }
            else -> {
                palette = paletteFor(settings)
            }
        }
    }

    /** Rebuilds the settings list in place while preserving scroll position. */
    private fun rebuildSettings() {
        val col = settingsCol ?: return
        val y = scroll.scrollY
        col.removeAllViews()
        buildSettings(col)
        scroll.post { scroll.scrollTo(0, y) }
    }

    private fun confirmDeleteAll() {
        val card = dialogCard()
        card.addView(tv(s(R.string.settings_deleteAllConfirm), 1.08f, true, palette.ink, Gravity.CENTER).apply {
            layoutParams = lp(bottom = 18f)
        })
        val dialog = cardDialog(card)
        val delete = button(s(R.string.btn_delete), Btn.DANGER) {
            dialog.dismiss()
            deleteAllData()
        }
        delete.layoutParams = lp(bottom = 10f)
        card.addView(delete)
        val cancel = button(s(R.string.common_cancel), Btn.GHOST) { dialog.dismiss() }
        card.addView(cancel)
        dialog.show()
    }

    private fun deleteAllData() {
        val old = store.loadReminders()
        for (r in old) ReminderScheduler.cancel(this, r.id)
        ReminderScheduler.cancelNotification(this)
        store.saveReminders(emptyList())
        store.clearVideos()
        store.clearAudios()
        toast(s(R.string.settings_deletedToast))
    }

    companion object {
        const val EXTRA_SCROLL = "scrollY"
    }
}
