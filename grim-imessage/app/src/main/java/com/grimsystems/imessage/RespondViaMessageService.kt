package com.grimsystems.imessage

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import android.telephony.SmsManager

@Suppress("DEPRECATION")
private fun serviceSmsManager(service: Service): SmsManager =
    if (android.os.Build.VERSION.SDK_INT >= 31) service.getSystemService(SmsManager::class.java) else SmsManager.getDefault()

class RespondViaMessageService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val recipient = intent?.data?.schemeSpecificPart?.substringBefore('?').orEmpty()
        val body = intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        if (recipient.isNotBlank() && body.isNotBlank()) {
            try {
                val manager = serviceSmsManager(this)
                manager.sendTextMessage(recipient, null, body, null, null)
            } catch (_: Exception) { }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
