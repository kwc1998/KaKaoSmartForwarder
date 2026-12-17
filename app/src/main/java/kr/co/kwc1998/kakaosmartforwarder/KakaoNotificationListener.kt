package kr.co.kwc1998.kakaosmartforwarder

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class KakaoNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != "com.kakao.talk") return
        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        if (text.isBlank()) return
        getSharedPreferences("forwarder", MODE_PRIVATE).edit()
            .putString("latest_message", "$title\n$text")
            .putLong("latest_timestamp", System.currentTimeMillis())
            .apply()
    }
}
