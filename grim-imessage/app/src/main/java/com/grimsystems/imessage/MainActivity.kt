package com.grimsystems.imessage

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF080B12)
private val Panel = Color(0xCC182131)
private val Blue = Color(0xFF1687FF)
private val Muted = Color(0xFF9BAAC0)

data class ThreadItem(val number: String, val preview: String, val time: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GrimMessagesApp() }
    }
}

@Composable
private fun GrimMessagesApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var number by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var status by remember { mutableStateOf("SMS setup required") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        status = if (result[Manifest.permission.SEND_SMS] == true) "SMS permission granted" else "Allow SMS to send messages"
    }

    fun requestSms() {
        permissionLauncher.launch(arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS))
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Blue, onBackground = Color.White,
        onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF14263D), Ink, Color(0xFF071B1A))))) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("GRIM", color = Color(0xFF66E6B2), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                        Text(if (active) "Messages" else "iMessage", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(shape = CircleShape, color = Color(0x332C9DFF), modifier = Modifier.size(48.dp).clickable { active = false }) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Edit, null, tint = Color.White) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Surface(shape = RoundedCornerShape(22.dp), color = Panel, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("SMS • ANDROID", color = Color(0xFF79B8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text(status, color = Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { requestSms() }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Enable SMS permissions")
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (active) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { active = false }) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
                        Column {
                            Text(number, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                            Text("SMS conversation", color = Muted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(sent) { item ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Surface(color = Blue, shape = RoundedCornerShape(18.dp, 18.dp, 5.dp, 18.dp)) {
                                    Text(item.second, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
                        OutlinedTextField(value = draft, onValueChange = { draft = it }, placeholder = { Text("iMessage or SMS") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp))
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = {
                            val msg = draft.trim()
                            if (number.isBlank() || msg.isBlank()) return@IconButton
                            if (context.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                                requestSms()
                            } else {
                                try {
                                    val manager = if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java) else SmsManager.getDefault()
                                    manager.sendTextMessage(number, null, msg, null, null)
                                    sent = sent + (number to msg)
                                    draft = ""
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Could not send SMS: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }) { Icon(Icons.Default.Send, "Send", tint = Blue) }
                    }
                } else {
                    Text("RECENT", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(10.dp))
                    Surface(color = Panel, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Start a conversation", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Text("Enter a phone number to send a real SMS. Internet chat is not connected in this build.", color = Muted, fontSize = 13.sp)
                            OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Phone number") }, placeholder = { Text("+233…") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                            Button(onClick = { if (number.isNotBlank()) active = true }, enabled = number.isNotBlank(), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                                Text("Open conversation")
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("GRIM SYSTEMS  •  LIQUID GLASS MESSAGING", color = Color(0xFF6E8B9F), fontSize = 9.sp, letterSpacing = 1.5.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp))
                }
            }
        }
    }
}
