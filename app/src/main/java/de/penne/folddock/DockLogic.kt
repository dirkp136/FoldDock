package de.penne.folddock

/** Pure decisions of the dock, kept free of Android types for unit tests. */
object DockLogic {
    /** Windows that come and go above everything else and must not hide or show the dock. */
    private val transient = setOf("com.android.systemui", "com.samsung.android.app.cocktailbarservice", BuildInfo.PACKAGE)

    /**
     * New visibility after a window change to [pkg]. Transient windows (status bar, edge panel, the dock
     * itself) and the keyboard keep the current state.
     */
    fun visibleAfter(
        current: Boolean,
        pkg: String?,
        homePackage: String?,
        keyboards: Set<String>,
        onlyHome: Boolean,
        onlyUnfolded: Boolean,
        unfolded: Boolean,
    ): Boolean {
        if (onlyUnfolded && !unfolded) return false
        if (!onlyHome) return true
        if (pkg == null || pkg in transient || pkg in keyboards) return current
        return pkg == homePackage
    }

    /** Unfolded inner display of the Fold: wide enough for tablet layouts. */
    fun isUnfolded(screenWidthDp: Int, screenHeightDp: Int) = minOf(screenWidthDp, screenHeightDp) >= 600

    /** Moves the element at [from] to [to], both clamped. */
    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices) return list
        val m = list.toMutableList()
        val item = m.removeAt(from)
        m.add(to.coerceIn(0, m.size), item)
        return m
    }

    fun <T> toggle(list: List<T>, item: T, max: Int): List<T> = when {
        item in list -> list - item
        list.size < max -> list + item
        else -> list
    }
}

object BuildInfo { const val PACKAGE = "de.penne.folddock" }
