package com.launcher.antiadiccion

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomePerformanceTest {
    @org.junit.Before
    fun skipAccountOffer() = kotlinx.coroutines.runBlocking {
        // La oferta inicial de cuenta ocuparía la pantalla de inicio en una instalación limpia.
        com.launcher.antiadiccion.data.account.AccountOfferStore(
            ApplicationProvider.getApplicationContext<Context>(),
        ).marcarMostrada()
    }

    @Test
    fun pressingHomeShowsTheLauncherWithinOneSecond() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assumeTrue(
            "Select this app as the default Home before running the performance test",
            context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME),
        )
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val greeting = context.getString(R.string.home_greeting_neutral)
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        val initializationDeadline = SystemClock.elapsedRealtime() + 15_000
        while (automation.rootInActiveWindow?.packageName != context.packageName &&
            SystemClock.elapsedRealtime() < initializationDeadline
        ) {
            SystemClock.sleep(50)
        }
        assertTrue("Launcher activity must be visible before measuring", automation.rootInActiveWindow?.packageName == context.packageName)
        repeat(3) { iteration ->
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            val settingsDeadline = SystemClock.elapsedRealtime() + 15_000
            while (automation.rootInActiveWindow?.packageName != "com.android.settings" &&
                SystemClock.elapsedRealtime() < settingsDeadline
            ) {
                SystemClock.sleep(50)
            }
            assertTrue("Settings must be visible before pressing Home", automation.rootInActiveWindow?.packageName == "com.android.settings")
            automation.waitForIdle(500, 15_000)
            val started = SystemClock.elapsedRealtime()
            val keyTime = SystemClock.uptimeMillis()
            assertTrue(automation.injectInputEvent(
                android.view.KeyEvent(keyTime, keyTime, android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_HOME, 0),
                true,
            ))
            assertTrue(automation.injectInputEvent(
                android.view.KeyEvent(keyTime, SystemClock.uptimeMillis(), android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_HOME, 0),
                true,
            ))
            var displayed = false
            while (SystemClock.elapsedRealtime() - started < 5_000) {
                val root = automation.rootInActiveWindow
                if (root?.packageName == context.packageName &&
                    containsVisibleText(root, greeting)
                ) {
                    displayed = true
                    break
                }
                SystemClock.sleep(16)
            }
            val elapsed = SystemClock.elapsedRealtime() - started
            Log.i("LauncherAcceptance", "home[$iteration]=${elapsed}ms; visible=$displayed; foreground=${automation.rootInActiveWindow?.packageName}")
            assertTrue("SC-001: Home was not visible after pressing Home", displayed)
            assertTrue("SC-001: Home took ${elapsed}ms, required <1000ms", elapsed < 1_000)
        }
    }

    private fun containsVisibleText(
        node: android.view.accessibility.AccessibilityNodeInfo,
        text: String,
    ): Boolean {
        if (node.text?.toString() == text && node.isVisibleToUser) return true
        for (index in 0 until node.childCount) {
            val child = node.getChild(index) ?: continue
            if (containsVisibleText(child, text)) return true
        }
        return false
    }
}
