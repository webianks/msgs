package com.webianks.msgs.sms

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent

/** Helpers for the SMS role, which Android requires before an app may write to the SMS provider. */
object DefaultSmsApp {

    fun isDefault(context: Context): Boolean {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return false
        return roleManager.isRoleAvailable(RoleManager.ROLE_SMS) && roleManager.isRoleHeld(RoleManager.ROLE_SMS)
    }

    /** Intent that shows the system "set as default SMS app" dialog, or null if the device has no SMS role. */
    fun requestIntent(context: Context): Intent? {
        val roleManager = context.getSystemService(RoleManager::class.java) ?: return null
        if (!roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) return null
        return roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
    }
}
