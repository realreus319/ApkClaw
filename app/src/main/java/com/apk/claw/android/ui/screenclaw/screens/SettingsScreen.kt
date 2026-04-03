package com.apk.claw.android.ui.screenclaw.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apk.claw.android.R
import com.apk.claw.android.ui.settings.ChannelConfigActivity
import com.apk.claw.android.ui.screenclaw.ScreenClawViewModel
import com.apk.claw.android.ui.screenclaw.theme.ScreenClawTheme
import com.apk.claw.android.utils.KVUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: ScreenClawViewModel = viewModel(),
) {
    ScreenClawTheme {
        val context = LocalContext.current
        val scrollState = rememberScrollState()
        var showWeChatUnbindDialog by remember { mutableStateOf(false) }

        // LLM 配置状态
        var apiKey by remember { mutableStateOf(KVUtils.getLlmApiKey()) }
        var baseUrl by remember { mutableStateOf(KVUtils.getLlmBaseUrl()) }
        var modelName by remember { mutableStateOf(KVUtils.getLlmModelName()) }
        var provider by remember { mutableStateOf(KVUtils.getLlmProvider()) }
        var streaming by remember { mutableStateOf(KVUtils.getLlmStreaming()) }

        // 渠道配置 Activity Result Launcher
        val channelConfigLauncher = rememberLauncherForActivityResult(
            contract = ChannelConfigActivity.ChannelConfigContract(),
        ) {
            // 渠道绑定状态由 KVUtils 实时读取，无需额外刷新
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("设置") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                            )
                        }
                    },
                )
            },
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(16.dp),
            ) {
                // ── LLM 配置 ──────────────────────────────────
                SectionTitle("LLM 配置")

                TipText(
                    text = context.getString(R.string.llm_config_tip),
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text(context.getString(R.string.llm_config_api_key)) },
                    placeholder = { Text(context.getString(R.string.llm_config_api_key_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text(context.getString(R.string.llm_config_base_url)) },
                    placeholder = { Text(context.getString(R.string.llm_config_base_url_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text(context.getString(R.string.llm_config_model_name)) },
                    placeholder = { Text(context.getString(R.string.llm_config_model_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Provider 选择
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProviderChip(
                        label = "OpenAI",
                        selected = provider == "OPENAI",
                        onClick = { provider = "OPENAI" },
                        modifier = Modifier.weight(1f),
                    )
                    ProviderChip(
                        label = "Anthropic",
                        selected = provider == "ANTHROPIC",
                        onClick = { provider = "ANTHROPIC" },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (apiKey.isBlank()) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.llm_config_api_key_required),
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@Button
                        }
                        KVUtils.setLlmApiKey(apiKey.trim())
                        KVUtils.setLlmBaseUrl(baseUrl.trim())
                        KVUtils.setLlmModelName(modelName.trim())
                        KVUtils.setLlmProvider(provider)
                        KVUtils.setLlmStreaming(streaming)
                        Toast.makeText(
                            context,
                            context.getString(R.string.llm_config_saved),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("保存 LLM 配置")
                }

                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                // ── 消息渠道配置 ─────────────────────────────
                SectionTitle("消息渠道")
                TipText(text = "点击编辑按钮配置各消息渠道，配置后 Agent 即可通过该渠道接收指令。")

                Column {
                    ChannelConfigItem(
                        name = "微信",
                        isBound = viewModel.isWeChatBound(),
                        onClick = {
                            if (viewModel.isWeChatBound()) {
                                showWeChatUnbindDialog = true
                            } else {
                                viewModel.startWeChatLogin(context)
                            }
                        },
                    )
                    ChannelConfigItem(
                        name = "钉钉",
                        isBound = KVUtils.getString("DEFAULT_DINGTALK_APP_KEY", "").isNotEmpty(),
                        onClick = {
                            channelConfigLauncher.launch(ChannelConfigActivity.ChannelType.DINGTALK)
                        },
                    )
                    ChannelConfigItem(
                        name = "飞书",
                        isBound = KVUtils.getString("DEFAULT_FEISHU_APP_ID", "").isNotEmpty(),
                        onClick = {
                            channelConfigLauncher.launch(ChannelConfigActivity.ChannelType.FEISHU)
                        },
                    )
                    ChannelConfigItem(
                        name = "QQ",
                        isBound = KVUtils.getString("DEFAULT_QQ_APP_ID", "").isNotEmpty(),
                        onClick = {
                            channelConfigLauncher.launch(ChannelConfigActivity.ChannelType.QQ)
                        },
                    )
                    ChannelConfigItem(
                        name = "Discord",
                        isBound = KVUtils.getString("DEFAULT_DISCORD_BOT_TOKEN", "").isNotEmpty(),
                        onClick = {
                            channelConfigLauncher.launch(ChannelConfigActivity.ChannelType.DISCORD)
                        },
                    )
                    ChannelConfigItem(
                        name = "Telegram",
                        isBound = KVUtils.getString("DEFAULT_TELEGRAM_BOT_TOKEN", "").isNotEmpty(),
                        onClick = {
                            channelConfigLauncher.launch(ChannelConfigActivity.ChannelType.TELEGRAM)
                        },
                    )
                }

                // 微信解除绑定确认对话框
                if (showWeChatUnbindDialog) {
                    AlertDialog(
                        onDismissRequest = { showWeChatUnbindDialog = false },
                        title = { Text("解除微信绑定") },
                        text = { Text("确定要解除微信绑定吗？解除后 Agent 将无法通过微信接收指令。") },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    viewModel.unbindWeChat()
                                    showWeChatUnbindDialog = false
                                },
                            ) {
                                Text("解除绑定", color = MaterialTheme.colorScheme.error)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showWeChatUnbindDialog = false }) {
                                Text("取消")
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun TipText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@Composable
private fun ChannelConfigItem(
    name: String,
    isBound: Boolean,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = if (isBound) "已绑定" else "未配置",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isBound) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isBound) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "已绑定",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "编辑",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProviderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}
