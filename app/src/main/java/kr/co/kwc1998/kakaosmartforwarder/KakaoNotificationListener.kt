package kr.co.kwc1998.kakaosmartforwarder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class KakaoNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.kakao.talk") return
        val p = getSharedPreferences("forwarder", MODE_PRIVATE)
        if (!p.getBoolean("enabled", true) || p.getBoolean("paused", false)) return

        val extras = sbn.notification.extras
        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val message = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val room = (extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?: extras.getCharSequence("android.summaryText"))?.toString().orEmpty()
        if (message.isBlank() || message == "새로운 메시지가 있습니다.") return

        val common = p.getString("common_keywords", "").orEmpty()
            .split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }
        val rules = p.getString("room_rules", "").orEmpty().lines().mapNotNull { line ->
            val parts = line.split('=', limit = 2)
            if (parts.size != 2) null else parts[0].trim() to parts[1].split(',').map { it.trim() }.filter { it.isNotEmpty() }
        }
        val roomKeywords = rules.firstOrNull { room.contains(it.first, ignoreCase = true) }?.second.orEmpty()
        val matches = common.any { message.contains(it, ignoreCase = true) } ||
            roomKeywords.any { message.contains(it, ignoreCase = true) }
        if ((common.isNotEmpty() || roomKeywords.isNotEmpty()) && !matches) return

        val key = "${sbn.key}:${message}"
        if (p.getString("last_event_key", "") == key) return
        val roomLabel = room.ifBlank { sender }
        val line = "[$roomLabel] $message"
        val history = (line + "\n" + p.getString("history", "").orEmpty()).take(5000)
        p.edit().putString("last_event_key", key)
            .putString("latest_message", line)
            .putString("latest_body", message)
            .putString("history", history)
            .putLong("latest_timestamp", System.currentTimeMillis())
            .apply()
        showMatchNotification(line)
    }

    private fun showMatchNotification(message: String) {
        val manager = getSystemService(NotificationManager::class.java)
        val channelId = "matched_messages"
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(
                channelId, "키워드 감지 메시지", NotificationManager.IMPORTANCE_HIGH
            ))
        }
        val openApp = PendingIntent.getActivity(this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val forwardIntent = Intent(this, ForwardMessageReceiver::class.java)
        val forwardPending = PendingIntent.getBroadcast(this, 1, forwardIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else Notification.Builder(this)
        val notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("카톡 스마트 전달 - 키워드 감지")
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_menu_send, "전달", forwardPending)
            .setAutoCancel(true).build()
        manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
