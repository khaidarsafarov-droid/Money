package com.example.money.messaging

import android.content.Context
import android.content.Intent
import android.net.Uri

object SmsSender {

    /**
     * Opens the user's SMS app with the reminder already filled in.
     * The message is sent only after the user taps Send there.
     */
    fun openSmsApp(context: Context, phone: String, message: String): Boolean {
        val normalized = PhoneNormalizer.normalize(phone) ?: return false
        val uri = Uri.parse("smsto:$normalized")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            true
        } else {
            false
        }
    }
}
