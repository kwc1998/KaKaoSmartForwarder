package kr.co.kwc1998.kakaosmartforwarder

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var commonKeywords: EditText
    private lateinit var roomRules: EditText
    private lateinit var destinations: EditText
    private lateinit var status: TextView
    private lateinit var latest: TextView
    private lateinit var autoMode: CheckBox
    private lateinit var enabled: CheckBox
    private lateinit var paused: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 48)
        }
        scroll.addView(root)
        root.addView(TextView(this).apply { text = "카톡 스마트 전달"; textSize = 26f })
        root.addView(TextView(this).apply {
            text = "카카오톡 알림에 표시된 메시지를 감지합니다. 알림 미리보기가 켜져 있어야 합니다."
            textSize = 14f
        })
        status = TextView(this).apply { textSize = 15f }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "1. 알림 접근 권한 설정"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })
        enabled = CheckBox(this).apply { text = "메시지 감지 사용" }
        paused = CheckBox(this).apply { text = "전달 일시정지" }
        autoMode = CheckBox(this).apply { text = "자동 전달 모드 (현재 미지원)" }
        root.addView(enabled); root.addView(paused); root.addView(autoMode)

        commonKeywords = edit(root, "공통 키워드 (쉼표로 구분)", "긴급,공지")
        roomRules = edit(root, "채팅방별 키워드 (한 줄에 방이름=키워드1,키워드2)", "")
        destinations = edit(root, "전달 대상 채팅방 이름 (쉼표로 구분)", "")
        root.addView(TextView(this).apply {
            text = "현재 버전은 알림 감지와 키워드 필터, 이력 기록 및 사용자가 확인하는 공유 전달을 제공합니다. 지정한 방으로 무인 자동 발송하는 기능은 아직 지원하지 않습니다."
            textSize = 13f
        })
        root.addView(Button(this).apply {
            text = "설정 저장"
            setOnClickListener { saveSettings(); Toast.makeText(this@MainActivity, "설정을 저장했습니다.", Toast.LENGTH_SHORT).show() }
        })
        root.addView(Button(this).apply {
            text = "알림 권한 설정 열기"
            setOnClickListener { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "최근 메시지를 카카오톡으로 전달"
            setOnClickListener { forwardLatest() }
        })
        root.addView(Button(this).apply { text = "최근 감지 이력 새로고침"; setOnClickListener { refresh() } })
        latest = TextView(this).apply { textSize = 14f }
        root.addView(latest)
        setContentView(scroll)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
        }
        loadSettings()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refresh()
    }

    private fun edit(root: LinearLayout, label: String, hintText: String): EditText {
        root.addView(TextView(this).apply { text = label; textSize = 16f })
        return EditText(this).also {
            it.hint = hintText
            it.minLines = if (label.startsWith("채팅방별")) 3 else 2
            it.setSingleLine(false)
            root.addView(it, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun prefs() = getSharedPreferences("forwarder", MODE_PRIVATE)

    private fun loadSettings() {
        commonKeywords.setText(prefs().getString("common_keywords", ""))
        roomRules.setText(prefs().getString("room_rules", ""))
        destinations.setText(prefs().getString("destinations", ""))
        enabled.isChecked = prefs().getBoolean("enabled", true)
        paused.isChecked = prefs().getBoolean("paused", false)
        autoMode.isChecked = prefs().getBoolean("auto_mode", false)
    }

    private fun saveSettings() {
        prefs().edit()
            .putString("common_keywords", commonKeywords.text.toString())
            .putString("room_rules", roomRules.text.toString())
            .putString("destinations", destinations.text.toString())
            .putBoolean("enabled", enabled.isChecked)
            .putBoolean("paused", paused.isChecked)
            .putBoolean("auto_mode", autoMode.isChecked)
            .apply()
        refresh()
    }

    private fun forwardLatest() {
        val body = prefs().getString("latest_body", "").orEmpty()
        if (body.isBlank()) {
            Toast.makeText(this, "전달할 감지 메시지가 없습니다.", Toast.LENGTH_SHORT).show()
            return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        startActivity(Intent.createChooser(send, "전달할 카카오톡 대화방 선택"))
    }

    private fun hasNotificationAccess(): Boolean {
        val enabledListeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val component = ComponentName(this, KakaoNotificationListener::class.java).flattenToString()
        return enabledListeners.split(':').any { it.equals(component, ignoreCase = true) }
    }

    private fun refresh() {
        val p = prefs()
        val access = if (hasNotificationAccess()) "허용됨" else "필요함"
        status.text = "알림 접근: $access\n감지: " +
            (if (p.getBoolean("enabled", true)) "사용" else "중지") +
            "  |  전달: " + (if (p.getBoolean("paused", false)) "일시정지" else "활성")
        latest.text = p.getString("history", "아직 기록된 메시지가 없습니다.")
    }

    override fun onPause() {
        if (::commonKeywords.isInitialized) saveSettings()
        super.onPause()
    }
}
