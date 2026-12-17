package kr.co.kwc1998.kakaosmartforwarder

import android.app.Activity
import android.app.AlertDialog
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
        root.addView(TextView(this).apply {
            text = "개인정보 안내: 알림 접근을 허용하면 이 앱은 카카오톡 알림에 표시된 대화방 이름, 보낸 사람 및 메시지 내용을 키워드 확인과 전달 기능을 위해 읽을 수 있습니다. 감지 내용과 이력은 이 휴대폰 앱 내부에만 저장되며 별도 서버로 전송하지 않습니다. 알림 접근을 언제든지 시스템 설정에서 끌 수 있고, 아래 버튼으로 저장된 이력을 삭제할 수 있습니다."
            textSize = 14f
        })
        root.addView(Button(this).apply {
            text = "개인정보 처리방침 보기"
            setOnClickListener { showPrivacyPolicy() }
        })
        status = TextView(this).apply { textSize = 15f }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "1. 알림 접근 권한 설정"
            setOnClickListener { requestNotificationAccess() }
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
            text = "알림 접근 권한 설정 열기"
            setOnClickListener { requestNotificationAccess() }
        })
        root.addView(Button(this).apply {
            text = "최근 메시지를 카카오톡으로 전달"
            setOnClickListener { forwardLatest() }
        })
        root.addView(Button(this).apply {
            text = "감지 이력 및 최근 메시지 삭제"
            setOnClickListener { confirmClearLocalData() }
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

    private fun showPrivacyPolicy() {
        val policy = """
개인정보 처리방침 — 카톡 스마트 전달

1. 처리하는 정보와 목적
알림 접근 권한을 허용하면 카카오톡 알림에 표시된 대화방 이름, 발신자 표시 및 메시지 내용을 읽어 키워드 일치 여부를 확인하고 감지 이력을 표시합니다.

2. 저장 및 전송
감지 내용과 설정은 이 휴대폰의 앱 내부 저장소에 보관됩니다. 앱은 인터넷 접근 권한을 선언하지 않으며 자체 서버로 데이터를 전송하지 않습니다. Android 앱 백업은 비활성화되어 있습니다.

3. 외부 앱 공유
사용자가 전달 기능을 누르고 Android 공유 화면에서 앱을 선택한 경우에만 메시지 본문이 선택한 앱으로 전달됩니다. 외부 앱의 처리는 해당 앱 사업자의 정책을 따릅니다.

4. 보유 기간과 삭제
감지 이력은 앱의 '감지 이력 및 최근 메시지 삭제' 기능으로 삭제할 수 있습니다. 앱 제거 또는 앱 데이터 삭제 시에도 앱 내부 저장 데이터가 삭제됩니다. 키워드 및 전달 설정은 이력 삭제 후에도 유지됩니다.

5. 권한 선택
알림 접근 권한은 Android 설정에서 언제든지 해제할 수 있습니다. 권한을 해제하면 알림 감지가 중단됩니다.

6. 개발자 문의
정식 배포 전 실제 개발자 정보와 문의 이메일을 개인정보 처리방침 공개 페이지에 기재할 예정입니다.
""".trimIndent()
        AlertDialog.Builder(this)
            .setTitle("개인정보 처리방침")
            .setMessage(policy)
            .setPositiveButton("확인", null)
            .show()
    }

    private fun requestNotificationAccess() {
        AlertDialog.Builder(this)
            .setTitle("알림 접근 권한 안내")
            .setMessage(
                "카톡 스마트 전달은 키워드 메시지를 찾기 위해 카카오톡 알림에 표시된 대화방 이름, 보낸 사람 및 메시지 내용을 읽습니다. 읽은 내용은 이 기기의 앱 내부에 감지 이력으로 저장되며 외부 서버로 전송하지 않습니다. 알림 접근을 허용하지 않으면 자동 감지는 작동하지 않습니다. 동의하지 않으면 취소할 수 있으며, 허용한 뒤에도 Android 설정에서 언제든지 권한을 해제할 수 있습니다."
            )
            .setNegativeButton("취소", null)
            .setPositiveButton("동의하고 설정 열기") { _, _ ->
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            .show()
    }

    private fun confirmClearLocalData() {
        AlertDialog.Builder(this)
            .setTitle("저장된 감지 이력 삭제")
            .setMessage("최근 메시지와 감지 이력을 이 휴대폰에서 삭제하시겠습니까? 키워드 및 전달 설정은 유지됩니다.")
            .setNegativeButton("취소", null)
            .setPositiveButton("삭제") { _, _ ->
                prefs().edit()
                    .remove("history")
                    .remove("latest_message")
                    .remove("latest_body")
                    .remove("latest_timestamp")
                    .remove("last_event_key")
                    .apply()
                refresh()
                Toast.makeText(this, "감지 이력을 삭제했습니다.", Toast.LENGTH_SHORT).show()
            }
            .show()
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
