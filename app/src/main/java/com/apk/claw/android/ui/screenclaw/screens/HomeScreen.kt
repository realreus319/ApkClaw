package com.apk.claw.android.ui.screenclaw.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apk.claw.android.ui.screenclaw.ScreenClawViewModel
import com.apk.claw.android.ui.screenclaw.WebViewHolder
import com.apk.claw.android.ui.screenclaw.components.ChatBottomSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    viewModel: ScreenClawViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val backgroundColor = MaterialTheme.colorScheme.background.toArgb()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {

        // ── 测试 WebView（完全隐藏）─────────────────────────────
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    alpha = 0f
                    visibility = android.view.View.VISIBLE
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = false
                        displayZoomControls = false
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            @Suppress("USE_EXPERIMENTAL_API")
                            settings.safeBrowsingEnabled = true
                        }
                    }
                    isHorizontalScrollBarEnabled = false
                    isVerticalScrollBarEnabled = false

                    webViewClient = object : WebViewClient() {}

                    addJavascriptInterface(
                        JsInterface(this) { _, _ -> },
                        "AndroidScreenClaw",
                    )

                    WebViewHolder.setTestWebView(this)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent),
        )

        // ── 主展示 WebView（全屏）─────────────────────────────
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    setBackgroundColor(backgroundColor)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = false
                        displayZoomControls = false
                        mediaPlaybackRequiresUserGesture = false
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {}
                        override fun onPageFinished(view: WebView?, url: String?) {}
                    }

                    WebViewHolder.setMainWebView(this)
                }
            },
            update = { webView ->
                if (uiState.htmlContent.isNotEmpty()) {
                    webView.loadDataWithBaseURL(null, uiState.htmlContent, "text/html", "UTF-8", null)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        // ── 聊天抽屉 + FAB ──────────────────────────────────
        if (sheetState.isVisible) {
            ChatBottomSheet(
                messages = uiState.chatMessages,
                isAgentRunning = uiState.isAgentRunning,
                onSendMessage = { viewModel.sendMessage(it) },
                onCancelTask = { viewModel.cancelTask() },
                onClearChat = { viewModel.clearChat() },
                onNavigateToSettings = onNavigateToSettings,
                sheetState = sheetState,
            )
        } else {
            // Sheet 隐藏时显示 FAB，点击可重新拉起
            FloatingActionButton(
                onClick = { scope.launch { sheetState.show() } },
                modifier = Modifier.padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = "打开聊天",
                )
            }
        }

        // ── 顶部栏（透明）────────────────────────────────
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                )
            },
            floatingActionButton = {
                if (!sheetState.isVisible) {
                    FloatingActionButton(
                        onClick = { scope.launch { sheetState.show() } },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "打开聊天",
                        )
                    }
                }
            },
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                // 占位，让 Scaffold 正常工作
            }
        }
    }
}

/**
 * 供 JavaScript 调用的 Android 接口
 */
@Suppress("JAVA_TYPE_IN_CLASS_ONCE_PRIMITIVE")
class JsInterface(
    private val webView: WebView,
    private val onResult: (success: Boolean, data: String) -> Unit,
) {
    fun onScreenshotReady(base64: String) {
        Handler(Looper.getMainLooper()).post { onResult(true, base64) }
    }

    fun onScreenshotError(error: String) {
        Handler(Looper.getMainLooper()).post { onResult(false, error) }
    }
}
