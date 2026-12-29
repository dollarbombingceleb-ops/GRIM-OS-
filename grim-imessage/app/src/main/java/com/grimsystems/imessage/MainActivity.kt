package com.grimsystems.imessage

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import android.telephony.SmsManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private val Night = Color(0xFF07100D)
private val Glass = Color(0xB91B3028)
private val Emerald = Color(0xFF65E6AE)
private val Blue = Color(0xFF1687FF)
private val Soft = Color(0xFF9DB5A8)

data class SmsThread(val address: String, val body: String, val date: Long, val threadId: Long, val unread: Boolean)
data class SmsMessage(val address: String, val body: String, val date: Long, val type: Int)

class MainActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GrimMessagesApp(resumeTick) }
    }
    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

private fun isDefaultSms(context: android.content.Context): Boolean =
    Telephony.Sms.getDefaultSmsPackage(context) == context.packageName

@Suppress("DEPRECATION")
private fun smsManager(context: android.content.Context): SmsManager =
    if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java) else SmsManager.getDefault()

private fun requestDefaultSms(activity: ComponentActivity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = activity.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
            activity.startActivityForResult(roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS), 4102)
        }
    } else {
        val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
        intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, activity.packageName)
        activity.startActivityForResult(intent, 4102)
    }
}

private suspend fun loadThreads(context: android.content.Context): List<SmsThread> = withContext(Dispatchers.IO) {
    val result = LinkedHashMap<String, SmsThread>()
    val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.THREAD_ID, Telephony.Sms.READ)
    val cursor: Cursor? = context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, Telephony.Sms.DATE + " DESC")
    cursor?.use {
        val addressCol = it.getColumnIndex(Telephony.Sms.ADDRESS)
        val bodyCol = it.getColumnIndex(Telephony.Sms.BODY)
        val dateCol = it.getColumnIndex(Telephony.Sms.DATE)
        val threadCol = it.getColumnIndex(Telephony.Sms.THREAD_ID)
        val readCol = it.getColumnIndex(Telephony.Sms.READ)
        while (it.moveToNext()) {
            val address = if (addressCol >= 0) it.getString(addressCol) else null
            if (address.isNullOrBlank() || result.containsKey(address)) continue
            result[address] = SmsThread(
                address,
                if (bodyCol >= 0) it.getString(bodyCol).orEmpty() else "",
                if (dateCol >= 0) it.getLong(dateCol) else 0L,
                if (threadCol >= 0) it.getLong(threadCol) else -1L,
                readCol >= 0 && it.getInt(readCol) == 0
            )
        }
    }
    result.values.toList()
}

private suspend fun loadMessages(context: android.content.Context, address: String): List<SmsMessage> = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.update(Telephony.Sms.CONTENT_URI, android.content.ContentValues().apply { put(Telephony.Sms.READ, 1); put(Telephony.Sms.SEEN, 1) }, "${Telephony.Sms.ADDRESS}=? AND ${Telephony.Sms.TYPE}=?", arrayOf(address, Telephony.Sms.MESSAGE_TYPE_INBOX.toString()))
    } catch (_: Exception) { }
    val result = mutableListOf<SmsMessage>()
    val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE)
    val cursor = context.contentResolver.query(
        Telephony.Sms.CONTENT_URI, projection, "${Telephony.Sms.ADDRESS}=?", arrayOf(address), Telephony.Sms.DATE + " ASC"
    )
    cursor?.use {
        while (it.moveToNext()) result += SmsMessage(
            it.getString(0).orEmpty(), it.getString(1).orEmpty(), it.getLong(2), it.getInt(3)
        )
    }
    result
}

@Composable
private fun GrimMessagesApp(resumeTick: Int) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = context as? ComponentActivity
    var threads by remember { mutableStateOf(emptyList<SmsThread>()) }
    var messages by remember { mutableStateOf(emptyList<SmsMessage>()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var number by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    val defaultSms = isDefaultSms(context)

    LaunchedEffect(resumeTick, refresh, selected) {
        loading = true
        if (defaultSms) {
            threads = loadThreads(context)
            selected?.let { messages = loadMessages(context, it) }
        }
        loading = false
    }

    fun openThread(address: String) {
        selected = address
        number = address
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Glass, primary = Emerald, onPrimary = Night,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF173C2D), Night, Color(0xFF071B18))))) {
            Column(Modifier.fillMaxSize().padding(horizontal = 17.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("GRIM SYSTEMS", color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                        Text(if (selected == null) "Messages" else "Conversation", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        IconButton(onClick = { refresh++ }) { Icon(Icons.Default.Refresh, "Refresh messages", tint = Color.White) }
                        IconButton(onClick = { selected = null; number = ""; draft = "" }) {
                            Icon(Icons.Default.Edit, "New message", tint = Emerald)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (!defaultSms) {
                    Surface(shape = RoundedCornerShape(22.dp), color = Glass, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(17.dp)) {
                            Text("MAKE GRIM YOUR SMS APP", color = Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                            Spacer(Modifier.height(7.dp))
                            Text("To read incoming texts and keep your inbox in sync, Android must set GRIM iMessage as the default SMS app.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { activity?.let { requestDefaultSms(it) } }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) {
                                Text("Set as default SMS app")
                            }
                        }
                    }
                    Spacer(Modifier.height(15.dp))
                }
                if (selected == null) {
                    Text("YOUR CONVERSATIONS", color = Soft, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(9.dp))
                    if (threads.isEmpty()) {
                        Surface(color = Glass, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().weight(1f)) {
                            Column(Modifier.padding(19.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(if (!defaultSms) "Your inbox is waiting" else "No messages yet", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                                Text(if (!defaultSms) "Choose GRIM as your default SMS app to load your existing conversations." else "Start a conversation or wait for a text message. Your SMS conversations will appear here.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Phone number") }, placeholder = { Text("+233…") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), singleLine = true)
                                Button(onClick = { if (number.isNotBlank()) selected = number.trim() }, enabled = number.isNotBlank(), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)) { Text("Start new message") }
                            }
                        }
                    } else {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(threads, key = { it.address }) { thread ->
                                Surface(color = Glass, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().clickable { openThread(thread.address) }) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(shape = CircleShape, color = Color(0xFF24523D), modifier = Modifier.size(43.dp)) {
                                            Box(contentAlignment = Alignment.Center) { Text(thread.address.take(1).uppercase(), color = Emerald, fontWeight = FontWeight.Bold) }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(thread.address, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(thread.body, color = Soft, fontSize = 12.sp, maxLines = 1)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(thread.date)), color = Soft, fontSize = 10.sp)
                                            if (thread.unread) Surface(color = Emerald, shape = CircleShape, modifier = Modifier.padding(top = 5.dp).size(7.dp)) {}
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selected = null }) { Icon(Icons.Default.ArrowBack, "Back", tint = Color.White) }
                        Column {
                            Text(selected.orEmpty(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("SMS · Carrier messaging", color = Soft, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(messages, key = { "${it.date}-${it.type}-${it.body.hashCode()}" }) { message ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.type == Telephony.Sms.MESSAGE_TYPE_SENT) Arrangement.End else Arrangement.Start) {
                                Surface(
                                    color = if (message.type == Telephony.Sms.MESSAGE_TYPE_SENT) Blue else Color(0xFF293B34),
                                    shape = if (message.type == Telephony.Sms.MESSAGE_TYPE_SENT) RoundedCornerShape(19.dp, 19.dp, 5.dp, 19.dp) else RoundedCornerShape(19.dp, 19.dp, 19.dp, 5.dp),
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(message.body, color = Color.White, fontSize = 14.sp, lineHeight = 19.sp)
                                        Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(message.date)), color = Color.White.copy(alpha = .65f), fontSize = 9.sp, modifier = Modifier.align(Alignment.End))
                                    }
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = draft, onValueChange = { }, readOnly = true, placeholder = { Text("iMessage") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(23.dp), maxLines = 4)
                        Spacer(Modifier.width(7.dp))
                        FilledIconButton(
                            onClick = {
                                val recipient = selected.orEmpty()
                                val body = draft.trim()
                                if (recipient.isBlank() || body.isBlank()) return@FilledIconButton
                                if (!isDefaultSms(context)) {
                                    Toast.makeText(context, "Set GRIM as your default SMS app first.", Toast.LENGTH_LONG).show()
                                } else {
                                    try {
                                        val manager = smsManager(context)
                                        val parts = manager.divideMessage(body)
                                        if (parts.size > 1) manager.sendMultipartTextMessage(recipient, null, parts, null, null)
                                        else manager.sendTextMessage(recipient, null, body, null, null)
                                        try {
                                            val sentValues = android.content.ContentValues().apply {
                                                put(Telephony.Sms.ADDRESS, recipient)
                                                put(Telephony.Sms.BODY, body)
                                                put(Telephony.Sms.DATE, System.currentTimeMillis())
                                                put(Telephony.Sms.READ, 1)
                                                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                                            }
                                            context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, sentValues)
                                        } catch (_: Exception) { }
                                        draft = ""
                                        refresh++
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "SMS could not be sent: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = draft.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Emerald, contentColor = Night)
                        ) { Icon(Icons.Default.Send, "Send SMS") }
                    }
                    GrimFrostKeyboard(value = draft, onValueChange = { draft = it }, onSend = { draft += "\n" })
                }
            }
        }
    }
}
