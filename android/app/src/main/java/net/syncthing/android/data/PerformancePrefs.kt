package net.syncthing.android.data

/** Deriva el preset de rendimiento a partir de los conmutadores individuales. */
object PerformancePrefs {

    const val PRESET_SURVIVAL = "survival"
    const val PRESET_BALANCED = "balanced"
    const val PRESET_TITAN = "titan"
    const val PRESET_CUSTOM = "custom"

    fun computePreset(fsWatcher: Boolean, localAnnounce: Boolean, liveHistory: Boolean, globalStats: Boolean, animations: Boolean): String =
        when {
            !fsWatcher && !localAnnounce && !liveHistory && !globalStats && !animations -> PRESET_SURVIVAL
            fsWatcher && localAnnounce && !liveHistory && globalStats && animations -> PRESET_BALANCED
            fsWatcher && localAnnounce && liveHistory && globalStats && animations -> PRESET_TITAN
            else -> PRESET_CUSTOM
        }

    fun computePreset(prefs: android.content.SharedPreferences): String = computePreset(
        fsWatcher = prefs.getBoolean(SyncthingRepository.PREF_FS_WATCHER, true),
        localAnnounce = prefs.getBoolean(SyncthingRepository.PREF_LOCAL_ANNOUNCE, true),
        liveHistory = prefs.getBoolean(SyncthingRepository.PREF_LIVE_HISTORY, false),
        globalStats = prefs.getBoolean("perf_global_stats", true),
        animations = prefs.getBoolean("perf_animations", true)
    )
}
