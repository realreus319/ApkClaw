package com.apk.claw.android.tool.impl.screenclaw;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.WebView;

import com.apk.claw.android.tool.BaseTool;
import com.apk.claw.android.tool.ToolParameter;
import com.apk.claw.android.tool.ToolResult;
import com.apk.claw.android.ui.screenclaw.WebViewHolder;

import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

public class WebviewScreenshotTool extends BaseTool {

    @Override
    public String getName() {
        return "webview_screenshot";
    }

    @Override
    public String getDisplayName() {
        return "WebView 截图";
    }

    @Override
    public String getDescriptionEN() {
        return "Take a screenshot of the test WebView and return it as a base64-encoded PNG image. " +
               "Use after render_html to capture the rendered HTML result.";
    }

    @Override
    public String getDescriptionCN() {
        return "对测试 WebView 进行截图，返回 base64 编码的 PNG 图片。在 render_html 后使用以捕获渲染结果。";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return Collections.emptyList();
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        WebView testWebView = WebViewHolder.INSTANCE.getTestWebView();
        if (testWebView == null) {
            return ToolResult.error("测试 WebView 未初始化");
        }

        AtomicReference<ToolResult> resultRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        // WebView 绘图必须在主线程
        Handler mainHandler = new Handler(Looper.getMainLooper());
        mainHandler.post(() -> {
            try {
                Bitmap bitmap = captureWebView(testWebView);
                if (bitmap == null) {
                    resultRef.set(ToolResult.error("截图失败：WebView 内容为空"));
                } else {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    bitmap.compress(Bitmap.CompressFormat.PNG, 90, baos);
                    byte[] pngBytes = baos.toByteArray();
                    String base64 = Base64.encodeToString(pngBytes, Base64.NO_WRAP);
                    bitmap.recycle();
                    resultRef.set(ToolResult.success("data:image/png;base64," + base64));
                }
            } catch (Exception e) {
                resultRef.set(ToolResult.error("截图失败: " + e.getMessage()));
            } finally {
                latch.countDown();
            }
        });

        try {
            // 最多等待 5 秒
            if (!latch.await(5, TimeUnit.SECONDS)) {
                return ToolResult.error("截图超时");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ToolResult.error("截图被中断");
        }

        ToolResult r = resultRef.get();
        return r != null ? r : ToolResult.error("截图未知错误");
    }

    private Bitmap captureWebView(WebView webView) {
        if (webView.getContentHeight() <= 0) {
            return null;
        }

        float scale = webView.getScale();
        int width = webView.getWidth();
        int height = (int) (webView.getContentHeight() * scale);

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas captureCanvas = new Canvas(bitmap);
        captureCanvas.scale(1f, 1f);
        webView.draw(captureCanvas);
        return bitmap;
    }

    // Android 6.0+ 简化截图方式（使用 drawingCache）
    private Bitmap captureWebViewSimple(WebView webView) {
        try {
            webView.setDrawingCacheEnabled(true);
            webView.buildDrawingCache(true);
            Bitmap bitmap = Bitmap.createBitmap(webView.getDrawingCache());
            webView.setDrawingCacheEnabled(false);
            return bitmap;
        } catch (OutOfMemoryError e) {
            return null;
        }
    }
}
