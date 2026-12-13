package com.webianks.msgs

import android.app.Application
import com.google.android.material.color.DynamicColors
import com.webianks.msgs.notifications.MessageNotifications

class MsgsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        MessageNotifications.createChannel(this)
    }
}
