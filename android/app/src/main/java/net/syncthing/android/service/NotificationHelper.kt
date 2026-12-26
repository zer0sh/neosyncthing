package net.syncthing.android.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import net.syncthing.android.R
import net.syncthing.android.SyncthingApp
import net.syncthing.android.ui.MainActivity

object NotificationHelper {

    fun showPendingDeviceNotification(context: Context, deviceId: String, deviceName: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_tab", "devices")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            deviceId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = context.getString(R.string.pending_device_title)
        val displayName = deviceName.ifBlank { context.getString(R.string.notif_nearby_device, deviceId.take(7)) }
        val message = context.getString(R.string.pending_device_message, displayName)

        val acceptIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_ACCEPT_DEVICE
            putExtra("device_id", deviceId)
            putExtra("device_name", deviceName)
        }
        val acceptPending = PendingIntent.getBroadcast(
            context,
            deviceId.hashCode() + 1,
            acceptIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DISMISS_DEVICE
            putExtra("device_id", deviceId)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            deviceId.hashCode() + 2,
            dismissIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, SyncthingApp.INVITATIONS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(android.R.drawable.ic_input_add, context.getString(R.string.action_accept), acceptPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, context.getString(R.string.notif_action_reject), dismissPending)
            .build()

        manager.notify(deviceId.hashCode(), notification)
    }

    fun dismissPendingDeviceNotification(context: Context, deviceId: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(deviceId.hashCode())
    }

    fun showPendingFolderNotification(context: Context, folderId: String, folderLabel: String, offeredBy: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_tab", "folders")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            folderId.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val acceptIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_ACCEPT_FOLDER
            putExtra("folder_id", folderId)
            putExtra("folder_label", folderLabel)
            putExtra("offered_by", offeredBy)
        }
        val acceptPending = PendingIntent.getBroadcast(
            context,
            folderId.hashCode() + 1,
            acceptIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DISMISS_FOLDER
            putExtra("folder_id", folderId)
            putExtra("offered_by", offeredBy)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            folderId.hashCode() + 2,
            dismissIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = context.getString(R.string.notif_pending_folder_title)
        val displayLabel = folderLabel.ifBlank { folderId }
        val message = context.getString(R.string.notif_pending_folder_message, displayLabel)

        val notification = NotificationCompat.Builder(context, SyncthingApp.INVITATIONS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(android.R.drawable.ic_input_add, context.getString(R.string.action_accept), acceptPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, context.getString(R.string.notif_action_reject), dismissPending)
            .build()

        manager.notify(folderId.hashCode(), notification)
    }

    fun dismissPendingFolderNotification(context: Context, folderId: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(folderId.hashCode())
    }

    fun showFolderAcceptedNotification(context: Context, folderId: String, folderLabel: String, path: String) {
        showSyncEventNotification(
            context = context,
            notificationId = "accepted_folder_$folderId".hashCode(),
            targetTab = "folders",
            title = context.getString(R.string.notif_folder_accepted_title, folderLabel),
            message = context.getString(R.string.notif_folder_accepted_message, path)
        )
    }

    fun showDeviceAcceptedNotification(context: Context, deviceId: String, deviceName: String) {
        showSyncEventNotification(
            context = context,
            notificationId = "accepted_device_$deviceId".hashCode(),
            targetTab = "devices",
            title = context.getString(R.string.notif_device_accepted_title, deviceName),
            message = context.getString(R.string.notif_device_accepted_message)
        )
    }

    private fun showSyncEventNotification(
        context: Context,
        notificationId: Int,
        targetTab: String,
        title: String,
        message: String
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_tab", targetTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, SyncthingApp.SYNC_EVENTS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(notificationId, notification)
    }
}
