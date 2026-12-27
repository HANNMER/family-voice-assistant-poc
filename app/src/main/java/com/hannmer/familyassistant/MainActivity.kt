package com.hannmer.familyassistant

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var transcript: TextView
    private lateinit var status: TextView
    private val speechRequestCode = 1001
    private val audioPermissionRequestCode = 1002

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildContentView())
        refreshServiceStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshServiceStatus()
    }

    private fun buildContentView(): ScrollView {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 48)
        }
        val title = TextView(this).apply {
            text = "家庭语音助手"
            textSize = 28f
            gravity = Gravity.CENTER
        }
        val hint = TextView(this).apply {
            text = "第一阶段：语音入口与手机界面观察"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }
        status = TextView(this).apply {
            textSize = 15f
            setPadding(0, 0, 0, 20)
        }
        transcript = TextView(this).apply {
            text = "还没有识别到语音。"
            textSize = 17f
            setPadding(0, 20, 0, 20)
        }

        content.addView(title)
        content.addView(hint)
        content.addView(status)
        content.addView(button("按住说话（测试）") { startSpeechRecognition() })
        content.addView(transcript)
        content.addView(button("打开无障碍设置") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        content.addView(button("读取当前界面状态") { showWindowSummary() })
        content.addView(button("打开抖音") { launchPackage("com.ss.android.ugc.aweme") })
        content.addView(button("打开微信") { launchPackage("com.tencent.mm") })

        return ScrollView(this).apply { addView(content) }
    }

    private fun button(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        textSize = 18f
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { setMargins(0, 8, 0, 8) }
    }

    private fun startSpeechRecognition() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), audioPermissionRequestCode)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.SIMPLIFIED_CHINESE.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出要做的事情")
        }
        try {
            startActivityForResult(intent, speechRequestCode)
        } catch (_: Exception) {
            Toast.makeText(this, "当前手机没有可用的语音识别服务", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Android's compatibility callback is sufficient for this first prototype.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != speechRequestCode || resultCode != Activity.RESULT_OK) return
        val result = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
        transcript.text = if (result.isBlank()) "没有识别到语音。" else "识别结果：$result\n指令类型：${AssistantCommandParser.parse(result)}"
        handleCommand(AssistantCommandParser.parse(result))
    }

    private fun handleCommand(command: AssistantCommand) {
        when (command) {
            AssistantCommand.OPEN_DOUYIN -> launchPackage("com.ss.android.ugc.aweme")
            AssistantCommand.CALL_VIDEO -> Toast.makeText(this, "视频通话工作流将在真机 UI 验证后接入，当前不拨打真实电话。", Toast.LENGTH_LONG).show()
            AssistantCommand.STOP_MEDIA -> Toast.makeText(this, "停止媒体播放将在确认系统控制方案后接入。", Toast.LENGTH_SHORT).show()
            AssistantCommand.NETWORK_HELP -> startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            AssistantCommand.UNKNOWN -> Toast.makeText(this, "我还没学会这句话，请换一种说法。", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchPackage(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(this, "手机上没有安装对应应用", Toast.LENGTH_SHORT).show()
        } else {
            startActivity(intent)
        }
    }

    private fun showWindowSummary() {
        val service = FamilyAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "请先在无障碍设置中开启家庭语音助手", Toast.LENGTH_LONG).show()
            return
        }
        val summary = service.currentWindowSummary()
        status.text = "当前应用：${summary.packageName ?: "未知"}\n界面节点：${summary.nodeCount}\n文本节点：${summary.textNodeCount}"
    }

    private fun refreshServiceStatus() {
        val enabled = isAccessibilityServiceEnabled(this)
        status.text = if (enabled) "无障碍服务：已开启" else "无障碍服务：未开启（点击下方按钮设置）"
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, FamilyAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
