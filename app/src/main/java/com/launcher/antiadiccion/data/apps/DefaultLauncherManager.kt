package com.launcher.antiadiccion.data.apps

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi

class DefaultLauncherManager(context: Context) {
    private val roleManager = context.getSystemService(RoleManager::class.java)

    fun isHomeRoleAvailable(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true

    fun isDefaultLauncher(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true

    @RequiresApi(Build.VERSION_CODES.Q)
    fun createRequestRoleIntent(): Intent? {
        val manager = roleManager ?: return null
        if (!manager.isRoleAvailable(RoleManager.ROLE_HOME) || manager.isRoleHeld(RoleManager.ROLE_HOME)) {
            return null
        }
        return manager.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }
}
