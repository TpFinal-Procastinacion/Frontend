package com.launcher.antiadiccion.data.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.annotation.WorkerThread
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidAppCatalogRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AppCatalogRepository {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
        ?: error("LauncherApps system service is unavailable")

    @WorkerThread
    override suspend fun getLaunchableApps(): List<AppShortcut> = withContext(ioDispatcher) {
        launcherApps.getActivityList(null, Process.myUserHandle())
            .map { activity ->
                AppShortcut(
                    packageName = activity.applicationInfo.packageName,
                    activityName = activity.componentName.className,
                    displayName = activity.label.toString(),
                    icon = activity.getBadgedIcon(0),
                    isSocial = SocialPackageRegistry.isSocial(activity.applicationInfo.packageName),
                )
            }
            .distinctBy(AppShortcut::packageName)
            .sortedBy(AppShortcut::displayName)
    }

    @WorkerThread
    override suspend fun launchApp(packageName: String) {
        val activity = getLaunchableApps()
            .firstOrNull { it.packageName == packageName }
            ?: throw IllegalArgumentException("No launchable activity found for package $packageName")

        withContext(ioDispatcher) {
            launcherApps.startMainActivity(
                android.content.ComponentName(packageName, activity.activityName),
                Process.myUserHandle(),
                null,
                null,
            )
        }
    }

    override fun registerPackageChangeListener(onPackagesChanged: () -> Unit): AutoCloseable {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String, user: UserHandle) = onPackagesChanged()
            override fun onPackageAdded(packageName: String, user: UserHandle) = onPackagesChanged()
            override fun onPackageChanged(packageName: String, user: UserHandle) = onPackagesChanged()
            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) = onPackagesChanged()

            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: UserHandle,
                replacing: Boolean,
            ) = onPackagesChanged()

            override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) =
                onPackagesChanged()

            override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) =
                onPackagesChanged()
        }

        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        return AutoCloseable { launcherApps.unregisterCallback(callback) }
    }
}

internal object SocialPackageRegistry {
    private val packageNames = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.whatsapp",
        "com.twitter.android",
        "com.google.android.youtube",
        "com.zhiliaoapp.musically",
        "com.snapchat.android",
    )

    fun isSocial(packageName: String): Boolean = packageName in packageNames
}
