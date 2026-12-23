package com.grimsystems.ioskeyboard

import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.FrameLayout

class GrimKeyboardService : InputMethodService() {
    private var symbols = false
    private var shifted = true
    private var caps = false
    private var dark = false
    private lateinit var board: LinearLayout

    private val letters = listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("⇧","z","x","c","v","b","n","m","⌫")
    )
    private val numbers = listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("@","#","$","%","&","-","+","(",")","/"),
        listOf("= /","*","\"","' ",":",";","!","?","⌫")
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun shape(color: Int, radius: Int = 6) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }
    private val backgroundColor get() = if (dark) Color.rgb(28,28,30) else Color.rgb(209,212,218)
    private val keyColor get() = if (dark) Color.rgb(58,58,60) else Color.WHITE
    private val modifierColor get() = if (dark) Color.rgb(82,82,86) else Color.rgb(174,179,188)
    private val textColor get() = if (dark) Color.WHITE else Color.rgb(25,27,31)

    private fun makeKey(label: String, weight: Float, modifier: Boolean = false, size: Float = 22f, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = label
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(if (modifier) textColor else textColor)
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            background = shape(if (modifier) modifierColor else keyColor, 5)
            elevation = dp(if (modifier) 0 else 1).toFloat()
            layoutParams = LinearLayout.LayoutParams(0, dp(48), weight).apply {
                setMargins(dp(2), dp(3), dp(2), dp(3))
            }
            setOnClickListener { action() }
        }
    }

    private fun makeRow(parent: LinearLayout, height: Int = 54): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(-1, dp(height))
            parent.addView(this)
        }
    }

    override fun onCreateInputView(): View {
        dark = getSharedPreferences("grim_keyboard", MODE_PRIVATE).getBoolean("dark", false)
        board = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(3), dp(2), dp(2))
            setBackgroundColor(backgroundColor)
        }
        render()
        return board
    }

    private fun suggestionBar() {
        val bar = makeRow(board, 38)
        val suggestions = listOf(" ", " ", " ")
        suggestions.forEachIndexed { index, _ ->
            val cell = TextView(this).apply {
                text = when (index) { 0 -> " "; 1 -> " "; else -> " " }
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            }
            bar.addView(cell)
            if (index < 2) {
                val divider = View(this).apply {
                    setBackgroundColor(if (dark) Color.rgb(75,75,78) else Color.rgb(185,188,194))
                    layoutParams = LinearLayout.LayoutParams(dp(1), dp(23))
                }
                bar.addView(divider)
            }
        }
    }

    private fun addLetterRow(parent: LinearLayout, row: List<String>, rowIndex: Int) {
        if (rowIndex == 1 && !symbols) parent.addView(View(this), LinearLayout.LayoutParams(dp(12), 1))
        row.forEach { item ->
            val isModifier = item == "⇧" || item == "⌫"
            val weight = if (isModifier) 1.45f else 1f
            val label = if (!symbols && item.length == 1 && item[0].isLetter() && (shifted || caps)) item.uppercase() else item
            parent.addView(makeKey(label, weight, isModifier, if (item.length == 1 && item[0].isLetter()) 22f else 19f) {
                when (item) {
                    "⇧" -> {
                        if (shifted) caps = !caps
                        shifted = !shifted
                        render()
                    }
                    "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                    else -> {
                        currentInputConnection?.commitText(if (!symbols && (shifted || caps)) item.uppercase() else item, 1)
                        if (shifted && !caps) { shifted = false; render() }
                    }
                }
            })
        }
        if (rowIndex == 1 && !symbols) parent.addView(View(this), LinearLayout.LayoutParams(dp(12), 1))
    }

    private fun render() {
        if (!::board.isInitialized) return
        board.removeAllViews()
        suggestionBar()

        val rows = if (symbols) numbers else letters
        rows.forEachIndexed { index, values ->
            val r = makeRow(board, 54)
            addLetterRow(r, values, index)
        }

        val bottom = makeRow(board, 55)
        bottom.addView(makeKey(if (symbols) "ABC" else "123", 1.35f, true, 16f) {
            symbols = !symbols
            shifted = !symbols
            render()
        })
        bottom.addView(makeKey("☺", 1.1f, true, 20f) {
            currentInputConnection?.commitText("😊", 1)
        })
        bottom.addView(makeKey("space", 4.25f, false, 16f) {
            currentInputConnection?.commitText(" ", 1)
            if (shifted && !caps) { shifted = false; render() }
        })
        bottom.addView(makeKey(returnLabel(), 1.45f, true, 16f) {
            val info = currentInputEditorInfo
            val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if (action == EditorInfo.IME_ACTION_DONE || action == EditorInfo.IME_ACTION_GO ||
                action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_SEND ||
                action == EditorInfo.IME_ACTION_NEXT) {
                currentInputConnection?.performEditorAction(action)
            } else {
                currentInputConnection?.commitText("\n", 1)
            }
        })

        val footer = makeRow(board, 30)
        footer.addView(makeKey("◎", 1f, false, 19f) {
            switchToNextInputMethod(false)
        }.apply { background = shape(backgroundColor, 0); elevation = 0f })
        footer.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        footer.addView(makeKey("🎙", 1f, false, 17f) {
            // Dictation requires a system voice-input service; leave the control visually native.
        }.apply { background = shape(backgroundColor, 0); elevation = 0f })
    }

    private fun returnLabel(): String {
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        return when (action) {
            EditorInfo.IME_ACTION_GO -> "go"
            EditorInfo.IME_ACTION_SEARCH -> "search"
            EditorInfo.IME_ACTION_SEND -> "send"
            EditorInfo.IME_ACTION_NEXT -> "next"
            EditorInfo.IME_ACTION_DONE -> "done"
            else -> "return"
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::board.isInitialized) render()
    }
}