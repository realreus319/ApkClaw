package com.apk.claw.android.ui.screenclaw

import android.webkit.WebView

/**
 * 持有 ScreenClaw 两个 WebView 实例的单例，供 Agent 工具访问。
 * [mainWebView] — 全屏展示的主 WebView
 * [testWebView] — 隐藏的测试 WebView，用于渲染 HTML 和截图
 *
 * 线程安全：使用 @Volatile + synchronized 保护
 */
object WebViewHolder {

    @Volatile
    private var mainWebView: WebView? = null

    @Volatile
    private var testWebView: WebView? = null

    fun setMainWebView(wv: WebView) {
        synchronized(this) {
            mainWebView = wv
        }
    }

    fun setTestWebView(wv: WebView) {
        synchronized(this) {
            testWebView = wv
        }
    }

    fun getMainWebView(): WebView? = mainWebView

    fun getTestWebView(): WebView? = testWebView

    fun clear() {
        synchronized(this) {
            mainWebView = null
            testWebView = null
        }
    }
}
