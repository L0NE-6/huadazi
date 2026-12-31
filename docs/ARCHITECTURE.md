# EchoReply 架构说明

本文描述 EchoReply 1.5.0（UI v3「MD3 + 液态玻璃」重设计）的模块划分、数据流、配置传输、模型客户端、本地存储与 Xposed 接入方式，并给出扩展新宿主的步骤。行为层面的规范以 [`SPEC.md`](../SPEC.md) 为准。

---

## 1. 总览

EchoReply 是一个多模块 Gradle 工程（AGP 9.5.3 / Kotlin 2.3.21 / JDK 17 目标字节码）：

- **纯逻辑模块**（`core:config`、`core:prompt`、`core:llm`、`core:engine`）为 Kotlin/JVM 库，不依赖 Android，可在 JVM 上直接跑单元测试；
- **Android 库模块**（`core:data`、`hook:api`、`hook:common`、`hook:wechat`、`hook:hosts`、`hook:extras`、`stubs:xposed`）承载 Android 相关接口与实现；
- **`hook:common`** 是通用视图型宿主适配框架（`HostSpec` 配置驱动，M9 新增 `HistorySync` 聊天记录同步），**`hook:wechat`** 是微信薄适配器（M8 新增 `WeChatStorageHook` 做路线 B 结构化消息读取，M9 新增 `WeChatMomentsHook` 朋友圈真实 hook），**`hook:hosts`** 承载其余 8 个聊天宿主适配器（QQ / 企业微信 / 陌陌 / 抖音 / 抖音极速版 / Soul / 小红书 / 探探），**`hook:extras`**（M8 / M9）承载其他 App 扩展（`ExtraHook` 接口 + `ExtraHooks.forPackage` / `ExtraHooks.all`：M8 5 个扩展 + M9 `BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook`）；
- **`app`** 是唯一的 Android Application，包含 Compose UI、配置仓库、ContentProvider 与 Xposed 入口；M7 新增 `CloudSync`（云备份 / 恢复）、`EchoLog.upload`（日志上传）与 `AssistAccessibilityService`（M7 为无障碍事件记录骨架，M9 升级为远程协助命令执行端）；M8 新增 `CallGuardReceiver`（电话处理：来电通知 / 自动接听 / 自动挂断）、`VersionManager`（微信 4 个豌豆荚历史版本页链接）与 `QuizBank` + `assets/quiz_bank.json`（本地答题库）；M9 新增 `ScreenShareService`（屏幕共享前台服务）与 `VersionManager.install`（微信版本一键安装）；1.4.0 将 App 的 Compose UI 重设计为「纸墨 / EchoPaper」v2；1.5.0 升级为「MD3 + 液态玻璃」v3（`EchoTheme.kt` 改用 MD3 动态取色 + `EchoType` 字体令牌，新增 `ui/glass/Backdrop.kt`（`EchoBackdrop`）与 `ui/glass/Glass.kt`（`GlassParams` / `GlassDefaults` / `GlassSurface`）及 `assets/shaders/liquid_glass.agsl`，`EchoComponents.kt` 改用 M3 语义色 + 玻璃卡，`MainActivity` 改为浮动玻璃导航 `EchoDock`，`PlaygroundScreen` / `ModelScreen` / `SettingsScreen` 换皮）；
- **`core:engine`** 的 `ReplyEngine` 是 App「试一句」与宿主适配器共用的回复生成入口（配置 + 消息 → 候选回复）；M6 新增的 `VisionService` / `AsrService` 同样位于 `core:engine`，分别封装视觉识别与语音转写；M7 新增 `QuizMatcher`（答题匹配引擎，normalize + 打分），M8 起 `QuizBank` 用其匹配本地题库；
- Xposed API 通过 `stubs:xposed` 以 `compileOnly` 方式参与编译，运行期由 LSPosed 提供真实实现；
- 仓库根目录的 **`relay/`** 是可选的 Node 自建转发示例（零依赖、OpenAI 兼容、支持流式 / 鉴权 / 每日限额），由用户自行部署，**不属于 Android 构建**，也不是官方服务；M7 增加 `PUT /backup/{id}`、`GET /backup/{id}` 与 `POST /log`；M9 增加 `PUT` / `GET /assist/frame`、`POST` / `GET /assist/cmd?since=`、`PUT` / `GET /history/{id}`；
- 仓库根目录的 **`magisk/`** 是 M7 提供的三个 Magisk 模块（`echoreply_keepalive` / `echoreply_hide` / `echoreply_tablet`），由 `scripts/make_magisk_modules.py` 打包到 `dist/echoreply_*.zip`，不属于 Android 构建。

设计约束：

1. **clean-room**：包名、类名、协议字段、提示词、文案全部为项目自有；仓库内不得出现任何第三方指纹（由 `scripts/provenance_check.py` 校验）。
2. **本地优先**：没有后端服务；配置与数据全部落本机。
3. **接口隔离**：宿主差异被 `HostAdapter` 隔离，模型协议差异被 `LlmClient` 隔离，新增宿主/协议不修改核心逻辑。

---

## 2. 模块图

```mermaid
flowchart TD
    app["app<br/>Android Application · Compose UI<br/>EchoEntry / EchoConfigProvider / EchoRepo<br/>EchoLog（含 upload）· CloudSync · UpdateChecker<br/>AssistAccessibilityService（M7 骨架 → M9 远程协助命令执行）<br/>CallGuardReceiver · VersionManager（M8 版本页 + M9 一键安装）· QuizBank（M8）<br/>ScreenShareService（M9 屏幕共享前台服务）<br/>UI v3（1.5.0）：EchoTheme · EchoBackdrop · GlassSurface · EchoComponents · 浮动玻璃 dock"]
    config["core:config<br/>Kotlin/JVM<br/>EchoConfig · ConfigKeys · ConfigCodec"]
    prompt["core:prompt<br/>Kotlin/JVM<br/>PromptBuilder · ResponseParser · StylePresets"]
    llm["core:llm<br/>Kotlin/JVM<br/>LlmClient · OpenAiCompatClient · AnthropicClient · GeminiClient<br/>VisionClient · AsrClient（M6）"]
    engine["core:engine<br/>Kotlin/JVM<br/>ReplyEngine · VisionService · AsrService（M6）· QuizMatcher（M7）"]
    data["core:data<br/>Android Library<br/>EchoStore · EchoModels"]
    hookapi["hook:api<br/>Android Library<br/>HostAdapter · ChatMessage · ChatContext · ConfigReader"]
    hookcommon["hook:common<br/>Android Library<br/>通用视图型宿主适配框架<br/>HostSpec（M7 增 supportsAutoGreet）· ChatText（M8 增 Row.voicePath）· ChatPageState · ChatPageHooks（M8 增 showBar）· ChatViewFinder（含 lastImageBase64；M8 增 structuredProvider / structuredVoicePath / lastVoicePath）· ChatOverlay（M8 增 onRegenerate / showBar）· ChatReplyController（M8 增语音 ASR / regenerate）· ChatAutoReplyWatcher · AutoReplyGate · RecallDiff · ViewHostAdapter<br/>M7：SentTracker · MomentsTools · RecallNoticeHook<br/>M9：HistorySync（聊天记录同步，maybeUpload）"]
    hookwx["hook:wechat<br/>Android Library<br/>微信薄适配器（M5）<br/>WeChatTargets（WeChatSpec）· WeChatAdapter<br/>M8：WeChatStorageHook（路线 B 结构化消息读取）<br/>M9：WeChatMomentsHook（朋友圈真实 hook）"]
    hookhosts["hook:hosts<br/>Android Library<br/>8 个聊天宿主适配器（M5 / M7）<br/>QQAdapter · WeWorkAdapter · MomoAdapter · DouyinAdapter · DouyinLiteAdapter（M7）· SoulAdapter · XhsAdapter · TantanAdapter"]
    hookextras["hook:extras<br/>Android Library（M8 / M9）<br/>ExtraHook · ExtraHooks.forPackage / ExtraHooks.all<br/>M8 5 个扩展：七猫 · 番茄 · 番茄畅听 · 盐言故事 · 多邻国<br/>M9：BydQuizExtraHook · HongguoTaskExtraHook · TomatoTaskExtraHook（金币任务）"]
    stubs["stubs:xposed<br/>Android Library（compileOnly）<br/>de.robv.android.xposed.* 占位"]
    lsposed["LSPosed 框架<br/>（运行期提供真实 Xposed API）"]
    relay["relay/<br/>可选自建转发（Node，零依赖）<br/>/v1/chat/completions · M7：/backup/{id} · /log<br/>M9：/assist/frame · /assist/cmd?since= · /history/{id}"]
    magisk["magisk/ + scripts/make_magisk_modules.py<br/>M7：echoreply_keepalive · echoreply_hide · echoreply_tablet<br/>→ dist/echoreply_*.zip"]

    app --> config
    app --> prompt
    app --> llm
    app --> engine
    app --> data
    app --> hookapi
    app --> hookcommon
    app --> hookwx
    app --> hookhosts
    app --> hookextras
    app -. compileOnly .-> stubs
    llm --> config
    engine --> config
    engine --> prompt
    engine --> llm
    hookcommon --> hookapi
    hookcommon --> engine
    hookcommon --> data
    hookcommon -. compileOnly .-> stubs
    hookwx --> hookapi
    hookwx --> hookcommon
    hookwx --> engine
    hookwx --> data
    hookwx -. compileOnly .-> stubs
    hookhosts --> hookapi
    hookhosts --> hookcommon
    hookhosts -. compileOnly .-> stubs
    hookextras --> hookapi
    hookextras -. compileOnly .-> stubs
    stubs -. "仅编译期占位，不打入 APK" .-> lsposed
```

### 2.1 模块职责与依赖

| 模块 | 类型 / 插件 | 包名 | 直接依赖 | 职责 |
| --- | --- | --- | --- | --- |
| `:app` | `com.android.application` + Compose + Serialization | `dev.echoreply.app` | `core:config`、`core:prompt`、`core:llm`、`core:engine`、`core:data`、`hook:api`、`hook:common`、`hook:wechat`、`hook:hosts`、`hook:extras`；`compileOnly(stubs:xposed)` | 应用入口、Compose UI v3「MD3 + 液态玻璃」（4 tab 浮动玻璃导航：总览 / 试答 / 模型 / 设置；`EchoTheme.kt` MD3 动态取色 + `EchoType`；`ui/glass/Backdrop.kt`（`EchoBackdrop`）与 `ui/glass/Glass.kt`（`GlassParams` / `GlassDefaults` / `GlassSurface`）+ `assets/shaders/liquid_glass.agsl`；`EchoComponents.kt` 9 个组件；`HomeScreen.kt` 总览页；`PlaygroundScreen` / `ModelScreen` / `SettingsScreen` 换皮；模型页含视觉 / 语音配置段，设置页含「数据与工具」「自动互动」「朋友圈工具」「平台版本」「日志上传」「云备份」「电话处理」「微信版本」「答题库」「远程协助」「聊天记录同步地址」）、配置仓库（含导出 / 导入与 `CONFIG_CHANGED` 广播）、`EchoLog`（含 `upload`）、`CloudSync`、`UpdateChecker`、`AssistAccessibilityService`（M7 事件记录骨架 → M9 轮询 `/assist/cmd` 执行 `back` / `home` / `tap` / `text`）、`ScreenShareService`（M9 屏幕共享前台服务）、`CallGuardReceiver`（M8 电话处理）、`VersionManager`（M8 微信版本页 + M9 `install` 一键安装）、`QuizBank` + `assets/quiz_bank.json`（M8 本地答题库）、ContentProvider、Xposed 入口（9 个聊天宿主分发 + 扩展 App 优先分发） |
| `:core:config` | `org.jetbrains.kotlin.jvm` + Serialization | `dev.echoreply.core.config` | `kotlinx-serialization-json` | 配置 schema（`EchoConfig` 及子结构）、全局常量（`ConfigKeys`）、JSON 编解码（`ConfigCodec`） |
| `:core:prompt` | `org.jetbrains.kotlin.jvm` + Serialization | `dev.echoreply.core.prompt` | `kotlinx-serialization-json` | 策略与语气预设、`ReplyInput`、提示词组装、模型输出解析 |
| `:core:llm` | `org.jetbrains.kotlin.jvm` + Serialization | `dev.echoreply.core.llm` | `core:config`、OkHttp 4.12.0、`kotlinx-serialization-json`、`kotlinx-coroutines-core` | 模型协议客户端（OpenAI 兼容 / Anthropic / Gemini）、预设列表、客户端工厂；M6 新增 `VisionClient` / `VisionClientFactory`（三种视觉协议，按 endpoint 自动识别）与 `AsrClient` / `AsrClientFactory`（OpenAI 兼容 multipart `/audio/transcriptions`） |
| `:core:engine` | `org.jetbrains.kotlin.jvm` + Serialization | `dev.echoreply.core.engine` | `core:config`、`core:prompt`、`core:llm`、`kotlinx-coroutines-core` | `ReplyEngine`：配置 + 消息 → 候选回复（App「试一句」与宿主适配器共用）；M6 新增 `VisionService.describe(config, imageBase64, mime, prompt)` 与 `AsrService.transcribe(config, audio, filename, mime)`；M7 新增 `QuizMatcher`（normalize + 匹配打分）；含 `ReplyEngineTest`、`MultimodalTest`、`QuizMatcherTest` |
| `:core:data` | `com.android.library` + Serialization | `dev.echoreply.core.data` | `kotlinx-serialization-json` | 记忆、表达样本、撤回留档、回复历史的数据模型与 JSON 文件存储；M6 新增 `addUsage()` / `usageToday()`（`usage.json`，保留 30 天） |
| `:hook:api` | `com.android.library` | `dev.echoreply.hook.api` | `core:config` | 宿主适配器接口、消息/会话数据模型、`ConfigReader`（宿主侧配置读取与 20s 内存缓存） |
| `:hook:common` | `com.android.library` | `dev.echoreply.hook.common` | `hook:api`、`core:config`、`core:prompt`、`core:llm`、`core:engine`、`core:data`、`kotlinx-coroutines-core`、`compileOnly(stubs:xposed)` | 通用视图型宿主适配框架：`HostSpec`（M7 增 `supportsAutoGreet`）、`ChatText`（M8 增 `Row.voicePath`）、`ChatPageState`、`ChatPageHooks`（M7 增自动打招呼与 `MomentsTools` 接入；M8 增 `showBar` 细条）、`ChatViewFinder`（M6 增 `lastIncomingRow()` / `lastImageBase64(activity, maxSide = 768)`；M8 增 `structuredProvider` / `structuredVoicePath` / `lastVoicePath`）、`ChatOverlay`（M8 增 `showCard(..., onRegenerate)` / 「换一版」 / `showBar`）、`ChatReplyController`（M6 增图片路径；M7 增 `SentTracker.record` 与群答疑提示；M8 增 `[语音]` → `AsrService.transcribe` 与 `regenerate` 参数）、`ChatAutoReplyWatcher`（M7 增手动打字风格采集与带原内容的撤回 toast；M9 在 `onTick` 末尾调用 `HistorySync.maybeUpload`）、`AutoReplyGate`、`RecallDiff`、抽象基类 `ViewHostAdapter`；M7 新增 `SentTracker`、`MomentsTools`、`RecallNoticeHook`；M9 新增 `HistorySync`（`maybeUpload`：`EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流）；含 `ChatTextTest`、`AutoReplyGateTest`、`RecallDiffTest`、`SentTrackerTest` |
| `:hook:wechat` | `com.android.library` | `dev.echoreply.hook.wechat` | `hook:api`、`hook:common`、`core:config`、`core:prompt`、`core:llm`、`core:engine`、`core:data`、`kotlinx-coroutines-core`、`compileOnly(stubs:xposed)` | 微信薄适配器：`WeChatTargets.kt`（`WeChatSpec`）+ `WeChatAdapter.kt`（`class WeChatAdapter : ViewHostAdapter(WeChatSpec.spec)`，`install` 调用 `WeChatMomentsHook.install`）；M8 新增 `WeChatStorageHook`（路线 B：hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，反射读取 `talker` / `content` / `type` / `isSend` / `imgPath`，记录最近一条对方消息与语音路径）；M9 新增 `WeChatMomentsHook`（朋友圈真实 hook：自动进入 LauncherUI 点「发现」→「朋友圈」、自动刷新 `ImproveSnsTimelineUI.onResume` 滚顶 / 触发刷新、隐藏访客视图 `GONE`、禁止视频自动播放 `OnlineVideoView` / `SnsOnlineVideoActivity`、自动评论点击评论并填入文本）；含 `WeChatTargetsTest` |
| `:hook:hosts` | `com.android.library` | `dev.echoreply.hook.hosts` | `hook:api`、`hook:common`、`compileOnly(stubs:xposed)` | 8 个聊天宿主适配器：`QQAdapter`、`WeWorkAdapter`、`MomoAdapter`（M7 设 `supportsAutoGreet = true`）、`DouyinAdapter`、`DouyinLiteAdapter`（M7，抖音极速版）、`SoulAdapter`、`XhsAdapter`、`TantanAdapter`（各自 `XxxSpec`） |
| `:hook:extras` | `com.android.library` | `dev.echoreply.hook.extras` | `hook:api`、`compileOnly(stubs:xposed)` | 其他 App 扩展：`ExtraHook` 接口 + `ExtraHooks.forPackage` / `ExtraHooks.all`；M8 5 个扩展：七猫 `com.kmxs.reader`（本地会员 / 跳开屏广告）、番茄 `com.dragon.read`（`PrivilegeManager.isVip`）、番茄畅听 `com.xs.fm`、盐言故事 `com.zhihu.vip.android`（允许截图）、多邻国 `com.duolingo`（Max 会员）；M9 新增 `BydQuizExtraHook`（WebView 注入 / 原版机制等价，按原版包名与机制）、`HongguoTaskExtraHook`（`com.phoenix.read`）、`TomatoTaskExtraHook`（`com.dragon.read`），全部最佳努力 + `runCatching` |
| `:stubs:xposed` | `com.android.library` | `dev.echoreply.stubs.xposed`（Java 包 `de.robv.android.xposed`） | — | Xposed API 编译期占位（`IXposedHookLoadPackage`、`XposedBridge`、`XposedHelpers`、`XC_MethodHook`、`XC_LoadPackage`） |

版本目录（`gradle/libs.versions.toml`）：AGP `9.5.3`、Kotlin `2.3.21`、Compose BOM `2026.12.00`、Activity Compose `1.13.1`、Core KTX `1.20.0`、OkHttp `4.12.0`、kotlinx-serialization `1.13.0`、kotlinx-coroutines `1.11.0`。

---

## 3. 数据流

### 3.1 宿主内链路（`hook:common` 通用框架 + 各宿主适配器，已实现）

```mermaid
sequenceDiagram
    autonumber
    participant Host as 宿主 App（9 个聊天宿主之一）
    participant Hooks as ChatPageHooks（hook:common）
    participant Page as ChatPageState（hook:common）
    participant Storage as WeChatStorageHook（hook:wechat，M8 路线 B）
    participant Finder as ChatViewFinder / ChatText
    participant Store as EchoStore（core:data）
    participant Ctrl as ChatReplyController
    participant Engine as ReplyEngine（core:engine）
    participant LLM as LlmClient（core:llm）
    participant Overlay as ChatOverlay（回复卡片 + showBar 细条）

    Host->>Hooks: Activity.onResume / onPause
    Hooks->>Page: 按 HostSpec 识别聊天页 + talker 解析 → 更新聊天页状态
    Page-->>Ctrl: 当前会话（conversationId / isGroup / isOfficial / displayName）
    Storage-->>Finder: 结构化最近一条对方消息 + 语音路径（structuredProvider / structuredVoicePath，M8）
    Ctrl->>Finder: 遍历聊天列表，提取消息行（结构化优先、视图兜底）
    Finder-->>Ctrl: ChatText 噪声过滤 → 最后一条 incoming 文本 + Row.voicePath
    Ctrl->>Ctrl: [语音] 占位符且 asr 已配置 → lastVoicePath → AsrService.transcribe → effectiveIncoming = "对方发来一段语音：<文字>"（M8）
    Ctrl->>Ctrl: 检查 reply.scope（privateChat / groupChat / official）
    Ctrl->>Store: memories(talker) / styleSamples()（regenerate 时 memory 追加「换个说法：别和常见写法重复」，M8）
    Store-->>Ctrl: 记忆文本 + 表达样本文本
    Ctrl->>Engine: generate(config, incoming, scene, memory, styleSamples)
    Engine->>LLM: LlmClientFactory.create(model).chat / chatStream
    LLM-->>Engine: LlmResponse(text, raw)
    Engine-->>Ctrl: ReplyResult(candidates, raw)
    Ctrl->>Store: addReplyRecord(ReplyRecord(talker, incoming, candidates, now))
    Ctrl->>Overlay: 主线程展示顶部细条 showBar（30dp「✦ AI 回复」）+ 悬浮球 + 回复卡片（换一版 / 记入记忆 / 复制 / 填入 / 发送）
    Overlay-->>Host: 用户选择 → fillInput / sendMessage（手动发送成功 → addStyleSample）
    Overlay->>Ctrl: 「换一版」→ requestReply(..., regenerate = true, onRegenerate)（M8）
    Overlay->>Store: 记入记忆 → addMemory(talker, incoming)
```

要点：

- `HostAdapter` 只做宿主相关的事（识别会话、读消息、填输入框、发送、展示卡片）；提示词、模型调用、解析都由 `core:engine` / `core:*` 完成。
- 生效范围检查发生在生成之前：不在范围内不调用模型，不产生费用与隐私暴露。
- 配置由 `ConfigReader` 读取（Provider 优先 → 宿主 external files 缓存 → 内存缓存 20 秒）。
- M4 起 `EchoStore`（记忆 / 表达样本 / 撤回留档 / 回复历史）已接入宿主链路：生成前读记忆与表达样本，生成成功写回复历史，手动发送成功写表达样本，卡片「记入记忆」写记忆；自动回复轮询与防撤回留档见 3.2。
- M5 起宿主差异收敛到 `HostSpec`：各宿主适配器只提供一份 `XxxSpec` 并继承 `ViewHostAdapter`，通用逻辑全部位于 `hook:common`。
- M8 起微信走路线 B：`WeChatStorageHook`（`hook:wechat`）优先提供结构化最近消息与语音路径，`ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath` 结构化优先、视图兜底；`[语音]` 占位符在 `asr` 已配置时经 `AsrService.transcribe` 转写；「换一版」（`regenerate`）与顶部 `showBar` 细条见 3.7。
- 扩展 App（M8）不走聊天链路：`EchoEntry` 先调用 `hook:extras` 的 `ExtraHooks.forPackage(packageName)`，命中即安装对应 `ExtraHook` 并返回；未命中再按 9 个聊天宿主分发。

### 3.2 通用视图型宿主框架（`hook:common`）与各宿主适配器

```mermaid
flowchart TB
    S["HostSpec（每个宿主一份配置）<br/>packageName / displayName / chatActivities / chatActivityContains / chatFragments / talkerKeys / sendLabels / groupSuffix / officialPrefix"] --> H["ChatPageHooks<br/>泛化 Activity.onResume / onPause 识别聊天页 + talker 解析 + scope + 悬浮球 + showBar 细条（M8）+ watcher 启停"]
    H --> P["ChatPageState<br/>聊天页状态：talker / 群聊 / 公众号 / 当前 Activity"]
    P --> W["ChatAutoReplyWatcher<br/>每 2500ms 轮询 onTick"]
    W --> V["ChatViewFinder<br/>EditText / 发送按钮 / 聊天列表遍历、collectRows 消息行提取<br/>M8：structuredProvider / structuredVoicePath / lastVoicePath"]
    WS["WeChatStorageHook（hook:wechat，M8）<br/>结构化最近一条对方消息 + 语音路径"] --> V
    V --> M["ChatText<br/>噪声过滤 + cleanText + pickLastIncoming + Row.voicePath（M8）"]
    M --> W
    W --> RD["RecallDiff（纯 Kotlin）<br/>撤回提示行 + 上一快照对比"]
    RD -->|"撤回文本"| S2["EchoStore（core:data）<br/>memory / style / recall / history"]
    W --> G["AutoReplyGate（纯 Kotlin）<br/>shouldReply / markHandled / markSent / reset<br/>同一条不重复 · 已发文本不触发 · 默认 3000ms 冷却"]
    G --> C["ChatReplyController<br/>后台线程读配置 + EchoStore → 生成 → 主线程弹卡片 / 自动发送<br/>M8：[语音] → AsrService.transcribe · regenerate（换一版）"]
    C -->|"memories(talker) + styleSamples()"| S2
    C --> E["ReplyEngine（core:engine）<br/>配置 + 消息 + 记忆 / 样本 → 候选回复"]
    C -->|"reply.autoSend = true"| SEND["ChatViewFinder.send<br/>首条候选 → onAutoSent → gate.markSent"]
    C -->|"半自动 / 手动"| O["ChatOverlay<br/>悬浮球 + 回复卡片（换一版 / 复制 / 填入 / 发送 / 记入记忆）+ showBar 细条（M8）"]
    O -->|"换一版 → regenerate（M8）"| C
    O -->|"记入记忆 → addMemory"| S2
    O -->|"手动发送成功 → addStyleSample"| S2
    A["ViewHostAdapter（抽象基类，实现 HostAdapter）<br/>chatContext / fillInput / sendMessage / showReplyUi"] --> H
    A --> S
    WX["hook:wechat：WeChatAdapter : ViewHostAdapter(WeChatSpec.spec) + WeChatStorageHook（M8）"] --> A
    HOSTS["hook:hosts：QQAdapter / WeWorkAdapter / MomoAdapter / DouyinAdapter / DouyinLiteAdapter / SoulAdapter / XhsAdapter / TantanAdapter（各自 XxxSpec）"] --> A
    ENTRY["EchoEntry（扩展包优先分发，M8）"] --> EX["hook:extras（M8）：ExtraHook + ExtraHooks.forPackage<br/>七猫 / 番茄 / 番茄畅听 / 盐言故事 / 多邻国"]
    ENTRY --> A
```

| 组件 | 模块 | 职责 |
| --- | --- | --- |
| `HostSpec` | `hook:common` | 宿主描述：`packageName`、`displayName`、`chatActivities`、`chatActivityContains`、`chatFragments`、`talkerKeys`、`sendLabels`、`groupSuffix`、`officialPrefix`；M7 新增 `supportsAutoGreet`（默认 `false`，`MomoSpec` 为 `true`） |
| `ChatText` | `hook:common` | 过滤时间戳 / 系统提示等噪声，`cleanText`，`pickLastIncoming` 取最后一条 incoming 文本（替代原 `MessageExtractor`）；M8 起消息行 `Row` 新增 `voicePath` 字段承载语音文件路径 |
| `ChatPageState` | `hook:common` | 聊天页状态单例：`talker`（会话 id）、`isGroup`、`isOfficial`、`activity`、`active`；由 `ChatPageHooks` 在聊天页 `onResume` / `onPause` 维护 |
| `ChatPageHooks` | `hook:common` | 泛化 `Activity.onResume` / `onPause` 识别聊天页进出，按 `HostSpec` 的 `talkerKeys` 解析 talker；scope 允许且 `reply.autoSend` / `hooks.antiRecall` / `hooks.recallArchive` 任一开启时在 `onResume` 启动 watcher 并管理悬浮球，离开聊天页时在 `onPause` 停止；M7 起在 `spec.supportsAutoGreet && hooks.autoGreet && hooks.greetText` 非空时自动发送打招呼文本（每个 talker 一次），并接入 `MomentsTools`；M8 起聊天页同时显示顶部 `showBar` 细条与悬浮球 |
| `ChatViewFinder` | `hook:common` | 遍历视图树定位 EditText、发送按钮、聊天列表；`collectRows` 提取消息行；`send` 发送文本；M6 新增 `lastIncomingRow()`（定位对方最后一条消息行）与 `lastImageBase64(activity, maxSide = 768)`（从该行 `ImageView` 取 `BitmapDrawable` → 按长边 768 缩放 → JPEG 质量 80 → Base64）；M8 新增 `structuredProvider` / `structuredVoicePath` / `lastVoicePath`（结构化消息优先、视图遍历兜底） |
| `ChatOverlay` | `hook:common` | 悬浮球 + 回复卡片：复制 / 填入 / 发送 / 记入记忆（`showCard(..., onRemember = ...)`，点击后 toast「已记入记忆」）；同一会话只保留一个卡片；M8 新增 `showCard(..., onRegenerate)` 与「换一版」按钮，以及 `showBar` 顶部 30dp 细条（文案「✦ AI 回复」），与悬浮球同时显示、`hideAll` 一起移除 |
| `ChatReplyController` | `hook:common` | 后台线程调用 `ConfigReader` 读配置、用 `EchoStore` 读取 `memories(talker)` / `styleSamples()` → `ReplyEngine.generate` → 写入回复历史 → 主线程弹卡片（`auto = true` 时回主线程 `ChatViewFinder.send` 首条候选并回调 `onAutoSent`）；M6 起遇到 `[图片]` / `[照片]` / `[Image]` 占位符且 `vision` 已配置时，主线程取图 → `VisionService.describe` → `effectiveIncoming = "对方发来一张图片：<描述>"` 并加入 memory，失败静默降级；M7 起发送成功后调用 `SentTracker.record`，群聊且 `hooks.groupQa = true` 时在 memory 追加群答疑提示；M8 起支持 `[语音]` 占位符（`asr` 已配置时主线程取语音文件路径 → 读字节 → `AsrService.transcribe` → `effectiveIncoming = "对方发来一段语音：<文字>"`，失败静默降级）与 `regenerate` 参数（换一版：memory 追加「换个说法：别和常见写法重复」） |
| `ChatAutoReplyWatcher` | `hook:common` | 聊天页 `onResume` 启动、`onPause` 停止（`start` / `stop`，启动时清空 `prevIncoming` 并 `gate.reset()`）；每 2500ms 在主线程轮询 `ChatViewFinder.collectRows` + `ChatText.pickLastIncoming`；`onTick` 先做防撤回留档，再按 `reply.autoSend` + scope + `AutoReplyGate` 触发自动回复；M7 起采集手动打字的 fromMe 文本为风格样本（跳过 `SentTracker` 记录的自动发送文本），撤回留档 toast 带原内容 |
| `SentTracker` | `hook:common` | M7：记录我方发送的文本（`SentTracker.record`），供 `ChatAutoReplyWatcher` 区分自动发送与手动打字，避免把我方自动发送误采为风格样本 |
| `MomentsTools` | `hook:common` | M7：朋友圈工具（视图级）——关键词过滤 / 去广告隐藏 feed 行、监控联系人 toast、`autoRefresh` 滚到顶部；`autoEnter` / `disableVideoAutoplay` / `autoComment` 以注释说明与宿主版本相关、未实现 |
| `RecallNoticeHook` | `hook:common` | M7：hook `TextView.setText`，把「撤回了一条消息」改写为「撤回了一条消息（原内容：…）」，原内容取 10 分钟内最近一条 `RecallRecord` |
| `AutoReplyGate` | `hook:common`（纯 Kotlin） | 自动回复去重：`shouldReply` / `markHandled` / `markSent` / `reset`；同一条不重复、已发文本不触发、默认 3000ms 冷却 |
| `RecallDiff` | `hook:common`（纯 Kotlin） | `recalled(prevIncoming, rows)`：仅当出现含「撤回」的系统提示行且当前 incoming 非空时，返回上一快照里消失的 incoming 文本（按原顺序去重） |
| `ViewHostAdapter` | `hook:common` | `HostAdapter` 抽象基类：`chatContext` / `fillInput` / `sendMessage` / `showReplyUi` 的通用实现，子类提供 `HostSpec` 即可 |
| `WeChatSpec` / `WeChatAdapter` | `hook:wechat` | 微信薄适配器：`WeChatTargets.kt` 定义 `WeChatSpec`（聊天页类名、群聊 / 公众号、发送按钮判定）；`WeChatAdapter : ViewHostAdapter(WeChatSpec.spec)` |
| `WeChatStorageHook` | `hook:wechat`（M8） | 路线 B：hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，反射读取 `talker` / `content` / `type` / `isSend` / `imgPath`，记录最近一条对方消息与语音文件路径，供 `ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath` 使用 |
| `QQAdapter` 等 8 个 | `hook:hosts` | `QQAdapter`、`WeWorkAdapter`、`MomoAdapter`（M7 设 `supportsAutoGreet = true`）、`DouyinAdapter`、`DouyinLiteAdapter`（M7，`com.ss.android.ugc.aweme.lite`）、`SoulAdapter`、`XhsAdapter`、`TantanAdapter`，各自提供 `XxxSpec` 并继承 `ViewHostAdapter` |
| `ExtraHook` / `ExtraHooks` | `hook:extras`（M8） | `ExtraHook` 接口 + `ExtraHooks.forPackage` 按包名分发；5 个扩展：七猫 `com.kmxs.reader`（本地会员 / 跳开屏广告）、番茄 `com.dragon.read`（`PrivilegeManager.isVip`）、番茄畅听 `com.xs.fm`、盐言故事 `com.zhihu.vip.android`（允许截图）、多邻国 `com.duolingo`（Max 会员）；由 `EchoEntry` 优先分发 |

数据流：`ChatPageHooks.onResume` 按 `HostSpec` 识别聊天页并启动 `ChatAutoReplyWatcher`（`onPause` 停止）→ 每 2500ms 在主线程轮询 `ChatViewFinder.collectRows` + `ChatText.pickLastIncoming` → **防撤回留档**（`hooks.antiRecall` 或 `hooks.recallArchive` 开启时，`RecallDiff.recalled(prevIncoming, rows)` 命中则 `EchoStore.addRecall(RecallRecord(talker, "other", text, now))` 并 toast「对方撤回了一条消息（已留档）」（M7 起 toast 带原内容））→ **自动回复**（`reply.autoSend = true`、scope 允许且 `AutoReplyGate.shouldReply(incoming, now)` 通过后 `gate.markHandled(incoming, now)`，再 `ChatReplyController.requestReply(activity, incoming, auto = true, onAutoSent = { gate.markSent(it, now) })`）→ **`ReplyEngine`**（`store.memories(talker).map { it.text }` 与 `store.styleSamples().map { it.text }` 作为 `memory` / `styleSamples` 传入 `generate(...)`，成功后 `store.addReplyRecord(...)`）→ **自动发送 / 卡片**（`auto = true` 时回主线程 `ChatViewFinder.send` 首条候选并回调 `onAutoSent` → `gate.markSent`；否则弹出回复卡片）。M8 起微信消息行可带 `Row.voicePath`，`ChatReplyController` 在 `[语音]` 占位符且 `asr` 已配置时先转写为文字；`ChatOverlay.showCard(..., onRegenerate)` 的「换一版」通过 `regenerate = true` 重新生成（见 3.7）。

个性化数据流（M4）：

- **长期记忆**：回复卡片「记入记忆」→ `store.addMemory(talker, incoming)`；生成时把 `store.memories(talker).map { it.text }` 作为 `memory` 注入提示词。
- **风格学习**：用户通过卡片「发送」或 `ViewHostAdapter.sendMessage` 成功发送后 → `store.addStyleSample(text)`；自动发送不记录样本。
- **回复历史**：每次生成成功 → `store.addReplyRecord(ReplyRecord(talker, incoming, candidates.map { it.text }, now))`。
- **自动回复**：`AutoReplyGate` 拦截重复（同一条不重复、已发文本不触发、默认 3000ms 冷却）；`ChatAutoReplyWatcher.onTick` 在 `onPause` 停止后不再轮询。
- **防撤回留档**：`ChatAutoReplyWatcher.onTick` 维护 `prevIncoming` 快照；`RecallDiff.recalled(prevIncoming, rows)` 只在出现含「撤回」的系统提示行且当前 incoming 非空时返回上一快照中消失的 incoming 文本，命中后写入 `RecallRecord` 并 toast。

宿主接入（M5 / M7 / M8）：9 个聊天宿主全部走同一套视图型链路——微信（`hook:wechat`，M8 起路线 B 结构化优先）+ QQ / 企业微信 / 陌陌 / 抖音 / 抖音极速版（M7）/ Soul / 小红书 / 探探（`hook:hosts`）。5 个扩展 App 走 `hook:extras`（`ExtraHooks.forPackage`），不经过聊天链路。`HostSpec` 中的类名与 talker key 为启发式配置，微信存储类名（`com.tencent.mm.storage.g9` 等）与 talker key 需按真机版本微调。

### 3.3 当前已实现链路（App 内“试一句”）

`app` 中的 `PlaygroundScreen` 调用共享的 `ReplyEngine`（`core:engine`），与宿主链路走同一生成逻辑，不依赖宿主：

```
输入 incoming
  → ReplyEngine.generate(config, incoming, ...)
  → ReplyInput（config.reply 的 persona / style / strategies / candidates）
  → PromptBuilder.build → PromptPair
  → LlmRequest（config.model 的 name / temperature / maxTokens / stream）
  → LlmClientFactory.create(config.model)
  → client.chatStream(req) 或 client.chat(req)
  → ResponseParser.parse(resp.text, strategies, config.reply.candidates)
  → Compose 候选卡片（策略标签 + 文本 + 复制）
```

`ModelScreen` 的“测试连接”使用同一客户端发送一条最小请求（`只回复两个字：可用`，`temperature = 0.0`，`maxTokens = 16`，非流式），用于校验 endpoint / key / model 是否可用。

### 3.4 宿主侧图片识别（M6，`hook:common` → `core:engine` → `core:llm`）

```
ChatReplyController 读取 incoming（视图型链路，图片消息为 [图片] / [照片] / [Image] 占位符）
  → 占位符命中且 cfg.vision.enabled 且配置完整
  → 主线程 ChatViewFinder.lastIncomingRow() → lastImageBase64(activity, maxSide = 768)
      （对方消息行 ImageView 的 BitmapDrawable → 按长边 768 缩放 → JPEG 80 → Base64）
  → VisionService.describe(config, imageBase64, mime, prompt)
  → VisionClientFactory 按 endpoint 自动识别协议：
      OpenAI 兼容 image_url / Anthropic image block / Gemini inline_data
  → effectiveIncoming = "对方发来一张图片：<描述>"，并加入 memory
  → 正常走 ReplyEngine.generate(...)
  → 任一步失败：静默降级为原占位符文本，不弹错、不阻塞
```

- 图片只发送到用户配置的 `vision.endpoint`；未配置或关闭 `vision.enabled` 时不取图、不调用视觉模型。
- 语音消息在宿主侧的 ASR 自 M8 起在微信路线 B 接入（`ChatViewFinder.lastVoicePath` → `AsrService.transcribe`，见 3.7）；其他聊天宿主仍为视图链路，音频只发送到用户配置的 `asr.endpoint`。

### 3.5 App「数据与工具」（M6，`SettingsScreen`）

| 工具 | 实现 | 说明 |
| --- | --- | --- |
| 配置导出 / 导入 | `EchoRepo.exportJson()` / `EchoRepo.importJson()` + 剪贴板 + `AlertDialog` | 导出当前配置 JSON；导入时解析并落盘，非法 JSON 不覆盖当前配置 |
| 今日用量 | `EchoStore.usageToday()`（`usage.json`，保留 30 天） | 展示今日生成次数；`addUsage()` 累加 |
| 日志 | `EchoLog.read()` / `EchoLog.clear()` | 文件 `filesDir/echoreply-log.txt`，超过 200KB 截断后保留 100KB；可复制到剪贴板；M7 增加 `EchoLog.upload()`（见下） |
| 检查更新 | `UpdateChecker`（GitHub Releases API） | 比较版本并提示；不自动下载安装；仓库常量当前为占位 `echoreply/echoreply` |
| 保活与权限 | 系统设置跳转 | 忽略电池优化 / 应用详情 / 通知使用权 / 无障碍设置；M7 另提供 Magisk 保活模块 `magisk/echoreply_keepalive` |
| 支持平台 | 系统设置跳转 | 9 个宿主 → 对应应用详情页（不内置安装包） |
| 自动互动（M7） | `HooksConfig.autoGreet` / `greetText` / `groupQa` | 自动打招呼（需宿主 `supportsAutoGreet`）与群答疑提示开关；默认关闭 |
| 朋友圈工具（M7） | `MomentsConfig` 各字段 | `autoRefresh` / `hideAds` / `hideVisitor` / `autoComment` / `autoEnter` / `disableVideoAutoplay` / 关键词过滤 / 监控联系人；视图级能力由 `MomentsTools` 实现，未实现项在代码注释中说明 |
| 平台版本（M7） | `PackageManager` 查询 | 列出 9 个宿主的安装版本（未安装显示未安装）+「打开应用详情」 |
| 日志上传（M7） | `EchoLog.upload()` | 手动触发，上传到占位常量 `UPLOAD_URL`（未替换前不生效）；不自动上传 |
| 云备份（M7） | `CloudSync.backup()` / `CloudSync.restore()` | 备份服务器地址存 SharedPreferences `backup_url`；`PUT` / `GET <url>/backup/echoreply`；默认未配置，不产生网络请求 |

### 3.6 M7 宿主侧扩展（`hook:common` + `hook:hosts`）

```mermaid
flowchart TB
    HP["ChatPageHooks.onResume<br/>自动打招呼：spec.supportsAutoGreet && hooks.autoGreet && hooks.greetText 非空<br/>每个 talker 一次"] --> SENDG["ChatViewFinder.send(greetText)"]
    HP --> MT["MomentsTools（视图级）<br/>关键词过滤 / 去广告隐藏 feed 行<br/>监控联系人 toast / autoRefresh 滚到顶部"]
    CR["ChatReplyController<br/>发送成功 → SentTracker.record(text)"] --> ST["SentTracker<br/>记录我方发送文本"]
    CR -->|"群聊 && hooks.groupQa"| MEM["memory 追加群答疑提示"]
    W["ChatAutoReplyWatcher.onTick"] -->|"fromMe 手动打字（非 SentTracker 记录）"| SS["EchoStore.addStyleSample"]
    W -->|"撤回留档"| REC["EchoStore.addRecall + toast（带原内容）"]
    RN["RecallNoticeHook<br/>hook TextView.setText"] -->|"10 分钟内最近一条 RecallRecord"| REC
    RN -->|"改写「撤回了一条消息」"| TXT["「撤回了一条消息（原内容：…）」"]
```

| 能力 | 实现 | 说明 |
| --- | --- | --- |
| 自动打招呼 | `ChatPageHooks` + `HostSpec.supportsAutoGreet` + `hooks.autoGreet` / `greetText` | 仅当宿主 `supportsAutoGreet = true`（`MomoSpec`）且 `autoGreet` 开启、`greetText` 非空时发送；每个 talker 只发一次 |
| 群答疑提示 | `ChatReplyController` | 群聊且 `hooks.groupQa = true` 时在 memory 追加群答疑提示后再生成回复 |
| 手动打字风格采集 | `ChatAutoReplyWatcher` + `SentTracker` | 采集手动打字的 fromMe 文本作为风格样本；`SentTracker` 记录的我方自动发送文本会被跳过 |
| 撤回提示改写 | `RecallNoticeHook` | hook `TextView.setText`，把「撤回了一条消息」改写为「撤回了一条消息（原内容：…）」，取 10 分钟内最近一条 `RecallRecord`；留档 toast 同时带原内容 |
| 朋友圈工具 | `MomentsTools`（视图级） | 关键词过滤 / 去广告隐藏 feed 行、监控联系人 toast、`autoRefresh` 滚到顶部；`autoEnter` / `disableVideoAutoplay` / `autoComment` 仅保留配置并在代码注释中说明与宿主版本相关、未实现 |
| 抖音极速版 | `DouyinLiteAdapter`（`hook:hosts`） | 包名 `com.ss.android.ugc.aweme.lite`；`EchoEntry` 分发 9 个宿主，`xposed_scope` 同步加入 |

### 3.7 M8 路线 B、语音 ASR、换一版与细条（`hook:wechat` + `hook:common`）

```mermaid
flowchart TB
    WSH["WeChatStorageHook（hook:wechat）<br/>hook 消息存储类 com.tencent.mm.storage.g9 等<br/>反射读 talker / content / type / isSend / imgPath<br/>记录最近一条对方消息与语音路径"] --> SP["ChatViewFinder.structuredProvider / structuredVoicePath<br/>（结构化优先）"]
    SP --> LV["ChatViewFinder.lastVoicePath<br/>（视图遍历兜底）"]
    LV --> VP["ChatText.Row.voicePath"]
    VP --> CR["ChatReplyController<br/>[语音] 占位符 + asr 已配置"]
    CR -->|"主线程取语音路径 → 读字节"| ASR["AsrService.transcribe（core:engine）"]
    ASR --> EI["effectiveIncoming = 对方发来一段语音：<文字>"]
    EI --> GEN["ReplyEngine.generate → 候选回复"]
    CR -->|"regenerate = true"| MEM["memory 追加：换个说法：别和常见写法重复"]
    MEM --> GEN
    GEN --> CARD["ChatOverlay.showCard(..., onRegenerate)<br/>候选 + 「换一版」按钮"]
    CARD -->|"点击「换一版」"| CR
    HOOKS["ChatPageHooks.onResume"] --> BAR["ChatOverlay.showBar<br/>顶部 30dp 细条「✦ AI 回复」"]
    HOOKS --> BALL["ChatOverlay 悬浮球"]
    BAR --> HIDE["hideAll 一起移除"]
    BALL --> HIDE
```

| 能力 | 实现 | 说明 |
| --- | --- | --- |
| 路线 B 结构化读取 | `WeChatStorageHook` + `ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath` | hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，反射读 `talker` / `content` / `type` / `isSend` / `imgPath`，记录最近一条对方消息与语音路径；结构化优先、视图兜底 |
| 语音消息 ASR | `ChatText.Row.voicePath` + `ChatReplyController` + `AsrService.transcribe` | `[语音]` 占位符且 `asr` 已配置时，主线程取语音文件路径 → 读字节 → `AsrService.transcribe` → `effectiveIncoming = "对方发来一段语音：<文字>"`；失败静默降级 |
| 换一版 | `ChatReplyController.regenerate` + `ChatOverlay.showCard(..., onRegenerate)` | 重新生成一次；memory 追加「换个说法：别和常见写法重复」；卡片新增「换一版」按钮 |
| 顶部细条 | `ChatOverlay.showBar` + `ChatPageHooks` | 顶部 30dp 细条「✦ AI 回复」，与悬浮球同时显示；`hideAll` 一起移除 |

### 3.8 其他 App 扩展（M8 / M9，`hook:extras`）

| 扩展 | 包名 | 能力 |
| --- | --- | --- |
| 七猫 | `com.kmxs.reader` | 本地会员 / 跳开屏广告 |
| 番茄 | `com.dragon.read` | M8 `PrivilegeManager.isVip`；M9 `TomatoTaskExtraHook`（金币任务，最佳努力） |
| 番茄畅听 | `com.xs.fm` | 已接入 `hook:extras`（按宿主版本验证） |
| 盐言故事 | `com.zhihu.vip.android` | 允许截图 |
| 多邻国 | `com.duolingo` | Max 会员 |
| BYD 安全打卡 | 按原版包名 | M9 `BydQuizExtraHook`（WebView 注入 / 原版机制等价，最佳努力） |
| 红果 | `com.phoenix.read` | M9 `HongguoTaskExtraHook`（金币任务，最佳努力） |

- `ExtraHook` 接口 + `ExtraHooks.forPackage(packageName)`；M9 起扩展统一在 `ExtraHooks.all` 注册（含 `BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook`），全部最佳努力 + `runCatching`。
- `EchoEntry` 对扩展包优先分发（命中即安装并返回），未命中再分发 9 个聊天宿主。
- `xposed_scope` 已含 M8 的 5 个扩展包名（共 14 项：9 个聊天宿主 + 5 个扩展 App）；M9 新增扩展按对应宿主包名勾选。
- 金币任务为最佳努力实现，依赖宿主版本类名，宿主改版后可能失效。

### 3.9 微信朋友圈真实 hook（M9，`hook:wechat`）

```mermaid
flowchart TB
    INSTALL["WeChatAdapter.install"] --> WM["WeChatMomentsHook.install（hook:wechat）"]
    WM --> ENTER["自动进入<br/>LauncherUI 点「发现」→「朋友圈」"]
    WM --> REFRESH["自动刷新<br/>hook ImproveSnsTimelineUI.onResume<br/>滚顶 / 触发刷新"]
    WM --> VISITOR["隐藏访客<br/>「谁看过我 / 访客」视图 GONE"]
    WM --> VIDEO["禁止视频自动播放<br/>hook OnlineVideoView / SnsOnlineVideoActivity"]
    WM --> COMMENT["自动评论<br/>命中关键词 / 监控联系人 → 点击评论并填入文本"]
```

| 能力 | 实现 | 说明 |
| --- | --- | --- |
| 自动进入 | `WeChatMomentsHook` | 在 LauncherUI 点击「发现」→「朋友圈」进入朋友圈页 |
| 自动刷新 | `WeChatMomentsHook` | hook `ImproveSnsTimelineUI.onResume`，滚到顶部并触发刷新 |
| 隐藏访客 | `WeChatMomentsHook` | 「谁看过我 / 访客」视图设为 `GONE` |
| 禁止视频自动播放 | `WeChatMomentsHook` | hook `OnlineVideoView` / `SnsOnlineVideoActivity` |
| 自动评论 | `WeChatMomentsHook` | 对命中关键词 / 监控联系人的动态点击评论并填入文本；部分宿主版本可能降级为视图级 |

- M7 的 `MomentsTools`（视图级：关键词过滤 / 去广告 / 监控联系人 toast / `autoRefresh`）仍保留；M9 的真实 hook 由 `WeChatAdapter.install` 调用安装。
- 所有 hook 点的类名 / 方法名需按目标微信版本在真机上验证。

### 3.10 远程协助 / 屏幕共享（M9，`app` + `relay`）

```mermaid
flowchart LR
    UI["SettingsScreen<br/>「远程协助」：assist_url / 开启屏幕共享 / 无障碍设置"] --> SSS["ScreenShareService（app）<br/>MediaProjection + ImageReader<br/>每 1.5s 取帧 → JPEG"]
    SSS -->|"PUT ${assist_url}/assist/frame"| RELAY["relay/（用户自建）<br/>/assist/frame · /assist/cmd?since= · /history/{id}"]
    AAS["AssistAccessibilityService（app）<br/>轮询 /assist/cmd"] -->|"GET /assist/cmd?since="| RELAY
    AAS -->|"back / home / tap / text"| EXEC["performGlobalAction / dispatchGesture / ACTION_SET_TEXT"]
```

| 能力 | 实现 | 说明 |
| --- | --- | --- |
| 屏幕帧上传 | `ScreenShareService`（前台服务） | `MediaProjection` + `ImageReader` 每 1.5s 取帧 → JPEG → `PUT ${assist_url}/assist/frame`；权限 `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` |
| 无障碍命令执行 | `AssistAccessibilityService` | 轮询 `/assist/cmd`，执行 `back` / `home` / `tap` / `text`（`dispatchGesture` / `performGlobalAction` / `ACTION_SET_TEXT`） |
| 设置入口 | `SettingsScreen`「远程协助」 | `assist_url` 输入、开启屏幕共享、无障碍设置 |
| relay 接口 | `relay/` | `PUT` / `GET /assist/frame`、`POST` / `GET /assist/cmd?since=`、`PUT` / `GET /history/{id}` |

- Manifest 新增 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PROJECTION` 与 service 声明。
- 依赖用户自建 relay；仅提供无障碍命令 + 屏幕帧，**无音频**；未配置 `assist_url` 时不产生网络请求。

### 3.11 聊天记录云同步（M9，`hook:common`）

```mermaid
flowchart LR
    W["ChatAutoReplyWatcher.onTick（末尾）"] --> HS["HistorySync.maybeUpload"]
    HS -->|"60 秒节流"| STORE["EchoStore（core:data）<br/>replyHistory / recallRecords 最近 50 条"]
    HS -->|"PUT ${historySyncUrl}/history/{talker}"| RELAY["relay/（用户自建）<br/>PUT/GET /history/{id}"]
```

- `HooksConfig.historySyncUrl` 为空时不触发；60 秒节流；由 `ChatAutoReplyWatcher.onTick` 末尾调用。
- 仅同步本机 `EchoStore` 的回复历史 / 撤回留档最近 50 条，**不含宿主原生聊天数据库**；设置页新增「聊天记录同步地址」输入框。

---

## 4. 配置传输

### 4.1 组件关系

```mermaid
flowchart LR
    UI["Compose UI<br/>ModelScreen / SettingsScreen"] --> Repo["EchoRepo（单例）"]
    Repo --> Flow["StateFlow · EchoConfig"]
    Repo --> Prefs["SharedPreferences<br/>echoreply_prefs / config_json"]
    Repo --> Cache["缓存文件<br/>echoreply-config.json"]
    CP["EchoConfigProvider<br/>authority: dev.echoreply.config"] --> Repo
    Host["宿主进程"] -->|query active| CP
    Host -->|call state| CP
    Host -.->|兜底读取| Cache
    Reader["ConfigReader（hook:api）<br/>20s 内存缓存"] -->|Provider 优先| CP
    Reader -.->|失败回退| Cache
    Repo -.->|广播 CONFIG_CHANGED| Host
```

### 4.2 配置仓库（`EchoRepo`）

- 单例：`EchoRepo.get(context)`，持有 `applicationContext`。
- 持久化：SharedPreferences `echoreply_prefs`，键 `config_json`。
- 内存态：`config: StateFlow<EchoConfig>`，Compose 侧 `collectAsState()` 订阅。
- `update(transform)`：`next = transform(current).copy(updatedAt = now)` → 更新 `StateFlow` → 写 SharedPreferences（`apply()`）→ 写缓存文件 → 发送 `dev.echoreply.action.CONFIG_CHANGED` 广播（不带配置正文）。
- 缓存文件：`getExternalFilesDir(null)`，不可用时退回 `filesDir`；文件名 `echoreply-config.json`，内容与 Provider 返回一致。
- `load()` 始终经 `ConfigCodec.decode`，异常/空白返回默认配置，不抛异常。
- M6：`exportJson()` 返回当前配置 JSON；`importJson()` 解析并落盘（经 `ConfigCodec`，非法 JSON 不覆盖当前配置），供设置页「配置导出 / 导入」使用。
- M7：同一 `echoreply_prefs` 中新增 `backup_url` 键，保存用户在设置页「云备份」填写的备份服务器地址（`CloudSync` 使用）。
- M9：同一 `echoreply_prefs` 新增 `assist_url` 键，保存设置页「远程协助」填写的 relay 地址（`ScreenShareService` 上传屏幕帧使用）；聊天记录同步地址存 `HooksConfig.historySyncUrl`（随配置走 Provider / 缓存文件）。

### 4.3 ContentProvider（`EchoConfigProvider`）

| 入口 | 行为 |
| --- | --- |
| `query(content://dev.echoreply.config/active)` | 返回单行 `MatrixCursor`，列 `config` = 配置 JSON |
| `call("state")` | 返回 `Bundle`：`configured = !model.key.isNullOrBlank()`、`schema = cfg.schema`、`app = "echoreply"` |
| 其他 `call` | 返回 `Bundle`，含 `ok = false` |
| `getType` | `vnd.android.cursor.item/vnd.echoreply.config` |
| `insert` / `update` / `delete` | 无操作（`null` / `0`） |

Manifest 中 `android:exported="true"`；`EchoConfigProvider` 按调用方 UID 的包名校验，只允许本应用与 `ConfigKeys.HOST_PACKAGES` 读取，其他应用得到空结果。

### 4.4 宿主读取顺序（`ConfigReader`，`hook:api`）

宿主侧统一通过 `dev.echoreply.hook.api.ConfigReader.read(context)` 读取配置：

1. `contentResolver.query(content://dev.echoreply.config/active)`（Provider 优先）；
2. 失败/为空 → 读宿主 `getExternalFilesDir(null)/echoreply-config.json` 缓存文件；
3. 仍无 → 使用上次缓存，再退到默认 `EchoConfig()`（未配置 Key，不触发模型调用）。

读取结果在宿主进程内存中缓存 20 秒（`TTL_MS = 20_000`），避免频繁跨进程调用；`invalidate()` 可让下次读取强制刷新。

### 4.5 变更通知

- Action：`dev.echoreply.action.CONFIG_CHANGED`（`ConfigKeys.ACTION_CONFIG_CHANGED`）。
- 约定：配置保存后发送广播；宿主收到后重新 `query(active)`。广播不带配置正文，避免 Key 明文扩散。
- 现状（1.3.0 / M9）：`EchoRepo` 保存配置后已发送该广播；宿主收到广播后应重新 `query(active)` 刷新，未注册广播的宿主在进入会话时读取一次。

### 4.6 云备份与日志上传（M7）

```mermaid
flowchart LR
    UI["SettingsScreen<br/>「云备份」「日志上传」"] --> CS["CloudSync（app）<br/>backup() / restore()"]
    UI --> EL["EchoLog.upload()（app）"]
    Prefs["SharedPreferences<br/>echoreply_prefs / backup_url"] --> CS
    CS -->|"PUT /backup/echoreply"| Relay["relay/（用户自建）<br/>BACKUP_DIR / LOG_DIR"]
    CS -->|"GET /backup/echoreply"| Relay
    EL -->|"POST /log（UPLOAD_URL 占位）"| Relay
```

- **App 侧**：`CloudSync.backup()` / `CloudSync.restore()` 读取 `backup_url`，分别发 `PUT <url>/backup/echoreply` 与 `GET <url>/backup/echoreply`；`EchoLog.upload()` 把本机日志发往占位常量 `UPLOAD_URL`（未替换前不生效）。两者均由用户在设置页主动触发，默认未配置服务器地址。
- **relay 侧**：`PUT /backup/{id}` / `GET /backup/{id}` 读写 `BACKUP_DIR` 下的备份文件，`id` 校验 `[A-Za-z0-9_-]{1,64}`；`POST /log` 追加到 `LOG_DIR` 下的按天文件；`relay/test.mjs` 覆盖。
- **M9 relay 新增**：`PUT` / `GET /assist/frame`（屏幕帧）、`POST` / `GET /assist/cmd?since=`（无障碍命令队列与增量拉取）、`PUT` / `GET /history/{id}`（聊天记录同步），分别服务 3.10 / 3.11 的远程协助与聊天记录同步。
- 云备份只备份 / 恢复配置 JSON，不做聊天记录云同步；项目不运营任何官方云端服务。

---

## 5. 模型客户端

### 5.1 结构

```mermaid
classDiagram
    class LlmClient {
        <<interface>>
        +chat(req: LlmRequest) LlmResponse
        +chatStream(req: LlmRequest, onDelta) LlmResponse
    }
    class OpenAiCompatClient
    class AnthropicClient
    class GeminiClient
    class LlmClientFactory {
        +create(config: ModelConfig) LlmClient
        +create(kind, endpoint, key, http) LlmClient
        +defaultHttp() OkHttpClient
    }
    class ProviderPresets {
        +all: List~ProviderPreset~
        +byId(id) ProviderPreset
    }

    LlmClient <|.. OpenAiCompatClient
    LlmClient <|.. AnthropicClient
    LlmClient <|.. GeminiClient
    LlmClientFactory --> LlmClient
    LlmClientFactory ..> ProviderPresets
```

- `LlmClientFactory.create(model: ModelConfig)` 读取 `kind` / `endpoint` / `key`：
  - `anthropic` → `AnthropicClient(endpoint.ifBlank { ANTHROPIC_ENDPOINT }, key, http)`；
  - `gemini` → `GeminiClient(endpoint.ifBlank { GEMINI_ENDPOINT }, key, http)`；
  - 其余（含 `openai-compatible`）→ `OpenAiCompatClient(endpoint, key, http)`。
- 默认 `OkHttpClient`：连接 15s、读取 90s、写入 30s。
- 统一错误：`LlmException(message, statusCode)`；非 2xx 时 message 含 `HTTP <code>: <响应摘要 ≤300 字>`；空响应抛 `LlmException("空响应: ...")`。
- 网络调用都在 `Dispatchers.IO` 上执行（`withContext(Dispatchers.IO)`）。

### 5.2 三种协议实现要点

| 协议 | 鉴权 | 请求体 | 响应提取 | 流式 |
| --- | --- | --- | --- | --- |
| OpenAI 兼容 | `Authorization: Bearer <key>` | `model`、`temperature`、`max_tokens`、`stream`、`messages[{role, content}]` | `choices[0].message.content` | SSE `data:` 行，`choices[0].delta.content`，`[DONE]` 结束 |
| Anthropic | `x-api-key: <key>` + `anthropic-version: 2023-06-01` | system 消息合并到顶层 `system`；对话 role 仅 `user`/`assistant` | `content[0].text` | SSE `data:` 行，`delta.text` |
| Gemini | URL 追加 `key=<key>`（已有 `key=` 则不追加） | `{model}` 在 URL 中替换；system → `systemInstruction`；`contents[].role` 为 `user`/`model`；`generationConfig.temperature` / `maxOutputTokens` | `candidates[0].content.parts[0].text` | 由一次性 `chat` 模拟，回调一次全文 |

### 5.3 预设

`ProviderPresets.all` 提供 14 个条目（DeepSeek、通义千问、Kimi、OpenAI、Claude、Gemini、智谱 GLM、硅基流动、火山方舟、百度千帆、腾讯混元、MiniMax、OpenRouter、自定义 / 本地代理），全部为公开官方地址或本机地址，不含第三方中转。完整表格见 [`SPEC.md` 第 10.1 节](../SPEC.md#101-预设providerpresets)。

### 5.4 多模态客户端与服务（M6，`core:llm` + `core:engine`）

```mermaid
flowchart LR
    VS["VisionService.describe(config, imageBase64, mime, prompt)"] --> VF["VisionClientFactory"]
    VF --> V1["VisionClient<br/>OpenAI 兼容 image_url"]
    VF --> V2["VisionClient<br/>Anthropic image block"]
    VF --> V3["VisionClient<br/>Gemini inline_data"]
    AS["AsrService.transcribe(config, audio, filename, mime)"] --> AF["AsrClientFactory"]
    AF --> A1["AsrClient<br/>OpenAI 兼容 multipart /audio/transcriptions"]
```

| 组件 | 模块 | 职责 |
| --- | --- | --- |
| `VisionClient` / `VisionClientFactory` | `core:llm` | 三种视觉协议：OpenAI 兼容 `image_url`、Anthropic `image` block、Gemini `inline_data`；按 `vision.endpoint` 自动识别协议 |
| `AsrClient` / `AsrClientFactory` | `core:llm` | OpenAI 兼容 multipart `/audio/transcriptions` |
| `VisionService.describe(config, imageBase64, mime, prompt)` | `core:engine` | 校验 `vision` 已启用且配置完整（未配置报错）→ 选客户端 → 返回图片描述文本 |
| `AsrService.transcribe(config, audio, filename, mime)` | `core:engine` | 校验 `asr` 已启用且配置完整（未配置报错）→ 选客户端 → 返回转写文本 |

- 两者都只把图片 / 音频发往用户自己配置的 `vision.endpoint` / `asr.endpoint`。
- 单测 `MultimodalTest`（`core:engine`）：用 JDK 内置 `HttpServer` mock 上游，覆盖三种视觉协议 + ASR + 未配置报错。

---

## 6. 本地存储

### 6.1 JSON 文件（`core:data` + App 日志）

```mermaid
flowchart LR
    subgraph Private["App 私有目录 filesDir/"]
        subgraph Dir["echoreply/"]
            M["memory.json<br/>MemoryFact · ≤500"]
            S["style.json<br/>StyleSample · ≤300"]
            R["recall.json<br/>RecallRecord · ≤500"]
            H["history.json<br/>ReplyRecord · ≤200"]
            U["usage.json（M6）<br/>每日用量 · 保留 30 天"]
        end
        L["echoreply-log.txt（M6）<br/>EchoLog · >200KB 截断至 100KB"]
    end
    Store["EchoStore"] --> M
    Store --> S
    Store --> R
    Store --> H
    Store --> U
    Log["EchoLog（app）"] --> L
```

- 目录：`context.filesDir/echoreply/`，构造时 `mkdirs()`。
- 序列化：`Json { ignoreUnknownKeys = true; encodeDefaults = true }`。
- 读写均 `@Synchronized`；写入采用 `list.takeLast(上限)` 截断；`runCatching` 包裹，读写异常静默降级为空列表/忽略写入。
- 数据模型：
  - `MemoryFact(contactId, text, updatedAt)`
  - `StyleSample(text, at)`（`text` 写入时截断到 200 字）
  - `RecallRecord(contactId, sender, text, at)`
  - `ReplyRecord(contactId, incoming, candidates: List<String>, at)`
- 每次读取整文件；数据量由上限约束（≤500 条）。
- M4 起宿主进程（`hook:common` 通用链路与各宿主适配器）通过 `EchoStore` 直接读写这些文件：生成前读记忆与表达样本，生成成功写回复历史，手动发送成功写表达样本，防撤回命中写撤回留档，卡片「记入记忆」写记忆。
- M6 起 `EchoStore.addUsage()` / `usageToday()` 维护 `usage.json`（保留 30 天），供设置页「今日用量」展示。
- M6 起 App 侧 `EchoLog` 维护 `filesDir/echoreply-log.txt`（超过 200KB 截断后保留 100KB），`EchoLog.read()` / `EchoLog.clear()` 供设置页查看 / 清空并复制到剪贴板；日志只写本机。

### 6.2 后续：Room

`EchoStore` 的公开方法（`memories` / `addMemory` / `styleSamples` / `addStyleSample` / `recallRecords` / `addRecall` / `replyHistory` / `addReplyRecord`）保持签名不变，内部替换为 Room 的 DAO 即可平滑迁移：

- `MemoryFact`、`StyleSample`、`RecallRecord`、`ReplyRecord` 可直接作为 `@Entity`；
- 迁移时一次性读取上述 JSON 文件写入数据库，再删除旧文件；
- 上限策略改为定期裁剪（保留最新 N 条）。

### 6.3 配置存储

见第 4.2 节：SharedPreferences（`echoreply_prefs` / `config_json`）+ `StateFlow` + 缓存文件。M7 新增 `backup_url` 键（云备份服务器地址）。

### 6.4 云备份与 relay 侧存储（M7）

- **App 侧**：`CloudSync` 备份 / 恢复配置 JSON（`PUT` / `GET <url>/backup/echoreply`），备份服务器地址来自 SharedPreferences `echoreply_prefs` 的 `backup_url`；`EchoLog.upload()` 上传本机日志到占位 `UPLOAD_URL`。二者默认未配置，不产生网络请求。
- **relay 侧**（用户自行部署的 Node 服务）：
  - `BACKUP_DIR`：`PUT /backup/{id}` 写入、`GET /backup/{id}` 读取；`id` 必须匹配 `[A-Za-z0-9_-]{1,64}`，不合法返回 400，不存在返回 404。
  - `LOG_DIR`：`POST /log` 追加到按天文件（`relay-YYYY-MM-DD.log`）。
  - `relay/test.mjs` 覆盖备份与日志接口。

---

## 7. Xposed 入口与 compileOnly stub

### 7.1 入口声明

| 位置 | 内容 |
| --- | --- |
| `app/src/main/assets/xposed_init` | `dev.echoreply.app.EchoEntry` |
| `AndroidManifest.xml` meta-data `xposedmodule` | `true` |
| `AndroidManifest.xml` meta-data `xposeddescription` | `EchoReply: local-first AI chat reply assistant` |
| `AndroidManifest.xml` meta-data `xposedminversion` | `93` |
| `AndroidManifest.xml` meta-data `xposedscope` | `@array/xposed_scope`（14 项：9 个聊天宿主 + 5 个扩展 App；M7 起含抖音极速版 `com.ss.android.ugc.aweme.lite`，M8 起含 5 个扩展包名） |

### 7.2 `EchoEntry`

```kotlin
class EchoEntry : IXposedHookLoadPackage {
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        ExtraHooks.forPackage(lpparam.packageName)?.let { hook ->
            runCatching { hook.install(lpparam.classLoader) }
                .onFailure { XposedBridge.log("[EchoReply] extra hook failed: ${it.message}") }
            return
        }

        val adapter = when (lpparam.packageName) {
            "com.tencent.mm" -> WeChatAdapter()
            "com.tencent.mobileqq" -> QQAdapter()
            "com.tencent.wework" -> WeWorkAdapter()
            "com.immomo.momo" -> MomoAdapter()
            "com.ss.android.ugc.aweme" -> DouyinAdapter()
            "com.ss.android.ugc.aweme.lite" -> DouyinLiteAdapter()
            "cn.soulapp.android" -> SoulAdapter()
            "com.xingin.xhs" -> XhsAdapter()
            "com.p1.mobile.putong" -> TantanAdapter()
            else -> null
        } ?: return

        runCatching { adapter.install(lpparam.classLoader) }
            .onFailure { XposedBridge.log("[EchoReply] adapter install failed: ${it.message}") }
    }
}
```

- 运行在宿主进程内，`lpparam.classLoader` 用于反射宿主类。
- 只对已注册的包名生效（9 个聊天宿主 + 扩展 App：M8 5 个 + M9 3 个）；其余包名直接返回。
- M8 起先调用 `hook:extras` 的 `ExtraHooks.forPackage(packageName)`：命中即安装对应 `ExtraHook` 并返回；未命中再分发 9 个聊天宿主。
- M9 起 `hook:extras` 扩展统一在 `ExtraHooks.all` 注册（含 `BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook`），全部最佳努力 + `runCatching`。
- 9 个聊天适配器均基于 `hook:common` 的 `ViewHostAdapter`：微信适配器在 `hook:wechat`（含 M8 `WeChatStorageHook` 与 M9 `WeChatMomentsHook`，后者由 `WeChatAdapter.install` 调用安装），其余 8 个在 `hook:hosts`。
- `install` 失败只记录日志，不向宿主抛出异常。

### 7.3 为什么使用 compileOnly stub

- Xposed API（`de.robv.android.xposed.*`）在运行期由 LSPosed 框架注入到宿主进程的类加载器中，模块 APK **不应**把同名类打包进去，否则会与框架类冲突。
- 因此 `stubs:xposed` 只提供编译所需的类与方法签名（`IXposedHookLoadPackage`、`XC_LoadPackage.LoadPackageParam`、`XC_MethodHook`、`XposedBridge`、`XposedHelpers`），并以 `compileOnly` 依赖接入 `:app`、`:hook:common`、`:hook:wechat`、`:hook:hosts` 与 `:hook:extras`。
- 约定：
  - 不得把 `stubs:xposed` 改成 `implementation`；
  - 新增 Xposed API 调用前，先在 `stubs/xposed` 中补上对应占位方法/字段；
  - 不要依赖 stub 中的默认实现（如 `XposedHelpers.findClass` 返回 `null`），它们只用于编译，运行期由 LSPosed 真实实现接管。
- stub 模块的 Gradle `namespace` 为 `dev.echoreply.stubs.xposed`，Java 源码包名为 `de.robv.android.xposed`（与运行期 API 对齐）。

---

## 8. 扩展新宿主步骤

以新增宿主为例（M5 起视图型宿主统一放入 `hook:hosts`，复用 `hook:common`）：

1. **定义 `HostSpec`**：在 `hook/hosts`（或独立模块）的 `dev.echoreply.hook.hosts` 包下新增 `XxxSpec`，填写 `packageName`、`displayName`、`chatActivities`、`chatActivityContains`、`chatFragments`、`talkerKeys`、`sendLabels`、`groupSuffix`、`officialPrefix`，按需设置 `supportsAutoGreet`（M7，默认 `false`；宿主支持自动打招呼时置 `true`，如 `MomoSpec`）；类名 / talker key 按宿主版本运行时探测，不写死单一版本。
2. **实现适配器**：新增 `class XxxAdapter : ViewHostAdapter(XxxSpec.spec)`，必要时覆写 `chatContext` / `fillInput` / `sendMessage` / `showReplyUi`；通用逻辑（聊天页识别、消息读取、悬浮球 + 回复卡片、自动回复、防撤回留档）由 `hook:common` 提供。
3. **接入构建**：
   - 若新建模块：`settings.gradle.kts` 增加 `include(":hook:<host>")`，`app/build.gradle.kts` 增加 `implementation(project(":hook:<host>"))`；
   - 放入 `hook:hosts` 时无需改构建（依赖 `hook:api` + `hook:common` + `compileOnly(stubs:xposed)` 已就绪）。
4. **登记包名**：
   - `core/config/.../ConfigKeys.kt` 的 `HOST_PACKAGES` 加入宿主包名；
   - `app/src/main/res/values/arrays.xml` 的 `xposed_scope` 同步加入。
5. **分发**：`EchoEntry.handleLoadPackage` 的 `when` 增加 `"<package>" -> <Host>Adapter()` 分支。
6. **验证**：
   - 在 LSPosed 中启用模块并勾选该宿主作用域；
   - 宿主内验证会话识别、卡片、填入、发送；
   - 运行 `python3 scripts/provenance_check.py`，必须 `[OK]`。

**其他 App 扩展（M8 / M9，`hook:extras`）**：面向其他 App 的扩展统一放入 `hook:extras` 模块：

1. 实现 `ExtraHook` 接口（`install(classLoader)`）；
2. 在 `ExtraHooks.forPackage` 中按包名注册，并在 `ExtraHooks.all` 中登记（M9 起，`BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook` 均按此注册）；
3. 在 `app/src/main/res/values/arrays.xml` 的 `xposed_scope` 加入包名；
4. `EchoEntry` 会优先分发扩展包（命中即返回），无需改动聊天宿主分支；
5. 扩展实现一律最佳努力 + `runCatching`（失败只记日志，不影响宿主）；
6. 运行 `python3 scripts/provenance_check.py`，必须 `[OK]`。

---

## 9. 线程模型与错误处理

| 场景 | 线程 | 说明 |
| --- | --- | --- |
| Compose UI | 主线程 | `collectAsState()` 订阅 `EchoRepo.config` |
| 模型请求 | `Dispatchers.IO` | 三个 `LlmClient` 实现内部 `withContext(Dispatchers.IO)` |
| 配置读写 | 调用方线程 | `EchoRepo.update` 同步写 `StateFlow`、`SharedPreferences.apply()`、缓存文件（`runCatching`） |
| ContentProvider | Binder 线程 | `query` / `call` 读取配置并编码 JSON |
| 本地数据 | 调用方线程 | `EchoStore` 方法 `@Synchronized`，异常静默降级 |
| 自动回复轮询 | 主线程（2500ms 定时） | `ChatAutoReplyWatcher` 每 2500ms 轮询 `ChatViewFinder.collectRows`（`ChatViewFinder` 约定主线程调用）；生成仍由 `ChatReplyController` 后台线程完成 |
| 图片识别（M6） | 主线程取图 → 后台调用视觉模型 | `ChatReplyController` 在主线程调用 `ChatViewFinder.lastIncomingRow()` / `lastImageBase64(activity, maxSide = 768)` 取图（视图访问必须主线程），再在后台线程调用 `VisionService.describe`；失败静默降级 |
| 路线 B 结构化读取（M8） | 宿主回调线程 | `WeChatStorageHook` hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，记录最近一条对方消息与语音路径；`ChatViewFinder.structuredProvider` / `structuredVoicePath` 优先读取，视图遍历兜底 |
| 语音识别（M8） | 主线程取语音路径 → 后台调用 ASR | `ChatReplyController` 在 `[语音]` 占位符且 `asr` 已配置时，主线程经 `ChatViewFinder.lastVoicePath` 取路径并读字节，再在后台线程调用 `AsrService.transcribe`；失败静默降级 |
| 换一版 / 细条（M8） | 主线程 + 后台线程 | 「换一版」触发 `ChatReplyController(regenerate = true)` 在后台重新生成（memory 追加「换个说法：别和常见写法重复」）；`showBar` / `hideAll` 为主线程视图操作 |
| 电话处理（M8） | 广播回调线程 | `CallGuardReceiver` 接收 `PHONE_STATE`：`RINGING` 发来电通知并按 `autoAnswerCall` 自动接听，`IDLE` 按 `autoHangupCall` 自动挂断（Android 9+，权限不足或机型不支持时静默降级） |
| 微信版本页 / 答题库（M8） | 主线程 | `VersionManager` 用浏览器 Intent 打开 4 个豌豆荚历史版本页链接；`QuizBank` 读取 `assets/quiz_bank.json` 并用 `QuizMatcher` 匹配答案 |
| 其他 App 扩展（M8） | 宿主进程 | `EchoEntry` 优先调用 `ExtraHooks.forPackage` 安装对应 `ExtraHook`；失败仅 `XposedBridge.log`，不影响宿主 |
| 宿主适配器 | 后台线程 → 主线程 | `ChatReplyController` 在后台线程读配置、读写 `EchoStore` 并调用 `ReplyEngine`，主线程弹 `ChatOverlay` / 自动发送；9 个聊天宿主共用 `hook:common` 的同一套实现；5 个扩展 App 由 `hook:extras` 的 `ExtraHook` 独立处理 |
| 设置页工具（M6 / M7） | 主线程 / 后台线程 | 配置导出导入、日志读写、`UpdateChecker` 网络请求（后台）、云备份 `CloudSync`（后台网络）与设置页跳转；日志 / 用量文件读写为本地 IO |
| 自动打招呼（M7） | 主线程 | `ChatPageHooks.onResume` 在主线程按 `supportsAutoGreet && autoGreet && greetText` 触发，每个 talker 一次 |
| 朋友圈工具（M7） | 主线程 | `MomentsTools` 遍历 feed 视图、隐藏 feed 行、toast 与滚动到顶部均为视图操作 |
| 撤回提示改写（M7） | 宿主主线程 | `RecallNoticeHook` 在 `TextView.setText` 回调中读取 `EchoStore` 最近 `RecallRecord`（10 分钟内）并改写文本 |
| 无障碍服务（M7 / M9） | 系统回调线程 + 后台轮询 | M7 仅记录事件；M9 轮询 `/assist/cmd`，执行 `back` / `home` / `tap` / `text`（`dispatchGesture` / `performGlobalAction` / `ACTION_SET_TEXT`） |
| 屏幕共享（M9） | 前台服务 + 后台线程 | `ScreenShareService`：`MediaProjection` + `ImageReader` 每 1.5s 取帧 → JPEG → `PUT ${assist_url}/assist/frame`；需 `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` |
| 微信朋友圈 hook（M9） | 宿主主线程 / 宿主回调线程 | `WeChatMomentsHook`：`ImproveSnsTimelineUI.onResume` 滚顶 / 触发刷新、`OnlineVideoView` / `SnsOnlineVideoActivity` 禁止自动播放、隐藏访客视图 `GONE`、自动评论点击评论并填入文本；全部最佳努力 |
| 聊天记录同步（M9） | 宿主主线程 → 后台网络 | `HistorySync.maybeUpload` 在 `ChatAutoReplyWatcher.onTick` 末尾调用，60 秒节流，后台 `PUT ${historySyncUrl}/history/{talker}`；异常静默 |
| 微信版本一键安装（M9） | 后台线程 → 主线程回调 | `VersionManager.install` 用 OkHttp 下载到 `cacheDir/update.apk` → `PackageInstaller` 会话安装，失败且有 root 时 `pm install -r -d`；结果经 `onResult` 回调 |
| Xposed 入口 | 宿主进程 | `install` 由 `runCatching` 包裹，失败仅 `XposedBridge.log` |

错误处理原则：**核心模块不崩溃**。配置解码失败 → 默认配置；存储读写失败 → 空列表/忽略；网络失败 → `LlmException`，由 UI 展示 `e.message`；Xposed hook 失败 → 日志。

---

## 10. 构建、测试与 CI

- 仓库**没有 Gradle Wrapper**，直接使用系统/CI 提供的 `gradle`（本地开发环境为 Gradle 9.8.2）。
- 本地构建：`gradle :app:assembleDebug`（需 Android SDK 36 与 JDK 17+；`local.properties` 指定 `sdk.dir`）。
- 单元测试：`gradle :core:config:test :core:prompt:test :core:engine:test`（纯 JVM 模块，`kotlin("test")`；`:core:engine:test` 含 `ReplyEngineTest`、M6 的 `MultimodalTest` 与 M7 的 `QuizMatcherTest`，测试命令保持不变）；通用宿主框架：`gradle :hook:common:testDebugUnitTest`（`ChatTextTest` 16、`AutoReplyGateTest` 11、`RecallDiffTest` 12、`SentTrackerTest`）；微信适配器：`gradle :hook:wechat:testDebugUnitTest`（`WeChatTargetsTest` 11）。M8 / M9 均未新增测试命令，CI 命令保持不变；`:app` 通过 `implementation(project(":hook:extras"))` 引入扩展模块。
- `relay` 测试：`node relay/test.mjs`（M7 覆盖 `PUT /backup/{id}`、`GET /backup/{id}`、`POST /log`；M9 新增接口 `PUT` / `GET /assist/frame`、`POST` / `GET /assist/cmd?since=`、`PUT` / `GET /history/{id}` 沿用同一脚本）。
- Magisk 模块打包：`python3 scripts/make_magisk_modules.py` → `dist/echoreply_keepalive.zip` / `dist/echoreply_hide.zip` / `dist/echoreply_tablet.zip`。
- 来源自检：`python3 scripts/provenance_check.py`（跳过自身、构建目录与二进制扩展名）。
- CI（`.github/workflows/ci.yml`）：push / PR 触发，`ubuntu-latest`，步骤为 setup-java 17 → setup-android（安装 `platforms;android-36`）→ `gradle/actions/setup-gradle`（指定 Gradle 9.8.2）→ 运行 `gradle :core:config:test :core:prompt:test :core:engine:test :core:data:testDebugUnitTest :hook:common:testDebugUnitTest :hook:wechat:testDebugUnitTest :app:assembleDebug` → 运行 `python3 scripts/provenance_check.py` → 上传 debug APK。

---

## 11. M7 扩展能力（1.1.0）

### 11.1 App 设置页新增区（M7）

| 区块 | 配置 / 实现 | 说明 |
| --- | --- | --- |
| 自动互动 | `HooksConfig.autoGreet` / `greetText` / `groupQa` | 自动打招呼（受宿主 `supportsAutoGreet` 约束）与群答疑提示；默认关闭 |
| 朋友圈工具 | `MomentsConfig.autoRefresh` / `hideAds` / `hideVisitor` / `autoComment` / `autoEnter` / `disableVideoAutoplay` / `keywordFilter` / `monitorContacts` | 视图级能力由 `hook:common` 的 `MomentsTools` 实现；`autoEnter` / `disableVideoAutoplay` / `autoComment` 仅保留配置，代码注释说明与宿主版本相关、未实现 |
| 平台版本 | `PackageManager` 查询 | 列出 9 个宿主的安装版本（未安装显示未安装），每项可「打开应用详情」 |
| 日志上传 | `EchoLog.upload()` | 手动触发，上传到占位常量 `UPLOAD_URL`（未替换前不生效）；不自动上传 |
| 云备份 | `CloudSync.backup()` / `CloudSync.restore()` | 备份服务器地址存 SharedPreferences `backup_url`；`PUT` / `GET <url>/backup/echoreply`；默认未配置 |
| 关于 | 文案 | 「版本 1.1.0 · 扩展工具」 |

### 11.2 relay 备份与日志接口（M7）

| 接口 | 行为 |
| --- | --- |
| `PUT /backup/{id}` | 写入备份到 `BACKUP_DIR`；`id` 必须匹配 `[A-Za-z0-9_-]{1,64}`，不合法返回 400 |
| `GET /backup/{id}` | 读取备份；不存在返回 404 |
| `POST /log` | 日志追加到 `LOG_DIR` 下的按天文件 |

`relay/test.mjs` 覆盖以上接口。`relay/` 仍是可选自建服务，不参与 Android 构建。

### 11.3 Magisk 模块（M7）

| 模块 | 作用 |
| --- | --- |
| `magisk/echoreply_keepalive` | 开机自动授权：deviceidle 白名单、appops、电池优化、通知使用权 / 无障碍写入 |
| `magisk/echoreply_hide` | denylist 移出宿主 + resetprop 基础隐藏 |
| `magisk/echoreply_tablet` | resetprop 平板属性 |

`scripts/make_magisk_modules.py` 将三个模块打包为 `dist/echoreply_keepalive.zip` / `dist/echoreply_hide.zip` / `dist/echoreply_tablet.zip`。模块只改系统侧配置，不修改 APK 与宿主进程逻辑。

### 11.4 答题匹配引擎（`core:engine`，M7）

- `QuizMatcher`：`normalize` 归一化文本后打分 —— 完全匹配 100、包含 60（被包含一方长度 ≥ 4）、关键词命中每个 +10（最多 40）。
- `QuizMatcherTest`：≥8 个用例，随 `:core:engine:test` 运行（测试命令不变）。
- M9 起 BYD 安全打卡的宿主 hook 由 `BydQuizExtraHook`（`hook:extras`）接入，`QuizMatcher` 与 `QuizBank` 保留。

### 11.5 无障碍骨架（`app`，M7）

- `app/src/main/java/dev/echoreply/app/assist/AssistAccessibilityService.kt`：M7 仅记录无障碍事件，**不执行任何自动操作**；M9 起升级为远程协助命令执行端（轮询 `/assist/cmd` 执行 `back` / `home` / `tap` / `text`）。
- `app/src/main/res/xml/accessibility_config.xml` + `AndroidManifest.xml` 中的 service 声明。
- M9 的完整远程协助 / 屏幕共享见第 13 节（`ScreenShareService` + relay `assist` 接口）。

---

## 12. M8 补齐能力（1.2.0）

### 12.1 路线 B 与语音 ASR（`hook:wechat` + `hook:common`）

| 组件 | 模块 | 职责 |
| --- | --- | --- |
| `WeChatStorageHook` | `hook:wechat` | hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，反射读取 `talker` / `content` / `type` / `isSend` / `imgPath`，记录最近一条对方消息与语音文件路径 |
| `ChatText.Row.voicePath` | `hook:common` | 消息行承载语音文件路径 |
| `ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath` | `hook:common` | 结构化消息优先、视图遍历兜底；`lastVoicePath` 取最近一条语音路径 |
| `ChatReplyController`（M8） | `hook:common` | `[语音]` 占位符且 `asr` 已配置时，主线程取语音文件路径 → 读字节 → `AsrService.transcribe` → `effectiveIncoming = "对方发来一段语音：<文字>"`；新增 `regenerate` 参数（换一版：memory 追加「换个说法：别和常见写法重复」） |
| `ChatOverlay`（M8） | `hook:common` | `showCard(..., onRegenerate)` 新增「换一版」按钮；`showBar` 顶部 30dp 细条「✦ AI 回复」，与悬浮球同时显示，`hideAll` 一起移除 |
| `ChatPageHooks`（M8） | `hook:common` | 聊天页同时显示细条与悬浮球 |

### 12.2 其他 App 扩展（`hook:extras`）

| 扩展 | 包名 | 能力 |
| --- | --- | --- |
| 七猫 | `com.kmxs.reader` | 本地会员 / 跳开屏广告 |
| 番茄 | `com.dragon.read` | `PrivilegeManager.isVip` |
| 番茄畅听 | `com.xs.fm` | 已接入 `hook:extras`（按宿主版本验证） |
| 盐言故事 | `com.zhihu.vip.android` | 允许截图 |
| 多邻国 | `com.duolingo` | Max 会员 |

`ExtraHook` 接口 + `ExtraHooks.forPackage` 按包名分发；`EchoEntry` 对扩展包优先分发；`xposed_scope` 加入 5 个扩展包名。M8 阶段「金币任务自动领」尚未实现，M9 由 `HongguoTaskExtraHook` / `TomatoTaskExtraHook` 补上（最佳努力，见第 13 节）。

### 12.3 App 新增（M8）

| 区块 / 组件 | 实现 | 说明 |
| --- | --- | --- |
| 电话处理 | `HooksConfig.autoAnswerCall` / `autoHangupCall` + `CallGuardReceiver` | 监听 `PHONE_STATE`：来电通知、自动接听、自动挂断；权限 `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS`，Android 9+ 支持挂断（自动接听同样要求 Android 9+ 与权限）；日志只记录状态与号码是否为空，不落号码全文 |
| 微信版本 | `VersionManager` | 4 个豌豆荚历史版本页链接，用系统浏览器打开，不内置 APK；M9 增一键安装 `VersionManager.install`（见第 13 节） |
| 答题库 | `QuizBank` + `assets/quiz_bank.json` | 本地题库（示例安全题 ≥8 条），用 `QuizMatcher` 匹配；设置页「答题库」可测试匹配；M9 起 BYD 安全打卡宿主 hook 由 `BydQuizExtraHook` 接入 |
| 关于 | 文案 | 「版本 1.2.0 · 补齐版」 |

---

## 13. M9 能力（1.3.0）

### 13.1 微信朋友圈真实 hook（`hook:wechat`，`WeChatMomentsHook`）

| 能力 | 实现 | 说明 |
| --- | --- | --- |
| 自动进入 | `WeChatMomentsHook` | LauncherUI 点「发现」→「朋友圈」进入朋友圈页 |
| 自动刷新 | `WeChatMomentsHook` | hook `ImproveSnsTimelineUI.onResume`，滚到顶部并触发刷新 |
| 隐藏访客 | `WeChatMomentsHook` | 「谁看过我 / 访客」视图设为 `GONE` |
| 禁止视频自动播放 | `WeChatMomentsHook` | hook `OnlineVideoView` / `SnsOnlineVideoActivity` |
| 自动评论 | `WeChatMomentsHook` | 对命中关键词 / 监控联系人的动态点击评论并填入文本；部分宿主版本可能降级为视图级 |

`WeChatAdapter.install` 调用 `WeChatMomentsHook.install`；M7 的 `MomentsTools` 视图级能力保留。

### 13.2 BYD 安全打卡宿主 hook + 金币任务（`hook:extras`）

| 扩展 | 包名 | 能力 |
| --- | --- | --- |
| `BydQuizExtraHook` | 按原版包名 | WebView 注入 / 原版机制等价（按原版包名与机制） |
| `HongguoTaskExtraHook` | `com.phoenix.read` | 金币任务 |
| `TomatoTaskExtraHook` | `com.dragon.read` | 金币任务 |

统一在 `ExtraHooks.all` 注册；全部最佳努力 + `runCatching`（依赖宿主版本类名，宿主改版后可能失效）。

### 13.3 远程协助 / 屏幕共享（`app` + `relay`）

| 组件 / 接口 | 实现 | 说明 |
| --- | --- | --- |
| `ScreenShareService` | `app` | `MediaProjection` + `ImageReader` 每 1.5s 取帧 → JPEG → `PUT ${assist_url}/assist/frame`；前台服务；Manifest 增 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PROJECTION` 与 service 声明 |
| `AssistAccessibilityService` | `app` | 轮询 `/assist/cmd`，执行 `back` / `home` / `tap` / `text`（`dispatchGesture` / `performGlobalAction` / `ACTION_SET_TEXT`） |
| 设置页「远程协助」 | `SettingsScreen` | `assist_url` 输入、开启屏幕共享、无障碍设置 |
| relay `assist` 接口 | `relay/` | `PUT` / `GET /assist/frame`、`POST` / `GET /assist/cmd?since=` |
| relay `history` 接口 | `relay/` | `PUT` / `GET /history/{id}` |

依赖用户自建 relay，仅提供无障碍命令 + 屏幕帧，**无音频**。

### 13.4 聊天记录云同步（`hook:common`，`HistorySync`）

- `HooksConfig.historySyncUrl`（默认 `""`）；`HistorySync.maybeUpload` 把 `EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流；`ChatAutoReplyWatcher.onTick` 末尾调用。
- 仅同步本机 `EchoStore` 的回复历史 / 撤回留档，**不含宿主原生聊天数据库**；设置页新增「聊天记录同步地址」。

### 13.5 微信版本一键安装（`app`）

- `VersionManager.install(context, url, onResult)`：OkHttp 下载到 `cacheDir/update.apk` → `PackageInstaller` 会话安装；失败且有 root 时回退 `pm install -r -d`。
- Manifest 新增 `REQUEST_INSTALL_PACKAGES`；设置页每个版本链接旁新增「下载并安装」按钮。

### 13.6 App 设置页新增（M9）

| 区块 | 实现 | 说明 |
| --- | --- | --- |
| 远程协助 | `assist_url`（prefs）+ `ScreenShareService` + 无障碍设置 | 开启屏幕共享、填写 relay 地址、跳转无障碍设置 |
| 聊天记录同步地址 | `HooksConfig.historySyncUrl` | 对应 `HistorySync.maybeUpload` |
| 微信版本 | `VersionManager.install` | 每个版本链接旁「下载并安装」 |

---

## 14. 已知限制与演进方向

| 项 | 现状（1.5.0 / UI v3） | 计划 |
| --- | --- | --- |
| UI 主题 | 1.5.0 已升级为「MD3 + 液态玻璃」v3：MD3 动态取色 `surface` 背板（Android 12+ 壁纸取色，回退 M3 基线浅 / 深色板）、`EchoBackdrop` 三色团 + 淡斜纹、AGSL 液态玻璃着色器（API 33+ `RuntimeShader`，API 31–32 `Modifier.blur` 磨砂，API 26–30 半透明 `surfaceContainer` + 描边）、玻璃卡片与浮动玻璃导航 4 tab（总览 / 试答 / 模型 / 设置）；新增 `ui/glass/Glass.kt`（`GlassParams` / `GlassDefaults` / `GlassSurface`）、`ui/glass/Backdrop.kt`（`EchoBackdrop`）与 `assets/shaders/liquid_glass.agsl`，`EchoTheme.kt` 改用 MD3 动态取色 + `EchoType`，`EchoComponents.kt` 改 M3 语义色 + 玻璃卡，`PlaygroundScreen` / `ModelScreen` / `SettingsScreen` 换皮（设置页原有功能全部保留）；见 `docs/UI_DESIGN.md` | 后续迭代按设计文档维护 |
| 配置变更广播 | `EchoRepo` 保存配置后发送 `dev.echoreply.action.CONFIG_CHANGED`（不带配置正文） | 宿主侧按需注册广播并刷新内存配置 |
| Provider 访问控制 | 已按 `HOST_PACKAGES` 校验调用包名（9 个聊天宿主，M7 补充抖音极速版） | — |
| 多宿主适配 | 14 项作用域：9 个聊天宿主（微信 + QQ / 企业微信 / 陌陌 / 抖音 / 抖音极速版 / Soul / 小红书 / 探探）+ 5 个扩展 App（`hook:extras`，M9 另有 `BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook` 按对应包名勾选）；`hook:common` 通用视图型框架 + `hook:wechat` 薄适配器（M8 增 `WeChatStorageHook`，M9 增 `WeChatMomentsHook`）+ `hook:hosts` 8 个适配器；群聊 / 公众号 scope 在运行时判断 | 各宿主 `HostSpec` 的类名与 talker key 是启发式配置，需按真机版本验证并微调 |
| 自动回复与个性化 | M4 已实现长期记忆、风格学习、回复历史、自动回复、防撤回留档；M7 新增 `SentTracker`（记录我方发送文本）、手动打字风格采集（跳过 `SentTracker`）、群答疑提示（`hooks.groupQa`）、撤回提示改写（`RecallNoticeHook`，带原内容） | 仍待做：App 端查看宿主数据（记忆 / 表达样本 / 撤回留档 / 回复历史） |
| App 端数据查看 | 宿主侧写入的 `memory.json` / `style.json` / `recall.json` / `history.json` 尚未在 App 内展示 | 后续在 App 内查看 / 清理宿主数据 |
| 多模态（识图） | M6 已接入：`VisionClient`（三种视觉协议）+ `VisionService`；宿主侧 `ChatViewFinder.lastImageBase64` 取图 → `VisionService.describe` → `effectiveIncoming` | 各宿主图片占位符文案差异按真机版本补全 |
| 多模态（ASR） | M6 提供 `AsrClient` / `AsrService` 与 App「语音识别」配置段；M8 微信路线 B 起 `ChatReplyController` 在 `[语音]` 占位符且 `asr` 已配置时，经 `ChatViewFinder.lastVoicePath` → `AsrService.transcribe` 转写为「对方发来一段语音：<文字>」 | 其他聊天宿主仍为视图链路，待按宿主版本接入 |
| 结构化消息读取（路线 B） | M8 微信已接入：`WeChatStorageHook`（hook `com.tencent.mm.storage.g9` 等）记录最近一条对方消息与语音路径，`ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath` 结构化优先、视图兜底；其他宿主仍为视图型链路 | 微信存储类名与 talker key 需真机按版本验证；其他宿主按版本扩展 |
| 朋友圈 / 自动评论 / 自动进入 / 视频自动播放 / 隐藏访客 | M9 真实 hook `WeChatMomentsHook`：自动进入（LauncherUI 点「发现」→「朋友圈」）、自动刷新（`ImproveSnsTimelineUI.onResume`）、隐藏访客视图 `GONE`、禁止视频自动播放（`OnlineVideoView` / `SnsOnlineVideoActivity`）、自动评论（点击评论并填入文本）；M7 的视图级 `MomentsTools`（关键词过滤 / 去广告 / 监控联系人 / `autoRefresh`）保留 | 所有 hook 点类名 / 方法名需真机按微信版本验证；自动评论在部分版本可能降级为视图级 |
| 自动打招呼 | M7 已接入 `ChatPageHooks`（`supportsAutoGreet && autoGreet && greetText`，每 talker 一次；`MomoSpec` 已开启） | 其余宿主按真机验证后开启 `supportsAutoGreet` |
| 微信版本管理 / 一键安装 | M8 提供 `VersionManager`：4 个豌豆荚历史版本页链接，浏览器打开，不内置 APK；M9 增 `VersionManager.install(context, url, onResult)`：OkHttp 下载到 `cacheDir/update.apk` → `PackageInstaller` 会话安装，失败且有 root 时回退 `pm install -r -d`；Manifest 增 `REQUEST_INSTALL_PACKAGES` | 版本映射与业务代码分离后评估；下载源与包校验按需加强 |
| 电话接听 / 挂断 / 通话 WebSocket | M8 提供 `CallGuardReceiver`（`PHONE_STATE`）：来电通知 + 自动接听 + 自动挂断（`autoAnswerCall` / `autoHangupCall`，权限 `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS`，Android 9+）；通话 WebSocket 未实现 | 通话 WebSocket 待后续版本 |
| 远程协助 / 屏幕共享 | M9 已实现：`ScreenShareService`（`MediaProjection` + `ImageReader` 每 1.5s 取帧，JPEG `PUT ${assist_url}/assist/frame`，前台服务）+ `AssistAccessibilityService`（轮询 `/assist/cmd`，执行 `back` / `home` / `tap` / `text`）+ 设置页「远程协助」+ relay `assist` 接口；无音频 | 依赖用户自建 relay；音频与更多命令类型待后续版本 |
| BYD 安全打卡宿主 hook | M9 已接入 `BydQuizExtraHook`（WebView 注入 / 原版机制等价，按原版包名与机制），最佳努力 + `runCatching`；`QuizMatcher` 与 `QuizBank` 仍保留 | 按宿主版本验证 WebView 注入点 |
| 聊天记录云同步 | M9 已实现 `HistorySync.maybeUpload`：`EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流；仅同步本机 `EchoStore` 数据，不含宿主原生聊天数据库 | 宿主原生聊天数据库不在同步范围内 |
| 更新检查 | `UpdateChecker` 走 GitHub Releases API；仓库常量为占位 `echoreply/echoreply` | 发布前替换为实际仓库 |
| 本地存储 | JSON 文件整读整写（含 `usage.json`，保留 30 天） | 后续迁移 Room |
| API Key 存储 | SharedPreferences 明文 | 后续评估加密存储（Android Keystore） |
| 单元测试 | `core:config`、`core:prompt`、`core:engine`（含 `MultimodalTest`、M7 的 `QuizMatcherTest`）、`hook:common`（`ChatTextTest` 16、`AutoReplyGateTest` 11、`RecallDiffTest` 12、`SentTrackerTest`）与 `hook:wechat`（`WeChatTargetsTest` 11）已有用例；M8 / M9 未新增测试命令 | 补齐兼容性矩阵与更多边界用例 |
| 日志 | M6 已实现 `EchoLog`（`filesDir/echoreply-log.txt`，>200KB 截断至 100KB），设置页可查看 / 清空 / 复制；M7 增加手动上传 `EchoLog.upload`（`UPLOAD_URL` 占位），默认不上传；M8 `CallGuardReceiver` 记录来电状态（不落号码全文） | 宿主侧 `XposedBridge.log` 与 `EchoLog` 的统一归档 |
| 其他 App 扩展 | M8 已实现 `hook:extras`：`ExtraHook` + `ExtraHooks.forPackage`，5 个扩展（七猫 `com.kmxs.reader` / 番茄 `com.dragon.read` / 番茄畅听 `com.xs.fm` / 盐言故事 `com.zhihu.vip.android` / 多邻国 `com.duolingo`）；M9 新增 `BydQuizExtraHook` / `HongguoTaskExtraHook`（`com.phoenix.read`）/ `TomatoTaskExtraHook`（`com.dragon.read`），统一在 `ExtraHooks.all` 注册，全部最佳努力 + `runCatching` | 金币任务依赖宿主版本类名，宿主改版后可能失效；扩展能力按宿主版本验证 |

---

## 15. UI 图层（1.5.0，UI v3）

1.5.0 将 App 的 Compose UI 升级为「MD3 + 液态玻璃」（设计文档见 [`UI_DESIGN.md`](UI_DESIGN.md)，实现契约见 [`UI_V3_SPEC.md`](UI_V3_SPEC.md)，预览图见 `ui-preview/v3/`）。UI 层只依赖 `EchoRepo.config`（`collectAsState()`）与各屏幕回调，不新增状态框架。

**图层顺序**：`EchoTheme`（MD3 动态取色 + `EchoType` 字体令牌）→ `EchoBackdrop`（最底层的全屏背板：`surface` + 3 个淡色团 + 淡斜纹）→ `GlassSurface`（玻璃容器：背景层按绝对位置平移重画同一背板场景并经 AGSL 折射；叠层 tint / 高光 / 1dp 描边；content 在玻璃之上、不参与折射）→ `EchoComponents`（`EchoPageHeader` / `EchoCard` / `EchoSection` / `EchoPill` / `EchoStat` / `EchoSwitchRow` / `EchoSmallButton` / `EchoDivider` / `EchoTextField`）→ 屏幕（`HomeScreen` / `PlaygroundScreen` / `ModelScreen` / `SettingsScreen`）→ `EchoDock`（底部浮动玻璃导航，4 tab）。

| 文件 | 职责 |
| --- | --- |
| `ui/EchoTheme.kt` | `EchoType`（`display` 32sp / `headline` 22sp / `title` 16sp / `body` 14sp / `small` 12sp / `eyebrow` 等宽 11sp + 1.2sp 字距）与 `EchoTheme`：Android 12+ 用 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 壁纸取色，低版本回退 M3 基线 `lightColorScheme` / `darkColorScheme`；不再导出 `EchoPalette` |
| `ui/glass/Backdrop.kt` | `EchoBackdrop`、`drawEchoScene(scheme, sceneSize, time)`（`surface` + primary / tertiary / secondary 色团 + 淡斜纹）、`rememberEchoSceneSize()`（`LocalWindowInfo.containerSize` → `displayMetrics` → 1080×2400） |
| `ui/glass/Glass.kt` | `GlassParams`、`GlassDefaults`（`card` / `navBar` / `dialog` / `chip`）、`GlassSurface`（背景层 + 叠层 + content）、`rememberLiquidGlassShader()`（从 assets 读 AGSL 并构造 `RuntimeShader`） |
| `assets/shaders/liquid_glass.agsl` | 液态玻璃 AGSL：圆角矩形 SDF + `circleMap` 边缘折射 + depth + 7 次色散采样 + 12 点 frost 模糊 + highlight + tint |
| `ui/EchoComponents.kt` | 9 个通用组件；`EchoCard` / `EchoSection` 默认 `GlassSurface`（24dp，`GlassDefaults.card`），`glass = false` 回退 M3 `Surface(surfaceContainerLow)`；颜色全部取 `MaterialTheme.colorScheme.*` |
| `ui/HomeScreen.kt` | 总览页：今日回复、三格统计、当前方案、快捷入口、检查清单（版本 1.5.0） |
| `ui/PlaygroundScreen.kt` / `ui/ModelScreen.kt` / `ui/SettingsScreen.kt` | 换皮（逻辑与设置项不变）；设置页 11 组可折叠玻璃卡，全部原有功能保留 |
| `MainActivity.kt` | `EchoTheme { EchoRoot(repo) }`；`EchoRoot` = `Box { EchoBackdrop; Scaffold(containerColor = Transparent, bottomBar = EchoDock) }`；`EchoDock` 为浮动玻璃导航（28dp，`GlassDefaults.navBar`，水平 16dp / 垂直 10dp 外边距，选中项 `secondaryContainer` 胶囊），4 tab 总览 / 试答 / 模型 / 设置 |

**RuntimeShader 与降级**：API 33+（`Build.VERSION_CODES.TIRAMISU`）用 `RuntimeShader(agsl)` + `RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()`，在背景层的 `Modifier.graphicsLayer` 上设置 `renderEffect`、`shape` 与 `clip`；API 31–32 用 `Modifier.blur(16.dp, BlurredEdgeTreatment(shape))` 磨砂；API 26–30（或 shader 读取 / 创建失败）回退半透明 `surfaceContainer`（55%）+ tint + 高光 + 1dp `outlineVariant` 描边。整个链路包 `runCatching`，失败置 `shaderFailed` 后永久降级，不崩溃（`minSdk = 26`）。
