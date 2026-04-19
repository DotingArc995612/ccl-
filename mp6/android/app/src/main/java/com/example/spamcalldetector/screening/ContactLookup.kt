package com.example.spamcalldetector.screening

import android.net.Uri
import android.content.Context
import android.provider.ContactsContract
import java.util.concurrent.ConcurrentHashMap

object ContactLookup {
    private val contactCache = ConcurrentHashMap<String, Boolean>()

    fun isInContacts(context: Context, phoneNumber: String): Boolean {
        val normalizedTarget = normalize(phoneNumber)
        if (normalizedTarget.isBlank()) return false
        return contactCache.getOrPut(normalizedTarget) {
            lookupInContacts(context, phoneNumber, normalizedTarget)
        }
    }

    private fun lookupInContacts(
        context: Context,
        phoneNumber: String,
        normalizedTarget: String,
    ): Boolean {
        val lookupUri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber),
        )
        val cursor = context.contentResolver.query(
            lookupUri,
            arrayOf(ContactsContract.PhoneLookup.NUMBER),
            null,
            null,
            null,
        ) ?: return false

        cursor.use {
            while (it.moveToNext()) {
                val number = it.getString(0) ?: continue
                if (normalize(number).endsWith(normalizedTarget.takeLast(10))) {
                    return true
                }
            }
        }
        return false
    }

    private fun normalize(value: String): String = value.filter { it.isDigit() }
}
