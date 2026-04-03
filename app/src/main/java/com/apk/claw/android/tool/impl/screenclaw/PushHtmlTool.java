package com.apk.claw.android.tool.impl.screenclaw;

import android.os.Handler;
import android.os.Looper;
import android.webkit.WebView;

import com.apk.claw.android.tool.BaseTool;
import com.apk.claw.android.tool.ToolParameter;
import com.apk.claw.android.tool.ToolResult;
import com.apk.claw.android.ui.screenclaw.WebViewHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class PushHtmlTool extends BaseTool {

    @Override
    public String getName() {
        return "push_html";
    }

    @Override
    public String getDisplayName() {
        return "推送 HTML";
    }

    @Override
    public String getDescriptionEN() {
        return "Push HTML content to the main display WebView for full-screen rendering. " +
               "This shows the HTML on the device's main screen.";
    }

    @Override
    public String getDescriptionCN() {
        return "将 HTML 内容推送到主展示 WebView 全屏渲染。在确认 HTML 效果后（先用 render_html + webview_screenshot 预览）使用此工具将内容展示到主屏幕。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
            new ToolParameter("html", "string", "HTML 内容", true),
            new ToolParameter("base_url", "string", "Base URL for resolving relative links (optional)", false)
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        String html = requireString(params, "html");
        String baseUrl = optionalString(params, "base_url", null);

        WebView mainWebView = WebViewHolder.INSTANCE.getMainWebView();
        if (mainWebView == null) {
            return ToolResult.error("主 WebView 未初始化");
        }

        try {
            Handler mainHandler = new Handler(Looper.getMainLooper());
            mainHandler.post(() -> {
                if (baseUrl != null && !baseUrl.isEmpty()) {
                    mainWebView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null);
                } else {
                    mainWebView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
                }
            });
            return ToolResult.success("HTML 已推送到主屏幕 WebView");
        } catch (Exception e) {
            return ToolResult.error("推送 HTML 失败: " + e.getMessage());
        }
    }
}
