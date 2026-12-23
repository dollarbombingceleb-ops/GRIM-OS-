package com.grimsystems.ioskeyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import android.widget.GridLayout

class GrimKeyboardService : InputMethodService() {
    private enum class Page { LETTERS, NUMBERS, SYMBOLS, EMOJI }
    private var page = Page.LETTERS
    private var shift = false
    private var caps = false
    private var lastShift = 0L
    private var lastSpace = 0L
    private var word = ""
    private var dark = false
    private lateinit var root: LinearLayout

    private val letters = listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("⇧","z","x","c","v","b","n","m","⌫")
    )
    private val numbers = listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("@","#","$","%","&","-","+","(",")","/"),
        listOf("=\\<","*","\"","' ",":",";","!","?","⌫")
    )
    private val symbols = listOf(
        listOf("[","]","{","}","#","%","^","*","+","="),
        listOf("_","\\\\","|","~","<",">","€","£","¥","•"),
        listOf("123",".",",","?","!","'","⌫")
    )
    private val accents = mapOf(
        "a" to listOf("á","à","â","ä","æ","ã","å"), "e" to listOf("é","è","ê","ë"),
        "i" to listOf("í","ì","î","ï"), "o" to listOf("ó","ò","ô","ö","œ","õ"),
        "u" to listOf("ú","ù","û","ü"), "c" to listOf("ç"), "n" to listOf("ñ")
    )
    private val corrections = mapOf("teh" to listOf("the","tech"), "helo" to listOf("hello","help"),
        "thier" to listOf("their","there"), "dont" to listOf("don't","done"),
        "im" to listOf("I'm","in"), "youre" to listOf("you're","your"), "wht" to listOf("what","why"))

    private fun dp(n:Int) = (n * resources.displayMetrics.density).toInt()
    private val bg get() = if (dark) Color.rgb(30,30,32) else Color.rgb(209,212,218)
    private val key get() = if (dark) Color.rgb(67,67,70) else Color.WHITE
    private val mod get() = if (dark) Color.rgb(49,49,52) else Color.rgb(174,179,188)
    private val ink get() = if (dark) Color.WHITE else Color.rgb(28,29,32)
    private fun shape(c:Int,r:Int=6) = GradientDrawable().apply { setColor(c); cornerRadius=dp(r).toFloat() }

    override fun onCreateInputView(): View {
        dark = getSharedPreferences("grim_keyboard", MODE_PRIVATE).getBoolean("dark", false)
        root = LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(3),dp(3),dp(3),dp(2))
            setBackgroundColor(bg)
        }
        draw()
        return root
    }

    private fun row(parent:LinearLayout,h:Int) = LinearLayout(this).apply {
        orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER
        layoutParams=LinearLayout.LayoutParams(-1,dp(h)); parent.addView(this)
    }

    private fun keyView(label:String,weight:Float,kind:Int=0,size:Float=22f,click:()->Unit,long:(()->Unit)?=null):TextView {
        return TextView(this).apply {
            text=label; gravity=Gravity.CENTER; textSize=size; setTextColor(ink)
            typeface=Typeface.create("sans-serif",Typeface.NORMAL)
            background=shape(if(kind==1) mod else if(kind==2) bg else key,6)
            elevation=if(kind==0) dp(1).toFloat() else 0f
            layoutParams=LinearLayout.LayoutParams(0,dp(48),weight).apply { setMargins(dp(2),dp(3),dp(2),dp(3)) }
            setOnClickListener { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); click() }
            if(long!=null) setOnLongClickListener { performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); long(); true }
        }
    }

    private fun draw() {
        if(!::root.isInitialized) return
        root.removeAllViews()
        if(page==Page.EMOJI) { drawEmoji(); return }
        suggestions()
        val rows=when(page) { Page.LETTERS->letters; Page.NUMBERS->numbers; else->symbols }
        rows.forEachIndexed { index, values ->
            val line=row(root,53)
            val inset=if(index==1 && page==Page.LETTERS) .45f else 0f
            if(inset>0) line.addView(View(this),LinearLayout.LayoutParams(0,1,inset))
            values.forEach { k ->
                val special=k in listOf("⇧","⌫","=\\<","123")
                val label=if(page==Page.LETTERS && k.length==1 && k[0].isLetter() && (shift||caps)) k.uppercase() else k
                line.addView(keyView(label,if(k=="⇧"||k=="⌫") 1.45f else 1f,if(special) 1 else 0,if(special) 18f else 22f,{
                    when(k) {
                        "⇧" -> toggleShift()
                        "⌫" -> { currentInputConnection?.deleteSurroundingText(1,0); word=word.dropLast(1); draw() }
                        "=\\<" -> { page=Page.SYMBOLS; draw() }
                        "123" -> { page=Page.NUMBERS; draw() }
                        else -> type(k)
                    }
                }, if(page==Page.LETTERS && k.length==1 && k[0].isLetter()) ({ showAccents(k) }) else null))
            }
            if(inset>0) line.addView(View(this),LinearLayout.LayoutParams(0,1,inset))
        }
        bottom()
        footer()
    }

    private val wordBank = listOf(
        "about","after","again","also","always","and","are","because","been","before","being","can","come","could","day","did","do","does","doing","down","even","every","feel","for","from","get","getting","give","going","good","great","had","has","have","he","her","here","how","I","if","in","into","is","it","just","know","like","make","me","more","most","my","need","new","no","not","now","of","on","one","only","or","our","out","people","please","really","right","see","she","so","some","something","still","take","tell","thank","that","the","their","them","then","there","these","they","thing","think","this","time","to","today","too","up","us","very","want","was","way","we","well","what","when","where","which","who","why","will","with","would","yes","you","your"
    )
    private val nextWords = mapOf(
        "how" to listOf("are","do","is"), "thank" to listOf("you","you!","you."), "see" to listOf("you","the","what"),
        "I" to listOf("am","will","can"), "i" to listOf("am","will","can"), "what" to listOf("is","do","about"),
        "are" to listOf("you","we","they"), "good" to listOf("morning","night","idea"),
        "have" to listOf("a","to","been"), "going" to listOf("to","on","back"), "want" to listOf("to","you","it"),
        "the" to listOf("best","same","first"), "can" to listOf("you","I","we")
    )

    private fun textBeforeCursor(): String =
        currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()

    private fun activeToken(before: String = textBeforeCursor()): String =
        before.takeLastWhile { it.isLetter() || it == 39.toChar() || it == '’' }

    private fun suggestionChoices(): List<String> {
        val before = textBeforeCursor()
        val token = activeToken(before)
        if (token.isNotEmpty()) {
            val fixed = corrections[token.lowercase()]
            if (fixed != null) return listOf(token, fixed[0], fixed[1])
            val matches = wordBank.filter { it.startsWith(token, true) && !it.equals(token, true) }
            if (matches.isNotEmpty()) return (listOf(token) + matches).distinct().take(3)
            return listOf(token, "", "")
        }
        val previous = before.trimEnd().split(Regex("\\s+")).lastOrNull().orEmpty()
        val predictions = nextWords[previous.lowercase()] ?: when {
            previous.endsWith("?") -> listOf("I","Yes","No")
            previous.endsWith(".") || previous.endsWith("!") -> listOf("I","The","And")
            previous.isNotEmpty() -> listOf("the","and","to")
            else -> listOf("The","I","You")
        }
        return predictions.take(3).let { it + List(3 - it.size) { "" } }
    }

    private fun acceptSuggestion(value: String) {
        if (value.isBlank()) return
        val before = textBeforeCursor()
        val token = activeToken(before)
        if (token.isNotEmpty()) {
            currentInputConnection?.deleteSurroundingText(token.length, 0)
            currentInputConnection?.commitText(value + " ", 1)
        } else {
            currentInputConnection?.commitText(value + " ", 1)
        }
        word = ""
        if (shift && !caps) shift = false
        draw()
    }

    private fun suggestions() {
        val line = row(root, 38)
        val opts = suggestionChoices()
        opts.forEachIndexed { i, value ->
            line.addView(TextView(this).apply {
                text = if (value.isBlank()) "" else if (i == 0 && activeToken().isNotBlank()) "“$value”" else value
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(ink)
                if (i == 1) setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                isClickable = value.isNotBlank()
                background = if (i == 1 && value.isNotBlank()) shape(if (dark) Color.rgb(55,55,59) else Color.rgb(238,239,242), 7) else null
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply {
                    setMargins(dp(2), dp(2), dp(2), dp(2))
                }
                setOnClickListener { acceptSuggestion(value) }
            })
            if (i < 2) line.addView(View(this).apply {
                setBackgroundColor(if (dark) Color.DKGRAY else Color.rgb(184,187,193))
                layoutParams = LinearLayout.LayoutParams(dp(1), dp(22))
            })
        }
    }

    private fun bottom() {
        val line=row(root,54)
        val first=when(page) { Page.LETTERS->"123"; Page.NUMBERS->"=\\<"; else->"ABC" }
        line.addView(keyView(first,1.25f,1,16f,{
            page=when(page) { Page.LETTERS->Page.NUMBERS; Page.NUMBERS->Page.SYMBOLS; else->Page.LETTERS }; draw()
        }))
        line.addView(keyView("☺",1.05f,1,21f,{ page=Page.EMOJI; draw() }))
        line.addView(keyView("",4.4f,0,16f,{
            val now=SystemClock.uptimeMillis()
            if(now-lastSpace<450) { currentInputConnection?.commitText(". ",1); lastSpace=0L }
            else { currentInputConnection?.commitText(" ",1); lastSpace=now }
            word=""; if(shift && !caps) shift=false; draw()
        }))
        line.addView(keyView(".",.9f,0,22f,{ type(".") }))
        line.addView(keyView(actionLabel(),1.4f,1,15f,{ pressReturn() }))
    }

    private fun footer() {
        val line=row(root,28)
        line.addView(keyView("🌐",1f,2,17f,{ try { switchToNextInputMethod(false) } catch(_:Exception) { requestShowSelf(0) } }))
        line.addView(View(this),LinearLayout.LayoutParams(0,1,1f))
        line.addView(keyView("⌄",1f,2,22f,{ requestHideSelf(0) }))
    }

    private fun drawEmoji() {
        val top=row(root,42)
        top.addView(keyView("ABC",1f,1,17f,{ page=Page.LETTERS; draw() }))
        top.addView(TextView(this).apply { text="Emoji"; gravity=Gravity.CENTER; textSize=17f; setTextColor(ink); layoutParams=LinearLayout.LayoutParams(0,-1,4f) })
        top.addView(keyView("⌫",1f,1,20f,{ currentInputConnection?.deleteSurroundingText(1,0) }))
        val scroll=ScrollView(this)
        val grid=GridLayout(this).apply { columnCount=8; setPadding(dp(4),dp(4),dp(4),dp(4)) }
        val faces="😀 😃 😄 😁 😆 😅 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 ☺️ 😚 😙 🥲 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🫢 🫣 🤫 🤔 🫡 🤐 🤨 😐 😑 😶 🫥 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 🫤 😟 🙁 ☹️ 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 🥱 😤 😡 😠 🤬 😈 👿 💀 ☠️ 💩 🤡 👻 👽 🤖 🎃".split(" ")
        faces.forEach { e -> grid.addView(TextView(this).apply {
            text=e; textSize=25f; gravity=Gravity.CENTER
            layoutParams=GridLayout.LayoutParams().apply { width=0; height=dp(45); columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f) }
            setOnClickListener { currentInputConnection?.commitText(e,1) }
        }) }
        scroll.addView(grid); root.addView(scroll,LinearLayout.LayoutParams(-1,dp(205))); footer()
    }

    private fun showAccents(base:String) {
        val chars=accents[base.lowercase()] ?: return
        val content=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; setPadding(dp(5),dp(4),dp(5),dp(4)); background=shape(if(dark) Color.DKGRAY else Color.WHITE,10) }
        val popup=PopupWindow(content,ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT,true)
        chars.forEach { c -> content.addView(TextView(this).apply {
            text=if(shift||caps) c.uppercase() else c; textSize=24f; gravity=Gravity.CENTER; setTextColor(ink); setPadding(dp(9),dp(7),dp(9),dp(7))
            setOnClickListener { currentInputConnection?.commitText(text,1); word+=c; popup.dismiss(); draw() }
        }) }
        popup.elevation=dp(8).toFloat()
        popup.showAtLocation(root,Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,0,dp(245))
    }

    private fun toggleShift() {
        val now=SystemClock.uptimeMillis()
        if(now-lastShift<450) { caps=true; shift=true }
        else if(caps) { caps=false; shift=false } else shift=!shift
        lastShift=now; draw()
    }

    private fun type(k:String) {
        val out=if(page==Page.LETTERS && (shift||caps)) k.uppercase() else k
        currentInputConnection?.commitText(out,1)
        if(page==Page.LETTERS && k.length==1 && k[0].isLetter()) word+=out.lowercase()
        else if(k in listOf(". ",",","!","?",";",":")) word=""
        if(shift && !caps) shift=false
        draw()
    }

    private fun actionLabel() = when(currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
        EditorInfo.IME_ACTION_GO->"go"; EditorInfo.IME_ACTION_SEARCH->"search"; EditorInfo.IME_ACTION_SEND->"send"
        EditorInfo.IME_ACTION_NEXT->"next"; EditorInfo.IME_ACTION_DONE->"done"; else->"return"
    }
    private fun pressReturn() {
        val a=currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if(a in listOf(EditorInfo.IME_ACTION_GO,EditorInfo.IME_ACTION_SEARCH,EditorInfo.IME_ACTION_SEND,EditorInfo.IME_ACTION_NEXT,EditorInfo.IME_ACTION_DONE))
            currentInputConnection?.performEditorAction(a) else currentInputConnection?.commitText("\n",1)
    }
    override fun onStartInputView(info:EditorInfo?,restarting:Boolean) {
        super.onStartInputView(info,restarting); page=Page.LETTERS; shift=false; caps=false; word=""
        if(::root.isInitialized) draw()
    }
}
