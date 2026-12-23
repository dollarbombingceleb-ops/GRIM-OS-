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

class GrimKeyboardService : InputMethodService() {
    private var symbols=false
    private var shifted=false
    private var caps=false
    private var dark=false
    private lateinit var board: LinearLayout
    private val rowsLetters=listOf(listOf("q","w","e","r","t","y","u","i","o","p"),listOf("a","s","d","f","g","h","j","k","l"),listOf("⇧","z","x","c","v","b","n","m","⌫"))
    private val rowsSymbols=listOf(listOf("1","2","3","4","5","6","7","8","9","0"),listOf("@","#","$","%","&","-","+","(",")","/"),listOf("= /","*","\"","' ",":",";","!","?","⌫"))
    private fun dp(v:Int)= (v*resources.displayMetrics.density).toInt()
    private fun bg(color:Int,r:Int=9)=GradientDrawable().apply { setColor(color); cornerRadius=dp(r).toFloat() }
    private fun key(text:String,weight:Float,action:()->Unit):TextView=TextView(this).apply {
        this.text=text; textSize=if(text.length==1 && text[0].isLetter()) 22f else 16f
        gravity=Gravity.CENTER; setTextColor(if(dark) Color.WHITE else Color.rgb(35,39,38))
        typeface=Typeface.create("sans-serif",Typeface.NORMAL)
        background=bg(if(text=="⇧"||text=="⌫"||text=="123"||text=="#+="||text=="return"||text=="?123") {
            if(dark) Color.rgb(76,81,82) else Color.rgb(174,181,181)
        } else if(dark) Color.rgb(67,72,73) else Color.WHITE)
        elevation=dp(1).toFloat()
        layoutParams=LinearLayout.LayoutParams(0,dp(48),weight).apply { setMargins(dp(2),dp(3),dp(2),dp(3)) }
        setOnClickListener { action() }
    }
    override fun onCreateInputView():View {
        dark=getSharedPreferences("grim_keyboard",MODE_PRIVATE).getBoolean("dark",false)
        board=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(3),dp(5),dp(3),dp(5)); setBackgroundColor(if(dark) Color.rgb(39,43,44) else Color.rgb(211,216,216)) }
        render()
        return board
    }
    private fun row(parent:LinearLayout,weight:Float=1f)=LinearLayout(this).apply {
        orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER
        layoutParams=LinearLayout.LayoutParams(-1,dp(52)).apply { bottomMargin=dp(1) }
        parent.addView(this)
    }
    private fun addLetters(target:LinearLayout,items:List<String>) {
        items.forEach { item ->
            val w=if(item=="⇧"||item=="⌫") 1.45f else 1f
            target.addView(key(if(shifted||caps) item.uppercase() else item,w) {
                when(item) {
                    "⇧" -> { if(shifted) caps=!caps; shifted=!shifted; render() }
                    "⌫" -> currentInputConnection?.deleteSurroundingText(1,0)
                    else -> { currentInputConnection?.commitText(if(shifted||caps) item.uppercase() else item,1); if(shifted&&!caps){shifted=false;render()} }
                }
            })
        }
    }
    private fun render() {
        board.removeAllViews()
        val top=row(board); listOf("◉","", "","").forEachIndexed { i,s ->
            if(i==0) top.addView(key("☷",1f){ requestHideSelf(0) })
            else if(i==1) top.addView(key("✨",1f){ currentInputConnection?.commitText(" ",1) })
            else if(i==2) top.addView(key("•",1f){ currentInputConnection?.commitText(" ",1) })
            else top.addView(key("⌄",1f){ requestHideSelf(0) })
        }
        val layout=if(symbols) rowsSymbols else rowsLetters
        layout.forEachIndexed { index,items ->
            val r=row(board)
            if(index==1 && !symbols) { r.addView(View(this),LinearLayout.LayoutParams(dp(10),1)) }
            addLetters(r,items)
            if(index==1 && !symbols) { r.addView(View(this),LinearLayout.LayoutParams(dp(10),1)) }
        }
        val bottom=row(board)
        bottom.addView(key(if(symbols) "ABC" else "?123",1.5f){ symbols=!symbols;render() })
        bottom.addView(key("☺",1.15f){ currentInputConnection?.commitText("😊",1) })
        bottom.addView(key(",",0.8f){ currentInputConnection?.commitText(",",1) })
        bottom.addView(key("English",4f){ switchToNextInputMethod(false) })
        bottom.addView(key(".",0.8f){ currentInputConnection?.commitText(".",1) })
        bottom.addView(key("return",1.5f){
            val info=currentInputEditorInfo
            val action=info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if(action==EditorInfo.IME_ACTION_DONE||action==EditorInfo.IME_ACTION_GO||action==EditorInfo.IME_ACTION_SEARCH||action==EditorInfo.IME_ACTION_SEND) currentInputConnection?.performEditorAction(action)
            else currentInputConnection?.commitText("\n",1)
        })
    }
    override fun onStartInputView(info:EditorInfo?,restarting:Boolean) {
        super.onStartInputView(info,restarting)
        if(::board.isInitialized) render()
    }
}
