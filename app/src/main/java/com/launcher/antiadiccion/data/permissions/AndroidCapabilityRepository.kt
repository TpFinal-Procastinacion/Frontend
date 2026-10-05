package com.launcher.antiadiccion.data.permissions

import android.Manifest
import android.app.AppOpsManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.launcher.antiadiccion.domain.permissions.CapabilityCatalog
import com.launcher.antiadiccion.domain.permissions.CapabilityId
import com.launcher.antiadiccion.domain.permissions.CapabilityKind
import com.launcher.antiadiccion.domain.permissions.CapabilityStatus
import com.launcher.antiadiccion.domain.permissions.EstadoPermiso

sealed interface CapabilityGrantAction {
    data class RuntimePermission(val permission: String) : CapabilityGrantAction
    data class SystemSettings(val intent: Intent) : CapabilityGrantAction
}

interface CapabilityRepository {
    fun getCapabilities(): List<EstadoPermiso>

    fun getGrantAction(id: CapabilityId): CapabilityGrantAction?
}

class AndroidCapabilityRepository(
    private val context: Context,
) : CapabilityRepository {
    private val appOpsManager = context.getSystemService(AppOpsManager::class.java)
    private val roleManager = context.getSystemService(RoleManager::class.java)

    override fun getCapabilities(): List<EstadoPermiso> =
        CapabilityCatalog.all.map { definition ->
            val status = if (definition.isAvailableInVersion) {
                if (isGranted(definition.id)) CapabilityStatus.Granted else CapabilityStatus.Denied
            } else {
                CapabilityStatus.NotAvailableInThisVersion
            }

            EstadoPermiso(
                id = definition.id,
                titleResId = definition.titleResId,
                purposeResId = definition.purposeResId,
                dependentFeatureResId = definition.dependentFeatureResId,
                status = status,
                kind = definition.kind,
                isAvailableInVersion = definition.isAvailableInVersion,
            )
        }

    override fun getGrantAction(id: CapabilityId): CapabilityGrantAction? {
        val definition = CapabilityCatalog.all.first { it.id == id }
        if (!definition.isAvailableInVersion) return null

        return when (id) {
            CapabilityId.DefaultLauncher -> {
                val manager = roleManager ?: return null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    manager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !manager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    CapabilityGrantAction.SystemSettings(
                        manager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                    )
                } else {
                    null
                }
            }
            CapabilityId.Notifications -> if (Build.VERSION.SDK_INT >= 33) {
                CapabilityGrantAction.RuntimePermission(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                null
            }
            CapabilityId.ReadCalendar ->
                CapabilityGrantAction.RuntimePermission(Manifest.permission.READ_CALENDAR)
            CapabilityId.WriteCalendar ->
                CapabilityGrantAction.RuntimePermission(Manifest.permission.WRITE_CALENDAR)
            CapabilityId.UsageStats -> CapabilityGrantAction.SystemSettings(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
            )
            CapabilityId.DrawOverApps -> CapabilityGrantAction.SystemSettings(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:${context.packageName}"),
                ),
            )
            CapabilityId.Internet -> null
        }
    }

    private fun isGranted(id: CapabilityId): Boolean {
        return when (id) {
            CapabilityId.UsageStats -> appOpsManager?.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            ) == AppOpsManager.MODE_ALLOWED
            CapabilityId.DrawOverApps ->
                Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
            CapabilityId.ReadCalendar ->
                hasPermission(Manifest.permission.READ_CALENDAR)
            CapabilityId.WriteCalendar ->
                hasPermission(Manifest.permission.WRITE_CALENDAR)
            CapabilityId.Notifications ->
                Build.VERSION.SDK_INT < 33 || hasPermission(Manifest.permission.POST_NOTIFICATIONS)
            CapabilityId.Internet -> hasPermission(Manifest.permission.INTERNET)
            CapabilityId.DefaultLauncher ->
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        }
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
