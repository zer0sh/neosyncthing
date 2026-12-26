package net.syncthing.android.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.syncthing.android.R
import net.syncthing.android.SyncthingApp

class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_ACCEPT_FOLDER = "net.syncthing.android.action.ACCEPT_FOLDER"
        const val ACTION_DISMISS_FOLDER = "net.syncthing.android.action.DISMISS_FOLDER"
        const val ACTION_ACCEPT_DEVICE = "net.syncthing.android.action.ACCEPT_DEVICE"
        const val ACTION_DISMISS_DEVICE = "net.syncthing.android.action.DISMISS_DEVICE"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val repository = SyncthingApp.instance.repository

        // goAsync mantiene vivo el proceso hasta que termine la llamada REST
        fun runAsync(block: suspend () -> Unit) {
            val pending = goAsync()
            scope.launch {
                try {
                    block()
                } finally {
                    pending.finish()
                }
            }
        }

        when (action) {
            ACTION_ACCEPT_FOLDER -> {
                val folderId = intent.getStringExtra("folder_id") ?: return
                val folderLabel = intent.getStringExtra("folder_label") ?: folderId
                val offeredBy = intent.getStringExtra("offered_by") ?: ""

                NotificationHelper.dismissPendingFolderNotification(context, folderId)
                runAsync {
                    val res = repository.acceptPendingFolder(folderId, folderLabel, offeredBy = offeredBy)
                    if (res.isSuccess) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, context.getString(R.string.toast_folder_accepted, folderLabel), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            ACTION_DISMISS_FOLDER -> {
                val folderId = intent.getStringExtra("folder_id") ?: return
                val offeredBy = intent.getStringExtra("offered_by") ?: ""
                NotificationHelper.dismissPendingFolderNotification(context, folderId)
                runAsync {
                    repository.ignorePendingFolderPermanently(folderId, offeredBy)
                }
            }

            ACTION_ACCEPT_DEVICE -> {
                val deviceId = intent.getStringExtra("device_id") ?: return
                val deviceName = intent.getStringExtra("device_name") ?: ""

                NotificationHelper.dismissPendingDeviceNotification(context, deviceId)
                runAsync {
                    val res = repository.acceptPendingDevice(deviceId, deviceName)
                    if (res.isSuccess) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, context.getString(R.string.toast_device_accepted, deviceName.ifBlank { deviceId.take(7) }), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            ACTION_DISMISS_DEVICE -> {
                val deviceId = intent.getStringExtra("device_id") ?: return
                NotificationHelper.dismissPendingDeviceNotification(context, deviceId)
                runAsync {
                    repository.dismissPendingDevice(deviceId)
                }
            }
        }
    }
}
