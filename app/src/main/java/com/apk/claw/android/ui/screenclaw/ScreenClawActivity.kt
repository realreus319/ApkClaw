package com.apk.claw.android.ui.screenclaw

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.apk.claw.android.ui.guide.GuideActivity
import com.apk.claw.android.ui.screenclaw.navigation.ScreenClawNavHost
import com.apk.claw.android.ui.screenclaw.theme.ScreenClawTheme
import com.apk.claw.android.utils.KVUtils

/**
 * ScreenClaw 主界面 Activity。
 * 纯 Compose 实现，承载 NavHost（home/settings 路由）。
 */
class ScreenClawActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 首次启动 → 显示引导页
        if (!KVUtils.isGuideShown()) {
            startActivity(Intent(this, GuideActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()

        setContent {
            ScreenClawTheme {
                ScreenClawNavHost()
            }
        }
    }

    override fun onDestroy() {
        WebViewHolder.clear()
        super.onDestroy()
    }
}
