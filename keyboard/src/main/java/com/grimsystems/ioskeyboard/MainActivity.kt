package com.grimsystems.ioskeyboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private val bg = Color.rgb(7, 15, 12)
    private val green = Color.rgb(24, 218, 151)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(radius: Int, color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), Color.argb(35,255,255,255)) }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text=value; textSize=size; setTextColor(color); gravity=Gravity.CENTER
        if (bold) typeface=Typeface.DEFAULT_BOLD
    }
    private fun action(text: String, filled: Boolean, run: () -> Unit) = Button(this).apply {
        this.text=text; isAllCaps=false; textSize=15f; setTextColor(if(filled) Color.rgb(4,25,17) else Color.WHITE)
        background=panel(18, if(filled) green else Color.rgb(24,35,30)); setOnClickListener { run() }
        layoutParams=LinearLayout.LayoutParams(-1,dp(54)).apply { bottomMargin=dp(12) }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=bg; window.navigationBarColor=bg
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(24),dp(28),dp(24),dp(20)); setBackgroundColor(bg) }
        val scroll=android.widget.ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        val logo=TextView(this).apply {
            text="G"; textSize=48f; typeface=Typeface.create("sans-serif-black",Typeface.BOLD); setTextColor(green)
            gravity=Gravity.CENTER; background=panel(28,Color.rgb(16,45,34))
            layoutParams=LinearLayout.LayoutParams(dp(94),dp(94)).apply { gravity=Gravity.CENTER_HORIZONTAL; bottomMargin=dp(20) }
        }
        root.addView(logo)
        root.addView(label("GRIM iOS KEYBOARD",23f,Color.WHITE,true).apply { letterSpacing=.08f })
        root.addView(label("The iPhone typing experience on Android.",14f,Color.LTGRAY).apply { setPadding(0,dp(8),0,dp(24)) })
        val preview=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; background=panel(24,Color.rgb(25,31,29)); setPadding(dp(14),dp(14),dp(14),dp(14)); layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(24) } }
        preview.addView(label("Keyboard preview",13f,green,true).apply { gravity=Gravity.START; setPadding(dp(4),0,0,dp(12)) })
        listOf("Q W E R T Y U I O P","A S D F G H J K L","⇧  Z X C V B N M  ⌫","123       English       return").forEach { line ->
            preview.addView(label(line,if(line.startsWith("123")) 13f else 16f,Color.WHITE,true).apply {
                background=panel(10,Color.rgb(65,70,68)); setPadding(dp(5),dp(12),dp(5),dp(12))
                layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(5) }
            })
        }
        root.addView(preview)
        root.addView(action("1  Enable GRIM Keyboard",true) { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) })
        root.addView(action("2  Select as default keyboard",false) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        root.addView(label("Appearance",16f,Color.WHITE,true).apply { gravity=Gravity.START; setPadding(0,dp(14),0,dp(10)) })
        root.addView(action("Toggle light / dark keyboard",false) {
            val p=getSharedPreferences("grim_keyboard",MODE_PRIVATE)
            p.edit().putBoolean("dark",!p.getBoolean("dark",false)).apply()
        })
        root.addView(label("Privacy first • Text stays on your device",12f,Color.rgb(145,164,155)).apply { setPadding(0,dp(12),0,0) })
    }
}
