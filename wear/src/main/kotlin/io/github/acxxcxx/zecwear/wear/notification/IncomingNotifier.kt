package io.github.acxxcxx.zecwear.wear.notification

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
import io.github.acxxcxx.zecwear.wear.R
import io.github.acxxcxx.zecwear.wear.WearActivity

/**
 * Shows the "incoming payment" notification on the watch.
 *
 * The amount appears only if [IncomingNotice.amount] is set, which needs the user's opt-in on the
 * phone. Even then the public version, shown where the content is hidden (for example on a
 * locked watch), carries no amount. One notification is kept and replaced, never stacked.
 */
object IncomingNotifier {
    private const val CHANNEL_ID = "incoming_payments"
    private const val NOTIFICATION_ID = 1

    fun show(
        context: Context,
        notice: IncomingNotice,
    ) {
        if (!allowed(context)) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val title = context.resources.getQuantityString(R.plurals.incoming_payments, notice.payments, notice.payments)
        val text =
            notice.amount?.let { context.getString(R.string.incoming_amount, it.toZecString(), notice.unit) }
                ?: context.getString(R.string.incoming_open_app)
        val public =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(context.getString(R.string.incoming_open_app))
                .build()
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(public)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
        ) {
            manager.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun allowed(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private fun openApp(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, WearActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
