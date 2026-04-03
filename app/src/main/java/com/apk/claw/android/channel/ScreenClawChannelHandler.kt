package com.apk.claw.android.channel

import java.io.File

/**
 * ScreenClaw 本地合成渠道处理器。
 * 所有方法均为空实现——消息不发送到远程服务器，
 * 而是通过 [com.apk.claw.android.ui.screenclaw.ScreenClawViewModel] 的 AgentCallback 直接路由到 BottomSheet UI。
 */
class ScreenClawChannelHandler : ChannelHandler {

    override val channel: Channel = Channel.SCREENCLAW

    override fun isConnected(): Boolean = true

    override fun init() {}

    override fun disconnect() {}

    override fun reinitFromStorage() {}

    override fun sendMessage(content: String, messageID: String) {
        // 消息由 ScreenClawViewModel 的 AgentCallback 直接消费，不通过 ChannelManager 路由
    }

    override fun sendImage(imageBytes: ByteArray, messageID: String) {}

    override fun sendFile(file: File, messageID: String) {}

    override fun flushMessages() {}

    override fun getLastSenderId(): String? = null

    override fun sendMessageToUser(userId: String, content: String) {}

    override fun restoreRoutingContext(targetUserId: String) {}
}
