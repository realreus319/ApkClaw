package com.apk.claw.android.ui.screenclaw

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apk.claw.android.ClawApplication
import com.apk.claw.android.R
import com.apk.claw.android.agent.AgentCallback
import com.apk.claw.android.agent.AgentConfig
import com.apk.claw.android.agent.AgentService
import com.apk.claw.android.agent.AgentServiceFactory
import com.apk.claw.android.agent.LlmProvider
import com.apk.claw.android.channel.ChannelManager
import com.apk.claw.android.channel.wechat.WeChatApiClient
import com.apk.claw.android.tool.ToolResult
import com.apk.claw.android.utils.KVUtils
import com.apk.claw.android.utils.XLog
import com.apk.claw.android.widget.LoadingDialog
import com.apk.claw.android.widget.QRCodeDialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val content: String,
    val isAgent: Boolean,
    val toolName: String? = null,
    val toolSuccess: Boolean? = null,
)

data class ScreenClawUiState(
    val htmlContent: String = "",
    val chatMessages: List<ChatMessage> = emptyList(),
    val isAgentRunning: Boolean = false,
    val currentRound: Int = 0,
    val isConfigured: Boolean = KVUtils.hasLlmConfig(),
)

class ScreenClawViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ScreenClawUiState())
    val uiState: StateFlow<ScreenClawUiState> = _uiState.asStateFlow()

    private var agentService: AgentService? = null
    private val pendingBuffer = StringBuilder()

    init {
        initAgent()
    }

    private fun initAgent() {
        if (!KVUtils.hasLlmConfig()) return
        try {
            agentService = AgentServiceFactory.create()
            agentService?.initialize(buildAgentConfig())
        } catch (_: Exception) {
            // Agent 初始化失败（可能是网络问题），静默处理，等用户配置好再试
        }
    }

    private fun buildAgentConfig(): AgentConfig {
        var baseUrl = KVUtils.getLlmBaseUrl().trim()
        if (baseUrl.isEmpty()) baseUrl = "https://api.openai.com/v1"
        return AgentConfig(
            apiKey = KVUtils.getLlmApiKey(),
            baseUrl = baseUrl,
            modelName = KVUtils.getLlmModelName(),
            temperature = 0.1,
            maxIterations = 60,
            provider = try {
                LlmProvider.valueOf(KVUtils.getLlmProvider())
            } catch (_: Exception) {
                LlmProvider.OPENAI
            },
            streaming = KVUtils.getLlmStreaming(),
        )
    }

    /**
     * 重新加载 LLM 配置（SettingsScreen 保存后调用）
     */
    fun reloadConfig() {
        _uiState.value = _uiState.value.copy(isConfigured = KVUtils.hasLlmConfig())
        try {
            agentService?.updateConfig(buildAgentConfig())
        } catch (_: Exception) {
            // ignore
        }
    }

    /**
     * 用户发送消息，触发 Agent 执行
     */
    fun sendMessage(text: String) {
        if (text.isBlank()) return

        appendUserMessage(text)

        val svc = agentService
        if (svc == null) {
            appendAgentMessage("Agent 未配置，请在设置中配置 LLM")
            return
        }

        pendingBuffer.clear()
        _uiState.value = _uiState.value.copy(isAgentRunning = true, currentRound = 0)

        svc.executeTask(text, object : AgentCallback {
            override fun onLoopStart(round: Int) {
                viewModelScope.launch(Dispatchers.Main) {
                    flushPendingBuffer()
                    _uiState.value = _uiState.value.copy(currentRound = round)
                }
            }

            override fun onContent(round: Int, content: String) {
                pendingBuffer.append(content)
            }

            override fun onToolCall(round: Int, toolId: String, toolName: String, parameters: String) {
                viewModelScope.launch(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(
                        chatMessages = _uiState.value.chatMessages + ChatMessage(
                            content = "🔧 $toolName($parameters)",
                            isAgent = true,
                            toolName = toolName,
                            toolSuccess = null,
                        )
                    )
                }
            }

            override fun onToolResult(
                round: Int,
                toolId: String,
                toolName: String,
                parameters: String,
                result: ToolResult,
            ) {
                viewModelScope.launch(Dispatchers.Main) {
                    val msg = ChatMessage(
                        content = if (result.isSuccess) result.data ?: "✓" else "✗ ${result.error}",
                        isAgent = true,
                        toolName = toolName,
                        toolSuccess = result.isSuccess,
                    )
                    _uiState.value = _uiState.value.copy(
                        chatMessages = _uiState.value.chatMessages + msg,
                    )
                }
            }

            override fun onComplete(round: Int, finalAnswer: String, totalTokens: Int) {
                viewModelScope.launch(Dispatchers.Main) {
                    flushPendingBuffer()
                    if (finalAnswer.isNotEmpty()) {
                        appendAgentMessage(finalAnswer)
                    }
                    _uiState.value = _uiState.value.copy(isAgentRunning = false)
                }
            }

            override fun onError(round: Int, error: Exception, totalTokens: Int) {
                viewModelScope.launch(Dispatchers.Main) {
                    flushPendingBuffer()
                    appendAgentMessage("错误: ${error.message}")
                    _uiState.value = _uiState.value.copy(isAgentRunning = false)
                }
            }

            override fun onSystemDialogBlocked(round: Int, totalTokens: Int) {
                viewModelScope.launch(Dispatchers.Main) {
                    flushPendingBuffer()
                    appendAgentMessage("检测到系统弹窗阻塞，请手动处理后重试")
                    _uiState.value = _uiState.value.copy(isAgentRunning = false)
                }
            }
        })
    }

    /** 推送 HTML 到主 WebView 展示 */
    fun pushHtml(html: String) {
        viewModelScope.launch(Dispatchers.Main) {
            _uiState.value = _uiState.value.copy(htmlContent = html)
        }
    }

    /** 取消当前正在运行的任务 */
    fun cancelTask() {
        agentService?.cancel()
        _uiState.value = _uiState.value.copy(isAgentRunning = false)
    }

    /** 清空聊天历史 */
    fun clearChat() {
        _uiState.value = _uiState.value.copy(chatMessages = emptyList())
    }

    private fun appendUserMessage(text: String) {
        _uiState.value = _uiState.value.copy(
            chatMessages = _uiState.value.chatMessages + ChatMessage(
                content = text,
                isAgent = false,
            )
        )
    }

    private fun appendAgentMessage(text: String) {
        _uiState.value = _uiState.value.copy(
            chatMessages = _uiState.value.chatMessages + ChatMessage(
                content = text,
                isAgent = true,
            )
        )
    }

    private fun flushPendingBuffer() {
        if (pendingBuffer.isNotEmpty()) {
            appendAgentMessage(pendingBuffer.toString())
            pendingBuffer.clear()
        }
    }

    fun isWeChatBound(): Boolean = KVUtils.getWechatBotToken().isNotEmpty()

    /**
     * 微信扫码绑定：显示二维码 → 轮询确认 → 保存凭证
     */
    fun startWeChatLogin(context: Context) {
        viewModelScope.launch {
            val loadingDialog = LoadingDialog.show(context, context.getString(R.string.channel_config_wechat_scanning))
            try {
                val apiClient = WeChatApiClient()
                val qrResult = withContext(Dispatchers.IO) { apiClient.getQrCode() }
                loadingDialog.dismiss()

                if (qrResult == null) {
                    Toast.makeText(context, R.string.wechat_qr_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val qrBitmap = generateQrBitmap(qrResult.qrcodeImgContent, 512)
                if (qrBitmap == null) {
                    Toast.makeText(context, R.string.wechat_qr_failed, Toast.LENGTH_SHORT).show()
                    return@launch
                }

                var pollingJob: Job? = null
                val dialog = QRCodeDialog.show(
                    context = context,
                    title = context.getString(R.string.channel_config_wechat_title),
                    subtitle = context.getString(R.string.channel_config_wechat_tip),
                    qrBitmap = qrBitmap,
                    onClose = { pollingJob?.cancel() }
                )
                pollingJob = startWeChatQrPolling(context, dialog, apiClient, qrResult.qrcode)
            } catch (e: Exception) {
                loadingDialog.dismiss()
                XLog.e(TAG, "微信扫码登录失败", e)
                Toast.makeText(context, R.string.wechat_qr_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startWeChatQrPolling(
        context: Context,
        dialog: QRCodeDialog,
        apiClient: WeChatApiClient,
        qrcode: String,
    ): Job {
        return viewModelScope.launch {
            while (isActive) {
                delay(2000)
                if (!dialog.isShowing) break
                try {
                    val authResult = withContext(Dispatchers.IO) { apiClient.pollQrCodeStatus(qrcode) }
                    if (authResult != null) {
                        KVUtils.setWechatBotToken(authResult.botToken)
                        KVUtils.setWechatApiBaseUrl(authResult.baseUrl)
                        ChannelManager.reinitWeChatFromStorage()
                        dialog.showStatusOverlay(ClawApplication.instance.getString(R.string.channel_config_wechat_confirmed))
                        delay(1500)
                        dialog.dismiss()
                        break
                    }
                } catch (_: Exception) {
                    // 网络异常静默重试
                }
            }
        }
    }

    private fun generateQrBitmap(content: String, size: Int): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bitmap.setPixel(x, y, if (matrix.get(x, y)) Color.BLACK else Color.WHITE)
                }
            }
            bitmap
        } catch (e: Exception) {
            XLog.e(TAG, "生成二维码失败", e)
            null
        }
    }

    fun unbindWeChat() {
        val accountId = KVUtils.getWechatBotToken().substringBefore(":").ifEmpty { "default" }
        com.apk.claw.android.channel.wechat.WeChatInbound.clearContextTokensForAccount(accountId)
        KVUtils.setWechatBotToken("")
        KVUtils.setWechatApiBaseUrl("")
        KVUtils.setWechatUpdatesCursor("")
        ChannelManager.reinitWeChatFromStorage()
    }

    companion object {
        private const val TAG = "ScreenClawViewModel"
    }
}
