package com.launcher.antiadiccion.data.apps

class FakeAppCatalogRepository(
    var apps: List<AppShortcut> = emptyList(),
    var launchFailure: Exception? = null,
    var loadFailure: Exception? = null,
) : AppCatalogRepository {
    private val listeners = mutableSetOf<() -> Unit>()

    override suspend fun getLaunchableApps(): List<AppShortcut> {
        loadFailure?.let { throw it }
        return apps
    }

    override suspend fun launchApp(packageName: String) {
        launchFailure?.let { throw it }
        require(apps.any { it.packageName == packageName }) {
            "Unknown package: $packageName"
        }
    }

    override fun registerPackageChangeListener(onPackagesChanged: () -> Unit): AutoCloseable {
        listeners += onPackagesChanged
        return AutoCloseable { listeners -= onPackagesChanged }
    }

    fun notifyPackagesChanged() {
        listeners.toList().forEach { it() }
    }
}
