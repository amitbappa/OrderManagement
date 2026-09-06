package com.thinking.customerorder.dev.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.thinking.customerorder.dev.CustomerMainActivity
import com.thinking.customerorder.dev.R
import com.thinking.orderapplication.data.local.TokenStorage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FoodNestMessagingService : FirebaseMessagingService() {
    @Inject lateinit var tokenRegistrar: NotificationTokenRegistrar
    @Inject lateinit var tokenStorage: TokenStorage
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        scope.launch { tokenRegistrar.registerIfAuthenticated(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val payload = NotificationPushPayload.parse(message.data) ?: return
        scope.launch {
            if (tokenStorage.currentToken().isNullOrBlank()) return@launch
            show(payload)
        }
    }

    private fun show(payload: NotificationPushPayload) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(
            NOTIFICATION_CHANNEL_ID, "FoodNest updates", NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = "Order, payment and account updates from FoodNest" })
        val intent = Intent(this, CustomerMainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (payload.orderId != null && payload.orderChannel != null) {
                data = Uri.parse("foodnest://orders/${payload.orderChannel.name}/${payload.orderId}")
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this, payload.aggregateId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_customer_launcher)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        manager.notify(payload.notificationId.hashCode(), notification)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private companion object { const val NOTIFICATION_CHANNEL_ID = "foodnest_order_updates_v1" }
}
