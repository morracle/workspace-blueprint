package com.nseet.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Every option from the prototype's Settings screen. Changing an option saves it at
 * once; options that alter the look or language rebuild the screen immediately.
 */
class SettingsActivity : BaseActivity() {
    private lateinit var scroll: ScrollView
    private var caregiverStatusView: TextView? = null
    private var caregiverConfirmed = false
    private var caregiverDialog: android.app.Dialog? = null
    private val caregiverListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "nseet.cgStatusReason.v1" || key == Store.KEY_CG_STATUS_AT) {
            runOnUiThread { renderCaregiverStatus() }
        }
    }

    override fun onResume() {
        super.onResume()
        getSharedPreferences("nseet", MODE_PRIVATE).registerOnSharedPreferenceChangeListener(caregiverListener)
        renderCaregiverStatus()
    }

    override fun onPause() {
        getSharedPreferences("nseet", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(caregiverListener)
        super.onPause()
    }

    override fun onDestroy() {
        caregiverDialog?.dismiss()
        caregiverDialog = null
        super.onDestroy()
    }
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
                    options = listOf("woody", "glassy", "off"),
                ),
            ),
            R.string.settings_group_animations to listOf(
                RowDef.Choice(
                    "voiceAnimation",
                    R.string.settings_voiceAnimation,
                    hint = R.string.settings_voiceAnimationHint,
                    options = RecordingAnimation.OPTIONS,
                ),
                RowDef.Choice(
                    "recordGuidance",
                    R.string.settings_recordGuidance,
                    hint = R.string.settings_recordGuidanceHint,
                    options = RecordGuidance.OPTIONS,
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
        col.addView(tv(s(R.string.settings_group_caregiver), 0.95f, true, palette.accent, Gravity.START).apply {
            layoutParams = lp(top = 22f, bottom = 8f, start = 6f, end = 6f)
        })
        val cg = card(radiusDp = 22f, borderColor = palette.glassBorder)
        cg.addView(toggleRow(RowDef.Toggle("caregiverEnabled", R.string.settings_caregiver, R.string.settings_caregiverHint)))
        cg.addView(divider(), lp(top = 8f, bottom = 8f))
        cg.addView(choiceRow(RowDef.Choice("caregiverDelayMin", R.string.settings_caregiverDelay, options = listOf("5", "10", "15"), numeric = false, labelPrefix = "caregiverDelay")))
        caregiverStatusView = tv("", 1.0f, true, palette.danger, Gravity.START).apply {
            layoutParams = lp(top = 6f, bottom = 4f)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        cg.addView(caregiverStatusView)
        renderCaregiverStatus()
        cg.addView(divider(), lp(top = 10f, bottom = 10f))
        addTelegramCaregiverUi(cg)
        cg.addView(divider(), lp(top = 12f, bottom = 10f))
        addNtfyCaregiverUi(cg)
        col.addView(cg, lp(top = 4f))
    }



    private fun addTelegramCaregiverUi(parent: LinearLayout) {
        parent.addView(toggleRow(RowDef.Toggle("caregiverTelegramEnabled", R.string.settings_caregiverTelegram, R.string.settings_caregiverTelegramHint)))
        if (!settings.caregiverTelegramEnabled) return

        parent.addView(tv(s(R.string.settings_caregiverTelegramGuide), 0.9f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 6f, bottom = 8f)
        })

        parent.addView(tv(s(R.string.settings_caregiverTelegramToken), 0.92f, true, palette.ink, Gravity.START).apply {
            layoutParams = lp(top = 4f, bottom = 4f)
        })
        val tokenInput = EditText(this).apply {
            hint = s(R.string.settings_caregiverTelegramTokenHint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(store.caregiverTelegramToken)
            styleInput(this, 1.0f)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(e: Editable?) {
                    store.caregiverTelegramToken = e?.toString() ?: ""
                }
            })
        }
        parent.addView(tokenInput, lp(bottom = 8f))

        parent.addView(tv(s(R.string.settings_caregiverTelegramChatId), 0.92f, true, palette.ink, Gravity.START).apply {
            layoutParams = lp(top = 4f, bottom = 4f)
        })
        val chatInput = EditText(this).apply {
            hint = s(R.string.settings_caregiverTelegramChatIdHint)
            inputType = InputType.TYPE_CLASS_TEXT
            setText(settings.caregiverTelegramChatId)
            styleInput(this, 1.0f)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(e: Editable?) {
                    val v = e?.toString() ?: ""
                    settings = settings.update("caregiverTelegramChatId", v)
                    store.saveSettings(settings)
                }
            })
        }
        parent.addView(chatInput, lp(bottom = 10f))

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = lp(bottom = 4f)
        }
        val findBtn = button(s(R.string.settings_caregiverFindChat), Btn.PERI) {
            val tok = store.caregiverTelegramToken
            if (tok.isBlank()) {
                toast(s(R.string.settings_caregiverTokenMissing))
                return@button
            }
            toast(s(R.string.settings_caregiverFindingChat))
            Thread {
                val (chatId, _) = CaregiverAlert.findTelegramChatId(tok)
                runOnUiThread {
                    if (chatId != null) {
                        chatInput.setText(chatId)
                        settings = settings.update("caregiverTelegramChatId", chatId)
                        store.saveSettings(settings)
                        toast(s(R.string.settings_caregiverChatFound))
                    } else {
                        toast(s(R.string.settings_caregiverChatNotFound))
                    }
                }
            }.start()
        }
        row.addView(findBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8f)
        })
        val testBtn = button(s(R.string.settings_caregiverTest), Btn.GLASS) {
            toast(s(R.string.settings_caregiverTestSending))
            CaregiverAlert.sendTestTelegramAsync(this) { res ->
                runOnUiThread {
                    toast(s(if (res.ok) R.string.settings_caregiverTestSent else R.string.settings_caregiverTestFailed))
                    rebuildSettings()
                }
            }
        }
        row.addView(testBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        parent.addView(row)
    }

    private fun addNtfyCaregiverUi(parent: LinearLayout) {
        parent.addView(toggleRow(RowDef.Toggle("caregiverNtfyEnabled", R.string.settings_caregiverNtfy, R.string.settings_caregiverNtfyHint)))
        if (!settings.caregiverNtfyEnabled) return

        val topic = if (settings.caregiverNtfyTopic.length >= CaregiverAlert.MIN_NTFY_TOPIC_LENGTH) {
            settings.caregiverNtfyTopic
        } else {
            val gen = CaregiverAlert.generateNtfyTopic()
            settings = settings.update("caregiverNtfyTopic", gen)
            store.saveSettings(settings)
            gen
        }

        parent.addView(tv(s(R.string.settings_caregiverNtfyGuide), 0.9f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 6f, bottom = 6f)
        })

        val topicBox = tv(topic, 0.96f, true, palette.gold, Gravity.CENTER).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            background = Ui.solid(this@SettingsActivity, palette.goldSoft, 14f, 1.5f, palette.gold)
            layoutParams = lp(bottom = 10f)
        }
        parent.addView(topicBox)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = lp(bottom = 8f)
        }
        val copyBtn = button(s(R.string.settings_caregiverCopy), Btn.PERI) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("ntfy topic", topic))
            toast(s(R.string.settings_caregiverCopied))
        }
        row.addView(copyBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8f)
        })
        val shareBtn = button(s(R.string.settings_caregiverShare), Btn.GLASS) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, s(R.string.settings_caregiverShareText, topic))
            }
            startActivity(Intent.createChooser(shareIntent, s(R.string.settings_caregiverShare)))
        }
        row.addView(shareBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        parent.addView(row)

        val testBtn = button(s(R.string.settings_caregiverTest), Btn.GLASS) {
            toast(s(R.string.settings_caregiverTestSending))
            CaregiverAlert.sendTestNtfyAsync(this) { res ->
                runOnUiThread {
                    toast(s(if (res.ok) R.string.settings_caregiverTestSent else R.string.settings_caregiverTestFailed))
                    rebuildSettings()
                }
            }
        }
        parent.addView(testBtn)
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

    /**
     * Multi-choice setting as a dropdown (2027-01-02: Morad asked for every choice to be a
     * dropdown to save space). The closed field shows the current value; tapping it opens a
     * glass dialog listing the options as large rows. On/off settings stay switches.
     */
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
        val current = currentValue(row)
        val currentLabel = optionText(row, current)
        val field = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            minimumHeight = dp(if (settings.biggerButtons) 76f else 64f)
            setPadding(dp(20f), dp(10f), dp(16f), dp(10f))
            background = Ui.pressable(
                this@SettingsActivity,
                if (palette.glassFx) WellDrawable(palette, density, 18f) else Ui.solid(this@SettingsActivity, palette.well, 18f, 2f, palette.glassBorder),
                palette.accentSoft,
            )
            contentDescription = s(row.label) + ": " + currentLabel
            layoutParams = lp(top = 10f)
            setOnClickListener { openDropdown(row) }
        }
        field.addView(tv(currentLabel, 1.08f, true, palette.ink, Gravity.START).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        field.addView(ChevronView(this).apply {
            palette = this@SettingsActivity.palette
            layoutParams = LinearLayout.LayoutParams(dp(26f), dp(26f)).apply { marginStart = dp(12f) }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        wrap.addView(field)
        return wrap
    }

    private fun currentValue(row: RowDef.Choice): String = when {
        row.key == "caregiverDelayMin" -> settings.caregiverDelayMin.toString()
        row.numeric -> settings.defaultDuration.toString()
        row.key == "lang" -> settings.lang
        row.key == "mode" -> settings.mode
        row.key == "textSize" -> settings.textSize
        row.key == "durationControl" -> settings.durationControl
        row.key == "feedbackMode" -> settings.feedbackMode
        row.key == "voiceAnimation" -> settings.voiceAnimation
        row.key == "recordGuidance" -> settings.recordGuidance
        row.key == "knobSound" -> settings.knobSound
        else -> ""
    }

    private fun optionText(row: RowDef.Choice, option: String): String = if (row.key == "caregiverDelayMin") {
        s(R.string.settings_caregiverMinutes, option)
    } else if (row.numeric) {
        formatDuration(option.toInt(), lang)
    } else {
        s(optionLabel(row.key, row.labelPrefix, option))
    }

    /** Glass popup list for one multi-choice setting. */
    private fun openDropdown(row: RowDef.Choice) {
        val current = currentValue(row)
        val card = dialogCard()
        card.addView(tv(s(row.label), 1.2f, true, palette.ink, Gravity.START).apply {
            layoutParams = lp(bottom = 12f)
            if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
        })
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroller = ScrollView(this).apply {
            isFillViewport = false
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        scroller.addView(list)
        card.addView(scroller)
        val dialog = cardDialog(card, widthFraction = 0.92f)
        for (option in row.options) {
            val selected = option == current
            val label = optionText(row, option)
            val value: Any = if (row.numeric) option.toInt() else option
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                minimumHeight = dp(if (settings.biggerButtons) 76f else 64f)
                setPadding(dp(18f), dp(10f), dp(16f), dp(10f))
                background = Ui.pressable(
                    this@SettingsActivity,
                    if (selected) {
                        Ui.gradient(this@SettingsActivity, withAlpha(palette.accent, 0.30f), withAlpha(palette.accent, 0.12f), 18f, 3f, palette.accent)
                    } else {
                        Ui.solid(this@SettingsActivity, palette.well, 18f, 2f, palette.glassBorderSoft)
                    },
                    palette.accentSoft,
                )
                contentDescription = if (selected) label + " ✓" else label
                layoutParams = lp(bottom = 10f)
                setOnClickListener {
                    selectionFeedback()
                    dialog.dismiss()
                    if (!selected) changeSetting(row.key, value)
                }
            }
            item.addView(tv(label, 1.08f, true, if (selected) palette.accent else palette.ink, Gravity.START).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            if (selected) {
                item.addView(tv("✓", 1.15f, true, palette.accent, Gravity.CENTER).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(10f) }
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                })
            }
            list.addView(item)
        }
        val cancel = button(s(R.string.common_cancel), Btn.GHOST) { dialog.dismiss() }
        cancel.layoutParams = lp(top = 4f)
        card.addView(cancel)
        dialog.show()
        AppLog.i("NseetUI", "dropdown opened key=" + row.key + " current=" + current + " options=" + row.options.size)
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
            "glassy" -> R.string.settings_knobSound_glassy
            "off" -> R.string.settings_knobSound_off
            else -> R.string.settings_knobSound_woody
        }
        "recordGuidance" -> when (option) {
            RecordGuidance.STEPS -> R.string.settings_recordGuidance_steps
            RecordGuidance.QUICK -> R.string.settings_recordGuidance_quick
            RecordGuidance.OFF -> R.string.settings_recordGuidance_off
            else -> R.string.settings_recordGuidance_both
        }
        "voiceAnimation" -> when (option) {
            RecordingAnimation.GLOW -> R.string.settings_voiceAnimation_breathingGlow
            RecordingAnimation.WAVEFORM -> R.string.settings_voiceAnimation_innerWaveform
            else -> R.string.settings_voiceAnimation_elapsedArc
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

    private fun renderCaregiverStatus() {
        val view = caregiverStatusView ?: return
        val st = store.loadCaregiverStatus()
        if (st == null) {
            view.visibility = View.GONE
            return
        }
        val detail = st.channel + " · " + CaregiverAlert.formatTime(st.atMillis)
        val text = if (st.ok) s(R.string.settings_caregiverStatusSent, detail)
            else CaregiverDetails.status(false, st.reason, lang) + "\n" + detail
        if (view.text.toString() != text) view.text = text
        view.setTextColor(if (st.ok) palette.accent else palette.danger)
        view.visibility = View.VISIBLE
    }

    private fun requestCaregiverEnable(key: String) {
        // The switch has already flipped visually; show the saved (off) state until confirmed.
        rebuildSettings()
        caregiverDialog?.dismiss()
        if (key == "caregiverTelegramEnabled" &&
            (store.caregiverTelegramToken.isBlank() || settings.caregiverTelegramChatId.isBlank())
        ) {
            setupTelegramBeforePreview()
            return
        }
        showCaregiverPreview(key)
    }

    private fun setupTelegramBeforePreview() {
        val content = dialogCard()
        content.addView(tv(s(R.string.cg_setup), 1.3f, true, palette.ink, Gravity.START))
        content.addView(tv(s(R.string.settings_caregiverTelegramGuide), 0.92f, false, palette.inkSoft, Gravity.START).apply {
            layoutParams = lp(top = 10f, bottom = 12f)
        })
        content.addView(tv(s(R.string.settings_caregiverTelegramToken), 0.95f, true, palette.ink, Gravity.START))
        val token = EditText(this).apply {
            hint = s(R.string.settings_caregiverTelegramTokenHint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(store.caregiverTelegramToken)
            styleInput(this, 1f)
        }
        content.addView(token, lp(top = 4f, bottom = 12f))
        content.addView(tv(s(R.string.settings_caregiverTelegramChatId), 0.95f, true, palette.ink, Gravity.START))
        val chat = EditText(this).apply {
            hint = s(R.string.settings_caregiverTelegramChatIdHint)
            inputType = InputType.TYPE_CLASS_TEXT
            setText(settings.caregiverTelegramChatId)
            styleInput(this, 1f)
        }
        content.addView(chat, lp(top = 4f, bottom = 10f))
        content.addView(button(s(R.string.settings_caregiverFindChat), Btn.PERI) {
            val tok = token.text.toString().trim()
            if (tok.isEmpty()) {
                toast(s(R.string.settings_caregiverTokenMissing))
            } else {
                toast(s(R.string.settings_caregiverFindingChat))
                Thread {
                    val (found, _) = CaregiverAlert.findTelegramChatId(tok)
                    runOnUiThread {
                        if (!isFinishing && !isDestroyed) {
                            if (found != null) {
                                chat.setText(found)
                                toast(s(R.string.settings_caregiverChatFound))
                            } else {
                                toast(s(R.string.settings_caregiverChatNotFound))
                            }
                        }
                    }
                }.start()
            }
        }, lp(bottom = 10f))
        val dialog = cardDialog(content, scrollable = true)
        content.addView(hugeButton(s(R.string.cg_next), Btn.PRIMARY) {
            val normalized = settings.update("caregiverTelegramChatId", chat.text.toString()).caregiverTelegramChatId
            val tok = token.text.toString().trim()
            if (tok.isEmpty() || normalized.isEmpty()) {
                toast(s(R.string.cg_required))
            } else {
                store.caregiverTelegramToken = tok
                settings = settings.update("caregiverTelegramChatId", normalized)
                store.saveSettings(settings)
                dialog.dismiss()
                showCaregiverPreview("caregiverTelegramEnabled")
            }
        }, lp(top = 8f))
        content.addView(button(s(R.string.common_cancel), Btn.GHOST) { dialog.dismiss() }, lp(top = 8f))
        caregiverDialog = dialog
        dialog.show()
    }

    private fun showCaregiverPreview(key: String) {
        val token = store.caregiverTelegramToken
        val chatId = settings.caregiverTelegramChatId
        val topic = if (settings.caregiverNtfyTopic.length >= CaregiverAlert.MIN_NTFY_TOPIC_LENGTH) {
            settings.caregiverNtfyTopic
        } else if (key == "caregiverNtfyEnabled") {
            CaregiverAlert.generateNtfyTopic()
        } else {
            settings.caregiverNtfyTopic
        }
        val telegram = key == "caregiverTelegramEnabled" ||
            (key == "caregiverEnabled" && settings.caregiverTelegramEnabled && token.isNotBlank() && chatId.isNotBlank())
        val ntfy = key == "caregiverNtfyEnabled" ||
            (key == "caregiverEnabled" && settings.caregiverNtfyEnabled && topic.length >= CaregiverAlert.MIN_NTFY_TOPIC_LENGTH)
        val preview = CaregiverDetails.preview(store.loadReminders(), lang, telegram, chatId, ntfy, topic)

        val content = dialogCard()
        content.addView(tv(s(R.string.cg_previewTitle), 1.3f, true, palette.ink, Gravity.START))
        if (preview.destinations.isEmpty()) {
            content.addView(tv(s(R.string.cg_none), 1.05f, false, palette.ink, Gravity.START).apply {
                layoutParams = lp(top = 14f)
            })
        } else {
            content.addView(tv(s(R.string.cg_to), 0.95f, true, palette.accent, Gravity.START).apply {
                layoutParams = lp(top = 16f, bottom = 4f)
            })
            for (destination in preview.destinations) {
                content.addView(tv(destination, 1.08f, true, palette.ink, Gravity.START).apply {
                    textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                    layoutParams = lp(bottom = 4f)
                })
            }
            content.addView(tv(s(R.string.cg_message), 0.95f, true, palette.accent, Gravity.START).apply {
                layoutParams = lp(top = 12f, bottom = 4f)
            })
            content.addView(tv(preview.message, 1.12f, false, palette.ink, Gravity.START).apply {
                textDirection = View.TEXT_DIRECTION_FIRST_STRONG
                setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
                background = Ui.solid(this@SettingsActivity, palette.bg2, 14f, 1f, palette.line)
            })
            if (ntfy) {
                content.addView(tv(
                    (if (lang == "ar") "عنوان إشعار ntfy: " else "ntfy notification title: ") + "Nseet Caregiver Alert",
                    0.9f, false, palette.inkSoft, Gravity.START,
                ).apply { layoutParams = lp(top = 6f) })
            }
            content.addView(tv(s(R.string.cg_when, settings.caregiverDelayMin.toString()), 0.96f, false, palette.ink, Gravity.START).apply {
                layoutParams = lp(top = 12f)
            })
            if (preview.example) {
                content.addView(tv(s(R.string.cg_sample), 0.9f, false, palette.inkSoft, Gravity.START).apply {
                    layoutParams = lp(top = 8f)
                })
            }
            content.addView(tv(s(R.string.cg_privacy), 0.9f, false, palette.inkSoft, Gravity.START).apply {
                layoutParams = lp(top = 8f)
            })
            if (ntfy) {
                content.addView(tv(s(R.string.cg_ntfyPublic), 0.9f, false, palette.inkSoft, Gravity.START).apply {
                    layoutParams = lp(top = 8f)
                })
            }
            if (key != "caregiverEnabled" && !settings.caregiverEnabled) {
                content.addView(tv(s(R.string.cg_masterOff), 0.95f, true, palette.ink, Gravity.START).apply {
                    layoutParams = lp(top = 8f)
                })
            }
        }
        content.addView(tv(
            (if (lang == "ar") "رسالة الاختبار: " else "Test message: ") + CaregiverAlert.testMessage(lang),
            0.86f, false, palette.inkSoft, Gravity.START,
        ).apply {
            layoutParams = lp(top = 8f)
            visibility = if (preview.destinations.isEmpty()) View.GONE else View.VISIBLE
        })
        val dialog = cardDialog(content, scrollable = true)
        content.addView(hugeButton(s(R.string.cg_confirm), Btn.PRIMARY) {
            if (telegram) CaregiverConsent.approve(this, "telegram", CaregiverConsent.telegramKey(token, chatId))
            if (ntfy) {
                settings = settings.update("caregiverNtfyTopic", topic)
                CaregiverConsent.approve(this, "ntfy", CaregiverConsent.ntfyKey(topic))
            }
            dialog.dismiss()
            caregiverConfirmed = true
            try {
                changeSetting(key, true)
            } finally {
                caregiverConfirmed = false
            }
        }, lp(top = 18f))
        content.addView(button(s(R.string.common_cancel), Btn.GHOST) { dialog.dismiss() }, lp(top = 8f))
        caregiverDialog = dialog
        dialog.show()
    }

    private fun changeSetting(key: String, value: Any) {
        if (!caregiverConfirmed && value == true &&
            key in listOf("caregiverEnabled", "caregiverTelegramEnabled", "caregiverNtfyEnabled")
        ) {
            requestCaregiverEnable(key)
            return
        }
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
            "defaultDuration", "feedbackMode", "durationControl", "voiceAnimation", "recordGuidance", "knobSound", "caregiverEnabled", "caregiverDelayMin", "caregiverTelegramEnabled", "caregiverNtfyEnabled" -> {
                if (key == "caregiverNtfyEnabled" && value == true && settings.caregiverNtfyTopic.length < CaregiverAlert.MIN_NTFY_TOPIC_LENGTH) {
                    settings = settings.update("caregiverNtfyTopic", CaregiverAlert.generateNtfyTopic())
                    store.saveSettings(settings)
                }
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
        UndoDeletes.init(this).discard()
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
