# CLAUDE.md

本文件为 Claude Code (claude.ai/code) 提供在此代码仓库中工作的指导。

## 构建命令

```bash
./gradlew assembleDebug      # Debug 构建
./gradlew assembleRelease    # Release 构建
./gradlew clean              # 清理构建产物
```

要求：Java 17+、Android SDK 36（compile/target）、min SDK 28。

## 架构概览

**ApkClaw** 是一款 AI 驱动的 Android 自动化应用。LLM Agent 通过自然语言控制 Android 设备。用户通过消息渠道（钉钉、飞书、QQ、Discord、Telegram）发送指令，AI 自动执行设备操作。

### 核心数据流

```
消息渠道 → ChannelManager → TaskOrchestrator → DefaultAgentService（Agent 循环）
                                                                    │
                                              ┌─────────────────────┤
                                              │                     │
                                        LLM 调用              ToolRegistry
                                        (LangChain4j)              │
                                              │                     │
                                    ┌─────────▼─────────┐  ClawAccessibilityService
                                    │  工具执行结果      │           │
                                    └───────────────────┘           ▼
                                                                  设备
```

### Agent 循环 (`DefaultAgentService`)

核心是 **Observe → Think → Act** 循环：
1. 构建系统提示词，注入设备上下文（品牌、型号、分辨率、已注册工具）
2. 通过 LangChain4j 携带工具定义调用 LLM
3. 从 LLM 响应中提取工具调用，通过 `ToolRegistry` → `ClawAccessibilityService` 执行
4. 将工具结果反馈给 LLM，循环直到 `finish` 或达到最大迭代次数（默认 40）

**DefaultAgentService 中的关键机制：**
- **死循环检测**：维护最近 4 轮的 `(screenHash, toolCall)` 指纹滑动窗口——若全部相同则注入系统消息，强制 Agent 换一种方式
- **Token 优化**：历史 `get_screen_info` 结果替换为占位符，只保留最新一条
- **上下文压缩**：保护区外（最近 3 轮之外）的工具结果压缩为单行摘要
- **LLM 重试**：最多 3 次，指数退避（1s → 2s → 4s）；401/403 不重试
- **系统弹窗检测**：`getRootInActiveWindow()` 返回 null 时（受保护的系统弹窗），截图并通知用户，终止任务

### 工具系统

所有工具继承 `BaseTool`，按设备类型（`TV` 或 `MOBILE`）在 `ToolRegistry` 中注册。

通用工具：`get_screen_info`、`find_node_info`、`take_screenshot`、`input_text`、`open_app`、`get_installed_apps`、`press_back`、`press_home`、`open_recent_apps`、`expand_notifications`、`lock_screen`、`wait`、`repeat_actions`、`send_file`、`finish`

手机专用工具：`tap`、`long_press`、`swipe`、`click_by_text`、`click_by_id`、`search_app_in_store`

TV 专用工具位于 `tool/impl/tv/`。

### LLM 集成

`LlmClientFactory` 创建可插拔的后端：
- `OpenAiLlmClient` → `OpenAiChatModel` / `OpenAiStreamingChatModel`
- `AnthropicLlmClient` → `AnthropicChatModel` / `AnthropicStreamingChatModel`

`LangChain4jToolBridge` 将 `BaseTool` 转换为 LangChain4j `ToolSpecification`（参数类型映射为 JSON Schema）。

HTTP 层使用自定义 `OkHttpClientBuilderAdapter`（基于 OkHttp），而非 JDK HttpClient，以保证 Android 兼容性。

### 消息渠道系统

`ChannelHandler` 接口由 DingTalk、Feishu、QQ、Discord、Telegram、WeChat 分别实现。`ChannelManager` 负责消息路由和生命周期管理。

### 无障碍服务

`ClawAccessibilityService.java`（Java）是设备交互层：
- 手势：`dispatchGesture()` 执行点击、滑动、长按
- 节点遍历：`getRootInActiveWindow()` 获取 UI 层级树
- 全局操作：`performGlobalAction()`（返回、主页、最近任务）
- 截图：`takeScreenshot()`（Android 11+）
- 按键注入：用于 TV 遥控器

**已知限制**：受保护的系统窗口（如权限弹窗）会同时阻塞节点树访问和手势注入。Agent 会检测到这种情况，截图并通知用户手动处理。

### 局域网配置服务器

基于 NanoHTTPD 的 HTTP 服务器，运行在 9527 端口：
- `/` — 配置网页
- `/api/channels` — 渠道凭证（GET/POST）
- `/api/llm` — LLM 配置（GET/POST）
- `/debug.html` — 工具执行控制台（仅 debug 构建）

## 关键源文件

| 文件 | 用途 |
|------|------|
| `agent/DefaultAgentService.kt` | Agent 循环、重试、死循环检测、上下文压缩 |
| `agent/AgentConfig.kt` | Agent 配置，包含系统提示词 |
| `tool/ToolRegistry.kt` | 工具注册与执行 |
| `service/ClawAccessibilityService.java` | 设备交互（手势、节点遍历、截图） |
| `channel/ChannelManager.kt` | 统一消息渠道管理 |
| `agent/langchain/LangChain4jToolBridge.java` | 工具 → LangChain4j tool spec 转换 |
| `server/ConfigServer.kt` | 局域网 HTTP 配置服务器 |
| `utils/KVUtils.kt` | MMKV 存储封装 |

## 项目结构

```
app/src/main/java/com/apk/claw/android/
├── agent/           # Agent 循环、LLM 客户端、LangChain4j 桥接
├── channel/         # 消息渠道处理器（dingtalk/、feishu/、qqbot/、discord/、telegram/、wechat/）
├── service/         # AccessibilityService、ForegroundService
├── tool/            # BaseTool 抽象、ToolRegistry、工具实现（impl/common/、impl/mobile/、impl/tv/）
├── ui/              # Activity（splash、home、guide、settings、web）
├── floating/        # FloatingCircleManager
├── server/          # ConfigServer（NanoHTTPD）
├── base/            # BaseActivity、BaseApp
├── utils/           # KVUtils、XLog
└── widget/          # 自定义 UI 组件
```

## 依赖

- **AI/Agent**：LangChain4j 1.12.2
- **LLM**：langchain4j-open-ai、langchain4j-anthropic 1.12.2
- **网络**：OkHttp 4.12.0、Retrofit 2.11.0、NanoHTTPD 2.3.1
- **存储**：MMKV 2.3.0
- **渠道**：DingTalk Stream 1.3.12、Feishu OAPI SDK 2.5.3
- **UI**：Material 1.10.0、EasyFloat 2.0.4、Glide 5.0.5

## 重要注意事项

- `ClawAccessibilityService` 是 Java 文件——如需转换为 Kotlin，必须先检查所有 `filterTouchesWhenObscured` 和 `dispatchGesture` 的用法
- 应用名 "CoPaw" 硬编码在 `DefaultAgentService.kt` 第 132 行——如需改名请同步修改
- Agent 循环使用 `FILE_LOGGING_ENABLED` / `FILE_LOGGING_CACHE_DIR` 静态标志调试 HTTP 请求/响应——调试 LLM 调用时可开启
- `AgentConfig.systemPrompt` 用户可编辑，运行时与设备上下文拼接——修改此处会影响所有 Agent 行为
