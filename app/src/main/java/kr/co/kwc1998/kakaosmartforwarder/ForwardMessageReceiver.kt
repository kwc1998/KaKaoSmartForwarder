package kr.co.kwc1998.kakaosmartforwarder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ForwardMessageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val body = context.getSharedPreferences("forwarder", Context.MODE_PRIVATE)
            .getString("latest_body", "").orEmpty()
        if (body.isBlank()) return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(send, "카카오톡으로 전달").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
