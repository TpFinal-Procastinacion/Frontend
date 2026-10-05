package com.launcher.antiadiccion.domain.permissions

import com.launcher.antiadiccion.R

data class CapabilityDefinition(
    val id: CapabilityId,
    val titleResId: Int,
    val purposeResId: Int,
    val dependentFeatureResId: Int,
    val kind: CapabilityKind,
    val isAvailableInVersion: Boolean,
)

object CapabilityCatalog {
    val all: List<CapabilityDefinition> = listOf(
        CapabilityDefinition(
            CapabilityId.UsageStats,
            R.string.permission_usage_title,
            R.string.permission_usage_purpose,
            R.string.feature_usage_tracking,
            CapabilityKind.SpecialAccess,
            isAvailableInVersion = false,
        ),
        CapabilityDefinition(
            CapabilityId.DrawOverApps,
            R.string.permission_overlay_title,
            R.string.permission_overlay_purpose,
            R.string.feature_focus_overlay,
            CapabilityKind.SpecialAccess,
            isAvailableInVersion = false,
        ),
        CapabilityDefinition(
            CapabilityId.ReadCalendar,
            R.string.permission_calendar_read_title,
            R.string.permission_calendar_read_purpose,
            R.string.feature_calendar,
            CapabilityKind.RuntimePermission,
            isAvailableInVersion = false,
        ),
        CapabilityDefinition(
            CapabilityId.WriteCalendar,
            R.string.permission_calendar_write_title,
            R.string.permission_calendar_write_purpose,
            R.string.feature_calendar,
            CapabilityKind.RuntimePermission,
            isAvailableInVersion = false,
        ),
        CapabilityDefinition(
            CapabilityId.Notifications,
            R.string.permission_notifications_title,
            R.string.permission_notifications_purpose,
            R.string.feature_notifications,
            CapabilityKind.RuntimePermission,
            isAvailableInVersion = false,
        ),
        CapabilityDefinition(
            CapabilityId.Internet,
            R.string.permission_internet_title,
            R.string.permission_internet_purpose,
            R.string.feature_friends_ranking,
            CapabilityKind.NormalManifestPermission,
            isAvailableInVersion = false,
        ),
        CapabilityDefinition(
            CapabilityId.DefaultLauncher,
            R.string.permission_home_role_title,
            R.string.permission_home_role_purpose,
            R.string.feature_home_launcher,
            CapabilityKind.SystemRole,
            isAvailableInVersion = true,
        ),
    )
}
