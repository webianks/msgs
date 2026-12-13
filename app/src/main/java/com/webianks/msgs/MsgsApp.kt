package com.webianks.msgs

import android.app.Application
import com.webianks.msgs.notifications.MessageNotifications

class MsgsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MessageNotifications.createChannel(this)
    }
}
