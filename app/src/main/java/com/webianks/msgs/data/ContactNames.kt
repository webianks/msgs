package com.webianks.msgs.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import java.util.concurrent.ConcurrentHashMap

/** Looks up contact display names for phone numbers, caching the results. Call off the main thread. */
class ContactNames(private val context: Context) {

    private val cache = ConcurrentHashMap<String, String>()

    fun nameFor(address: String): String {
        if (address.isBlank()) return address
        cache[address]?.let { return it }
        val name = lookup(address) ?: address
        cache[address] = name
        return name
    }

    fun clear() = cache.clear()

    private fun lookup(address: String): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return null
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        return runCatching {
            context.contentResolver.query(
                uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null,
            )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()
    }
}
