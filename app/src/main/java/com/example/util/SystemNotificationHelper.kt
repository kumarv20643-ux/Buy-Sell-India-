package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.AppNotification
import com.example.model.formatInr

/**
 * Posts Android system notifications when new marketplace listings are detected.
 * Safely respects Android 13+ POST_NOTIFICATIONS runtime permission and channel setup.
 */
object SystemNotificationHelper {
    const val CHANNEL_NEW_PRODUCTS = "bsi_new_products"
    const val EXTRA_OPEN_PRODUCT_ID = "extra_open_product_id"
    const val EXTRA_OPEN_NOTIFICATIONS = "extra_open_notifications"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_NEW_PRODUCTS) != null) return
            val channel = NotificationChannel(
                CHANNEL_NEW_PRODUCTS,
                context.getString(R.string.notif_channel_products_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_products_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showNewProductNotification(context: Context, item: AppNotification) {
        if (!hasPermission(context)) return
        ensureChannel(context)
        runCatching {
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (!item.productId.isNullOrBlank()) {
                    putExtra(EXTRA_OPEN_PRODUCT_ID, item.productId)
                } else {
                    putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
                }
            }
            val requestCode = item.id.hashCode()
            val pendingIntent = PendingIntent.getActivity(
                context,
                requestCode,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val contentText = buildString {
                if (item.priceInr != null && item.priceInr > 0L) {
                    append(formatInr(item.priceInr))
                    if (item.city.isNotBlank()) append(" • ")
                }
                if (item.city.isNotBlank()) {
                    append(item.city)
                } else if (item.body.isNotBlank()) {
                    append(item.body)
                }
            }.ifBlank { item.body }

            val notification = NotificationCompat.Builder(context, CHANNEL_NEW_PRODUCTS)
                .setSmallIcon(R.drawable.ic_stat_notification)
                .setContentTitle(context.getString(R.string.notif_push_new_listing_title, item.title))
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(requestCode, notification)
        }
    }
}
