package de.penne.folddock

/** Pure decisions of the dock, kept free of Android types for unit tests. */
object DockLogic {
    /**
     * New visibility after a window change to [pkg]. Only a real app (one with a launcher icon) hides the
     * dock and only the home app shows it. Everything else keeps the current state: status bar, edge panel,
     * keyboard, dialogs, and One UI Home, which on Samsung still runs gestures and Recents even when another
     * launcher is the default and reports window changes while going home.
     */
    fun visibleAfter(
        current: Boolean,
        pkg: String?,
        homePackage: String?,
        launchable: Set<String>,
        onlyHome: Boolean,
        onlyUnfolded: Boolean,
        unfolded: Boolean,
    ): Boolean {
        if (onlyUnfolded && !unfolded) return false
        if (!onlyHome) return true
        if (pkg == null) return current
        if (pkg == homePackage) return true
        if (pkg == BuildInfo.PACKAGE) return current
        return if (pkg in launchable) false else current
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
