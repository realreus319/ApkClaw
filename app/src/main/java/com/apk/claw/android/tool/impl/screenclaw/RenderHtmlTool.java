package com.apk.claw.android.tool.impl.screenclaw;

import android.os.Handler;
import android.os.Looper;
import android.webkit.WebView;

import com.apk.claw.android.tool.BaseTool;
import com.apk.claw.android.tool.ToolParameter;
import com.apk.claw.android.tool.ToolResult;
import com.apk.claw.android.ui.screenclaw.WebViewHolder;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class RenderHtmlTool extends BaseTool {

    @Override
    public String getName() {
        return "render_html";
    }

    @Override
    public String getDisplayName() {
        return "渲染 HTML";
    }

    @Override
    public String getDescriptionEN() {
        return "Render HTML content in the hidden test WebView. Use this to preview HTML before pushing it to the main display. " +
               "Use webview_screenshot after this to capture the rendered result.";
    }

    @Override
    public String getDescriptionCN() {
        return "在隐藏的测试 WebView 中渲染 HTML 内容。用此工具预览 HTML，再用 webview_screenshot 截图确认效果。";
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

        WebView testWebView = WebViewHolder.INSTANCE.getTestWebView();
        if (testWebView == null) {
            return ToolResult.error("测试 WebView 未初始化");
        }

        try {
            Handler mainHandler = new Handler(Looper.getMainLooper());
            mainHandler.post(() -> {
                if (baseUrl != null && !baseUrl.isEmpty()) {
                    testWebView.loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null);
                } else {
                    testWebView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
                }
            });
            return ToolResult.success("HTML 已在测试 WebView 中渲染");
        } catch (Exception e) {
            return ToolResult.error("渲染 HTML 失败: " + e.getMessage());
        }
    }
}
