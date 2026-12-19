package de.penne.folddock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageView
import android.widget.LinearLayout

/**
 * Draws the vertical dock at the right edge as an accessibility overlay and shows it only while the home
 * app is in front (and, by default, only on the unfolded inner display). Reads no screen content.
 */
class DockService : AccessibilityService(), SharedPreferences.OnSharedPreferenceChangeListener {
    private lateinit var prefs: DockPrefs
    private lateinit var apps: Apps
    private lateinit var wm: WindowManager
    private var dock: LinearLayout? = null
    private var visible = false
    private var lastPackage: String? = null
    private var launchable: Set<String> = emptySet()
    private var home: String? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    /**
     * Second look shortly after a change: the package of the window that is really active now. Catches the
     * case where going home produces events only from One UI Home and none from the default launcher.
     */
    private val recheck = Runnable {
        val pkg = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
        if (pkg != null && pkg != lastPackage) { lastPackage = pkg; update() }
    }

    override fun onServiceConnected() {
        prefs = DockPrefs(this)
        apps = Apps(this)
        wm = getSystemService(WindowManager::class.java)
        refreshApps()
        prefs.sp.registerOnSharedPreferenceChangeListener(this)
        registerReceiver(packages, android.content.IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED); addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }, RECEIVER_EXPORTED)
        build()
        lastPackage = apps.homePackage()
        update()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        lastPackage = pkg
        update()
        handler.removeCallbacks(recheck)
        handler.postDelayed(recheck, 400)
    }

    /** Installs, removes and a changed default launcher (shows up as a package change). */
    private val packages = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context, i: Intent) { refreshApps(); build(); update() }
    }

    private fun refreshApps() {
        launchable = apps.launchablePackages()
        home = apps.homePackage()
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        build()
        update()
    }

    override fun onSharedPreferenceChanged(sp: SharedPreferences?, key: String?) {
        refreshApps()
        build()
        update()
    }

    override fun onDestroy() {
        if (::prefs.isInitialized) prefs.sp.unregisterOnSharedPreferenceChangeListener(this)
        handler.removeCallbacks(recheck)
        runCatching { unregisterReceiver(packages) }
        removeDock()
        super.onDestroy()
    }

    private fun unfolded() = resources.configuration.let { DockLogic.isUnfolded(it.screenWidthDp, it.screenHeightDp) }

    private fun update() {
        val show = DockLogic.visibleAfter(
            current = visible, pkg = lastPackage, homePackage = home, launchable = launchable,
            onlyHome = prefs.onlyHome, onlyUnfolded = prefs.onlyUnfolded, unfolded = unfolded(),
        ) && prefs.apps.isNotEmpty()
        if (show == visible) return
        visible = show
        val v = dock ?: return
        v.animate().cancel()
        if (show) {
            v.visibility = View.VISIBLE
            v.translationX = dp(24f); v.alpha = 0f
            v.animate().alpha(1f).translationX(0f).setDuration(160).start()
        } else {
            v.animate().alpha(0f).translationX(dp(24f)).setDuration(120).withEndAction { v.visibility = View.GONE }.start()
        }
    }

    /** (Re)creates the dock view from the current settings. */
    private fun build() {
        removeDock()
        val byKey = apps.all().associateBy { it.key }
        val list = prefs.apps.mapNotNull { byKey[it] }
        val size = dp(prefs.iconDp.toFloat()).toInt()
        val pad = dp(8f).toInt()

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                cornerRadius = dp(28f)
                setColor(Color.argb(110, 20, 20, 24))
                setStroke(dp(1f).toInt(), Color.argb(60, 255, 255, 255))
            }
            visibility = if (visible) View.VISIBLE else View.GONE
        }
        list.forEach { app ->
            layout.addView(ImageView(this).apply {
                setImageDrawable(apps.icon(app))
                contentDescription = app.label
                val p = dp(4f).toInt()
                setPadding(p, p, p, p)
                setOnClickListener { performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); apps.launch(app) }
                setOnLongClickListener {
                    startActivity(Intent(this@DockService, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    true
                }
            }, LinearLayout.LayoutParams(size + dp(8f).toInt(), size + dp(8f).toInt()))
        }

        val screenH = wm.currentWindowMetrics.bounds.height()
        val dockH = list.size * (size + dp(8f).toInt()) + 2 * pad
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.END or Gravity.TOP
            x = dp(6f).toInt()
            y = ((screenH - dockH) * prefs.position / 100).coerceAtLeast(0)
        }
        runCatching { wm.addView(layout, params) }.onSuccess { dock = layout }
    }

    private fun removeDock() {
        dock?.let { runCatching { wm.removeView(it) } }
        dock = null
    }

    private fun dp(v: Float) = v * resources.displayMetrics.density
}
