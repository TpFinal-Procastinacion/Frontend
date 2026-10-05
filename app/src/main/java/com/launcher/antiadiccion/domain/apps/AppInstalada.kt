package com.launcher.antiadiccion.domain.apps

data class AppInstalada(
    val packageName: String,
    val displayName: String,
    val iconKey: String,
    val isSocial: Boolean,
    val launchable: Boolean,
) {
    init {
        require(packageName.isNotBlank()) { "packageName must not be blank" }
        require(displayName.isNotBlank()) { "displayName must not be blank" }
        require(iconKey.isNotBlank()) { "iconKey must not be blank" }
    }
}
