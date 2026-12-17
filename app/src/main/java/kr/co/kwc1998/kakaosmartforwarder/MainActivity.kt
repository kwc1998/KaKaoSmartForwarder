package kr.co.kwc1998.kakaosmartforwarder

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var latest: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 40)
        }
        root.addView(TextView(this).apply {
            text = "카톡 스마트 전달"
            textSize = 26f
        })
        status = TextView(this).apply { textSize = 16f; text = "메시지 감지: 준비 중" }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "알림 접근 권한 설정"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "최근 감지 메시지 새로고침"
            setOnClickListener { refreshLatest() }
        })
        latest = TextView(this).apply { textSize = 16f; text = "아직 감지된 메시지가 없습니다." }
        root.addView(latest)
        setContentView(root)
        refreshLatest()
    }

    override fun onResume() {
        super.onResume()
        refreshLatest()
    }

    private fun refreshLatest() {
        val prefs = getSharedPreferences("forwarder", MODE_PRIVATE)
        latest.text = prefs.getString("latest_message", null)
            ?.let { "최근 감지 메시지\n$it" } ?: "아직 감지된 메시지가 없습니다."
        status.text = "메시지 감지: 알림 접근 권한을 설정해 주세요."
    }
}
