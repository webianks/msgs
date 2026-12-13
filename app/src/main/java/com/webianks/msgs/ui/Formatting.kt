package com.webianks.msgs.ui

import android.content.Context
import android.text.format.DateUtils
import java.util.Calendar

/** Time for a conversation row: time today, weekday this week, otherwise a short date. */
fun Context.shortTime(millis: Long): String {
    val now = System.currentTimeMillis()
    val flags = when {
        isToday(millis) -> DateUtils.FORMAT_SHOW_TIME
        now - millis < DateUtils.WEEK_IN_MILLIS -> DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_WEEKDAY
        else -> DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    }
    return DateUtils.formatDateTime(this, millis, flags)
}

/** Time for a message bubble: time today, otherwise date and time. */
fun Context.messageTime(millis: Long): String {
    val flags = if (isToday(millis)) DateUtils.FORMAT_SHOW_TIME
    else DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    return DateUtils.formatDateTime(this, millis, flags)
}

private fun isToday(millis: Long): Boolean {
    val day = { t: Long -> Calendar.getInstance().apply { timeInMillis = t }.let { it.get(Calendar.YEAR) * 1000 + it.get(Calendar.DAY_OF_YEAR) } }
    return day(millis) == day(System.currentTimeMillis())
}
