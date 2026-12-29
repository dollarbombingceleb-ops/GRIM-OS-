package com.grimsystems.imessage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // MMS delivery is registered for Android's SMS-role eligibility.
        // Full MMS retrieval and media handling are not implemented in this milestone.
    }
}
