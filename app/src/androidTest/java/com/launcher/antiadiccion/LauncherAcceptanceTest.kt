package com.launcher.antiadiccion

import android.content.Context
import android.content.Intent
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.launcher.antiadiccion.data.apps.AndroidAppCatalogRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.coroutines.CoroutineContext

@RunWith(AndroidJUnit4::class)
class LauncherAcceptanceTest {
    @Test
    fun catalogAndRefreshResolveAppsOffTheMainThread() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var dispatched = false
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                Dispatchers.IO.dispatch(context, Runnable {
                    assertFalse(Looper.myLooper() == Looper.getMainLooper())
                    dispatched = true
                    block.run()
                })
            }
        }
        val repository = AndroidAppCatalogRepository(context, dispatcher)
        repeat(2) { iteration ->
            val started = SystemClock.elapsedRealtime()
            val apps = repository.getLaunchableApps()
            Log.i("LauncherAcceptance", "catalog[$iteration]=${SystemClock.elapsedRealtime() - started}ms; apps=${apps.size}")
            assertTrue("The emulator must expose launchable apps", apps.isNotEmpty())
            assertTrue(apps.all { it.packageName.isNotBlank() && it.activityName.isNotBlank() })
        }
        assertTrue("Catalog loading must use the IO dispatcher", dispatched)
    }

    @Test
    fun phoneAndSystemSettingsRemainLaunchableWithoutUsageAccess() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = AndroidAppCatalogRepository(context)
        val apps = repository.getLaunchableApps()
        val phonePackages = context.packageManager.queryIntentActivities(
            Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:")),
            0,
        ).map { it.activityInfo.packageName }.toSet()
        val settingsPackages = context.packageManager.queryIntentActivities(
            Intent(android.provider.Settings.ACTION_SETTINGS),
            0,
        ).map { it.activityInfo.packageName }.toSet()
        assertTrue("A phone app is required for SC-005", phonePackages.isNotEmpty())
        assertTrue("System Settings is required for SC-005", settingsPackages.isNotEmpty())
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        for (packages in listOf(phonePackages, settingsPackages)) {
            val app = apps.firstOrNull { it.packageName in packages }
            checkNotNull(app) { "Protected system app missing from catalog: $packages" }
            repository.launchApp(app.packageName)
            instrumentation.uiAutomation.executeShellCommand(
                "am start -a android.intent.action.MAIN -c android.intent.category.HOME",
            ).use { }
            instrumentation.waitForIdleSync()
        }
    }
}
