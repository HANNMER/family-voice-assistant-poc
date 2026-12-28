package com.hannmer.familyassistant

import org.junit.Assert.assertEquals
import org.junit.Test

class AssistantCommandParserTest {
    @Test fun parsesVideoCall() {
        assertEquals(AssistantCommand.CALL_VIDEO, AssistantCommandParser.parse("给俺孙女打个微信视频电话"))
    }

    @Test fun parsesDouyin() {
        assertEquals(AssistantCommand.OPEN_DOUYIN, AssistantCommandParser.parse("打开抖音"))
    }

    @Test fun parsesNetworkHelp() {
        assertEquals(AssistantCommand.NETWORK_HELP, AssistantCommandParser.parse("手机咋没网了"))
    }

    @Test fun unknownIsSafe() {
        assertEquals(AssistantCommand.UNKNOWN, AssistantCommandParser.parse("删除所有照片"))
    }
}
