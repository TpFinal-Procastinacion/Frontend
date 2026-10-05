package com.launcher.antiadiccion.data.apps

import android.graphics.drawable.Drawable

data class AppShortcut(
    val packageName: String,
    val activityName: String,
    val displayName: String,
    val icon: Drawable? = null,
    val isSocial: Boolean = false,
) {
    init {
        require(packageName.isNotBlank()) { "packageName must not be blank" }
        require(activityName.isNotBlank()) { "activityName must not be blank" }
        require(displayName.isNotBlank()) { "displayName must not be blank" }
    }
}

interface AppCatalogRepository {
    suspend fun getLaunchableApps(): List<AppShortcut>

    suspend fun launchApp(packageName: String)

    fun registerPackageChangeListener(onPackagesChanged: () -> Unit): AutoCloseable
}
