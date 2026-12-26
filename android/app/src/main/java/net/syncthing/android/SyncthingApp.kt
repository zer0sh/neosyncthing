package net.syncthing.android

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

class SyncthingApp : Application() {

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "syncthing_service_channel"
        const val INVITATIONS_CHANNEL_ID = "syncthing_invitations_channel"
        const val SYNC_EVENTS_CHANNEL_ID = "syncthing_sync_events_channel"
        lateinit var instance: SyncthingApp
            private set
    }

    /** Instancia unica: evita varios bucles de long-polling y comparte la bitacora entre UI y receivers. */
    val repository: net.syncthing.android.data.SyncthingRepository by lazy {
        net.syncthing.android.data.SyncthingRepository()
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        applyAppLocale(this)
        createNotificationChannels()
    }

    fun applyAppLocale(context: Context) {
        val prefs = context.getSharedPreferences("neosyncthing_prefs", Context.MODE_PRIVATE)
        val forceEnglish = prefs.getBoolean("force_english", false)
        val locale = if (forceEnglish) java.util.Locale.ENGLISH else java.util.Locale.getDefault()
        java.util.Locale.setDefault(locale)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(android.app.LocaleManager::class.java)
            if (forceEnglish) {
                localeManager?.applicationLocales = android.os.LocaleList(java.util.Locale.ENGLISH)
            } else {
                localeManager?.applicationLocales = android.os.LocaleList.getEmptyLocaleList()
            }
        }

        val config = context.resources.configuration
        config.setLocale(locale)
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val serviceChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.sync_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.sync_service_channel_description)
                setShowBadge(false)
            }

            val invitationsChannel = NotificationChannel(
                INVITATIONS_CHANNEL_ID,
                getString(R.string.notif_channel_invitations_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notif_channel_invitations_description)
                setShowBadge(true)
                enableVibration(true)
            }

            val syncEventsChannel = NotificationChannel(
                SYNC_EVENTS_CHANNEL_ID,
                getString(R.string.notif_channel_sync_events_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notif_channel_sync_events_description)
            }

            notificationManager.createNotificationChannel(serviceChannel)
            notificationManager.createNotificationChannel(invitationsChannel)
            notificationManager.createNotificationChannel(syncEventsChannel)
        }
    }
}
