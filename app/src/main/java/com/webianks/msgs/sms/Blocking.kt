package com.webianks.msgs.sms

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.BlockedNumberContract
import android.telecom.TelecomManager

/**
 * Uses the phone's own block list (shared with the dialer). Only the default SMS app,
 * the default dialer and carrier apps may read or change it.
 */
object Blocking {

    fun canBlock(context: Context): Boolean =
        runCatching { BlockedNumberContract.canCurrentUserBlockNumbers(context) }.getOrDefault(false) &&
            DefaultSmsApp.isDefault(context)

    fun isBlocked(context: Context, number: String): Boolean =
        runCatching { BlockedNumberContract.isBlocked(context, number) }.getOrDefault(false)

    fun block(context: Context, number: String): Boolean = runCatching {
        val values = ContentValues().apply {
            put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number)
        }
        context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values) != null
    }.getOrDefault(false)

    fun unblock(context: Context, number: String): Boolean = runCatching {
        BlockedNumberContract.unblock(context, number) > 0
    }.getOrDefault(false)

    /** The system screen that lists and edits blocked numbers. */
    fun manageIntent(context: Context): Intent? =
        context.getSystemService(TelecomManager::class.java)?.createManageBlockedNumbersIntent()
}
