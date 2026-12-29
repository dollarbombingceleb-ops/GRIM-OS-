package com.grimsystems.imessage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KeyGlass = Color(0xE8DDE5E1)
private val KeyInk = Color(0xFF18231E)
private val KeyboardGlass = Color(0xD91D2925)

@Composable
fun GrimFrostKeyboard(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    var shifted by remember { mutableStateOf(true) }
    var symbols by remember { mutableStateOf(false) }
    var emoji by remember { mutableStateOf(false) }
    val letters = if (symbols) listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("@","#","$","&","*","-","+","(",")","/"),
        listOf("=","_","\\",";",":","'","\"","?","!","'")
    ) else listOf(
        listOf("q","w","e","r","t","y","u","i","o","p"),
        listOf("a","s","d","f","g","h","j","k","l"),
        listOf("z","x","c","v","b","n","m")
    )
    Column(
        Modifier.fillMaxWidth()
            .background(KeyboardGlass, RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp))
            .border(1.dp, Color.White.copy(alpha = .22f), RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp))
            .padding(start = 5.dp, end = 5.dp, top = 11.dp, bottom = 9.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (emoji) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("😀","😂","🥰","😍","😭","🔥","❤️","👍","🙏","✨").forEach { face ->
                    FrostKey(face, Modifier.weight(1f)) { onValueChange(value + face) }
                }
            }
        } else {
            letters.forEachIndexed { index, row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = if (index == 1) 13.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (index == 2 && !symbols) {
                        FrostKey(if (shifted) "⇧" else "↑", Modifier.weight(1.35f), dark = true) { shifted = !shifted }
                    }
                    row.forEach { key ->
                        FrostKey(if (!symbols && shifted) key.uppercase() else key, Modifier.weight(1f)) {
                            onValueChange(value + if (!symbols && shifted) key.uppercase() else key)
                            if (!symbols) shifted = false
                        }
                    }
                    if (index == 2) {
                        FrostKey("⌫", Modifier.weight(1.35f), dark = true) {
                            if (value.isNotEmpty()) onValueChange(value.dropLast(1))
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            FrostKey(if (symbols) "ABC" else "123", Modifier.weight(1.25f), dark = true) { symbols = !symbols; emoji = false }
            FrostKey("☺", Modifier.weight(1f), dark = true) { emoji = !emoji }
            FrostKey("English", Modifier.weight(1.1f), dark = true) { shifted = true }
            FrostKey("space", Modifier.weight(4.2f)) { onValueChange(value + " ") }
            FrostKey("return", Modifier.weight(1.45f), dark = true) { onSend() }
        }
    }
}

@Composable
private fun FrostKey(label: String, modifier: Modifier = Modifier, dark: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier.height(43.dp)
            .background(
                if (dark) Brush.verticalGradient(listOf(Color(0xFF65746C), Color(0xFF39463F)))
                else Brush.verticalGradient(listOf(Color(0xFFF8FBF9), Color(0xFFD4DDD8))),
                RoundedCornerShape(7.dp)
            )
            .border(0.7.dp, Color.White.copy(alpha = .65f), RoundedCornerShape(7.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (dark) Color.White else KeyInk, fontSize = if (label.length > 4) 11.sp else 18.sp, fontWeight = FontWeight.Medium)
    }
}
