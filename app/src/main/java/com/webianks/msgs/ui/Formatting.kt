package com.webianks.msgs.ui

import android.content.Context
import android.text.format.DateUtils

/** Time for a conversation row: time today, weekday this week, otherwise a short date. */
fun Context.shortTime(millis: Long): String {
    val now = System.currentTimeMillis()
    val flags = when {
        DateUtils.isToday(millis) -> DateUtils.FORMAT_SHOW_TIME
        now - millis < DateUtils.WEEK_IN_MILLIS -> DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY
        else -> DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    }
    return DateUtils.formatDateTime(this, millis, flags)
}

/** Time for a message bubble: time today, otherwise date and time. */
fun Context.messageTime(millis: Long): String {
    val flags = if (DateUtils.isToday(millis)) DateUtils.FORMAT_SHOW_TIME
    else DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    return DateUtils.formatDateTime(this, millis, flags)
}
