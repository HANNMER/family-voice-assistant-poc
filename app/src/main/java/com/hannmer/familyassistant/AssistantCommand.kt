package com.hannmer.familyassistant

/** Small, deterministic command vocabulary for the first prototype. */
enum class AssistantCommand {
    CALL_VIDEO,
    OPEN_DOUYIN,
    STOP_MEDIA,
    NETWORK_HELP,
    UNKNOWN,
}

object AssistantCommandParser {
    fun parse(raw: String): AssistantCommand {
        val text = raw.trim().lowercase()
        if (text.isEmpty()) return AssistantCommand.UNKNOWN

        return when {
            (text.contains("视频") || text.contains("微信")) &&
                (text.contains("电话") || text.contains("联系") || text.contains("打")) ->
                AssistantCommand.CALL_VIDEO
            text.contains("抖音") && (text.contains("打开") || text.contains("看") || text.contains("刷")) ->
                AssistantCommand.OPEN_DOUYIN
            (text.contains("关") || text.contains("停") || text.contains("不看")) &&
                (text.contains("视频") || text.contains("抖音") || text.contains("声音") || text.contains("响")) ->
                AssistantCommand.STOP_MEDIA
            text.contains("没网") || text.contains("网络") || text.contains("流量") || text.contains("无线网") ->
                AssistantCommand.NETWORK_HELP
            else -> AssistantCommand.UNKNOWN
        }
    }
}
