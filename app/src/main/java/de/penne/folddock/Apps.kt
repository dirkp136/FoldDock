package de.penne.folddock

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.os.UserManager
import android.view.inputmethod.InputMethodManager

/** One launchable app; [key] survives restarts. */
data class DockApp(val key: String, val label: String, val component: ComponentName, val user: UserHandle)

class Apps(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    fun all(): List<DockApp> = launcherApps.profiles.flatMap { user ->
        val serial = userManager.getSerialNumberForUser(user)
        launcherApps.getActivityList(null, user).map {
            DockApp("${it.componentName.flattenToShortString()}@$serial", it.label.toString(), it.componentName, user)
        }
    }.filter { it.component.packageName != context.packageName }
        .sortedBy { it.label.lowercase() }

    fun icon(app: DockApp): Drawable? = runCatching {
        launcherApps.getActivityList(app.component.packageName, app.user)
            .firstOrNull { it.componentName == app.component }?.getBadgedIcon(0)
    }.getOrNull()

    fun launch(app: DockApp) {
        runCatching { launcherApps.startMainActivity(app.component, app.user, null, null) }
    }

    /** Package of the current default home app (e.g. Smart Launcher). */
    fun homePackage(): String? = context.packageManager
        .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
        ?.activityInfo?.packageName?.takeIf { it != "android" }

    /** Packages with a launcher icon, i.e. real apps; keyboards are left out since some have an icon. */
    fun launchablePackages(): Set<String> {
        val keyboards = runCatching {
            context.getSystemService(InputMethodManager::class.java).enabledInputMethodList.map { it.packageName }.toSet()
        }.getOrDefault(emptySet())
        return all().map { it.component.packageName }.toSet() - keyboards
    }
}
