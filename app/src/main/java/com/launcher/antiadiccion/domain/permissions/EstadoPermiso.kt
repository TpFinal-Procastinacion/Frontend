package com.launcher.antiadiccion.domain.permissions

data class EstadoPermiso(
    val id: CapabilityId,
    val titleResId: Int,
    val purposeResId: Int,
    val dependentFeatureResId: Int,
    val status: CapabilityStatus,
    val kind: CapabilityKind,
    val isAvailableInVersion: Boolean,
)

enum class CapabilityId {
    UsageStats,
    DrawOverApps,
    ReadCalendar,
    WriteCalendar,
    Notifications,
    Internet,
    DefaultLauncher,
}

enum class CapabilityKind {
    RuntimePermission,
    SpecialAccess,
    SystemRole,
    NormalManifestPermission,
}

enum class CapabilityStatus {
    Granted,
    Denied,
    Revoked,
    NotAvailableInThisVersion,
    Error,
}

enum class FeatureId {
    UsageTracking,
    FocusOverlay,
    CalendarIntegration,
    LimitNotifications,
    FriendsRanking,
    HomeLauncher,
}
