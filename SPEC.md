# EchoReply 行为规格（SPEC）

> 版本：1.5.0（对应配置 `schema = 1`）
> 适用对象：EchoReply Android 应用（`dev.echoreply.app`）、LSPosed/Xposed 模块及全部子模块
> 性质：**clean-room 行为规格**。本文档是 EchoReply 独立实现的唯一行为依据；项目内所有包名、类名、协议字段、提示词与界面文案均为 EchoReply 自有，不引用任何第三方应用的标识、接口、域名或作者信息。

---

## 1. 产品定位

EchoReply（包名 `dev.echoreply.app`，配置 Provider authority `dev.echoreply.config`，配置 `schema = 1`）是一个**本地优先（local-first）、BYOK（Bring Your Own Key）免费**的开源 LSPosed/Xposed AI 聊天回复助手。

核心原则：

1. **本地优先**：配置、记忆、表达样本、撤回留档与回复历史全部保存在用户设备本地；项目不运营任何服务器，也不提供官方云端中转。仓库附带的 `relay/` 是**可选的自建转发示例**（由用户自行部署，不参与 Android 构建，不属于官方服务）。
2. **BYOK 免费**：用户自行填写自己申请的模型 API Key 与接口地址（或选用公开的官方接口预设）；软件本身不收费、无内购。
3. **无账号、无卡密**：没有注册/登录，没有激活码，没有设备绑定，没有付费墙。
4. **用户可控**：是否自动发送、对哪些会话生效、发送什么内容，均由用户显式配置；默认不自动发送。
5. **开源**：GNU General Public License v3.0（GPL-3.0）。

### 1.1 运行环境

| 项目 | 要求 |
| --- | --- |
| 系统 | Android 8.0+（`minSdk 26`），`targetSdk 36`、`compileSdk 36` |
| 框架 | LSPosed / Xposed（`xposedminversion = 93`） |
| 前提 | 设备已 root 并安装可用的 LSPosed；模块已启用且宿主 App 已勾选作用域 |
| 权限 | `android.permission.INTERNET`（仅用于访问用户配置的模型接口）；`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`（保活引导）；M8 电话处理另需 `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS`（可选授权，未授权时静默降级）；M9 远程协助 / 屏幕共享另需 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PROJECTION`（前台服务）；M9 微信版本一键安装另需 `REQUEST_INSTALL_PACKAGES` |

### 1.2 支持的宿主（`ConfigKeys.HOST_PACKAGES`）

| App | 包名 | 适配器状态（1.3.0 / M9） |
| --- | --- | --- |
| 微信 | `com.tencent.mm` | 已实现（M3–M4，M5 起为薄适配器：`hook:wechat`，复用 `hook:common`；M8 起路线 B 结构化消息读取 `WeChatStorageHook` 与语音消息 ASR；M9 起朋友圈真实 hook `WeChatMomentsHook`：自动进入 / 自动刷新 / 隐藏访客 / 禁止视频自动播放 / 自动评论，由 `WeChatAdapter.install` 调用安装） |
| QQ | `com.tencent.mobileqq` | 已实现（M5，`hook:hosts`：视图型通用框架，版本无关；类名 / talker key 可按版本微调） |
| 企业微信 | `com.tencent.wework` | 已实现（M5，`hook:hosts`：视图型通用框架，版本无关；类名 / talker key 可按版本微调） |
| 陌陌 | `com.immomo.momo` | 已实现（M5，`hook:hosts`：视图型通用框架；M7 设 `supportsAutoGreet = true`，支持自动打招呼） |
| 抖音 | `com.ss.android.ugc.aweme` | 已实现（M5，`hook:hosts`：视图型通用框架，版本无关；类名 / talker key 可按版本微调） |
| 抖音极速版 | `com.ss.android.ugc.aweme.lite` | 已实现（M7，`hook:hosts`：`DouyinLiteAdapter`，视图型通用框架；类名 / talker key 可按版本微调） |
| Soul | `cn.soulapp.android` | 已实现（M5，`hook:hosts`：视图型通用框架，版本无关；类名 / talker key 可按版本微调） |
| 小红书 | `com.xingin.xhs` | 已实现（M5，`hook:hosts`：视图型通用框架，版本无关；类名 / talker key 可按版本微调） |
| 探探 | `com.p1.mobile.putong` | 已实现（M5，`hook:hosts`：视图型通用框架，版本无关；类名 / talker key 可按版本微调） |

**扩展 App（`hook:extras`，M8 5 个 + M9 3 个）**：

| App | 包名 | 适配器状态（1.3.0 / M9） |
| --- | --- | --- |
| 七猫 | `com.kmxs.reader` | 已实现（M8，`hook:extras`：本地会员 / 跳开屏广告） |
| 番茄 | `com.dragon.read` | 已实现（M8，`hook:extras`：`PrivilegeManager.isVip`；M9 增 `TomatoTaskExtraHook`：金币任务，最佳努力） |
| 番茄畅听 | `com.xs.fm` | 已实现（M8，`hook:extras`） |
| 盐言故事 | `com.zhihu.vip.android` | 已实现（M8，`hook:extras`：允许截图） |
| 多邻国 | `com.duolingo` | 已实现（M8，`hook:extras`：Max 会员） |
| BYD 安全打卡 | 按原版包名 | 已实现（M9，`hook:extras`：`BydQuizExtraHook`，WebView 注入 / 原版机制等价，最佳努力） |
| 红果 | `com.phoenix.read` | 已实现（M9，`hook:extras`：`HongguoTaskExtraHook`，金币任务，最佳努力） |

> 上述 9 个聊天宿主包名与 5 个扩展 App 包名（共 14 项）同时写入 `app/src/main/res/values/arrays.xml` 的 `xposed_scope`（M7 起含抖音极速版 `com.ss.android.ugc.aweme.lite`；M8 起含 5 个扩展包名），用于 LSPosed 作用域提示。M9 新增的 `BydQuizExtraHook` / `HongguoTaskExtraHook`（`com.phoenix.read`）/ `TomatoTaskExtraHook`（`com.dragon.read`）统一在 `ExtraHooks.all` 注册，全部最佳努力 + `runCatching`；`TomatoTaskExtraHook` 与 M8 的 `TomatoExtraHook` 同包名，其余按对应宿主包名勾选作用域。
>
> M6（1.0.0）：图片识别已接入（视图取图：`ChatViewFinder.lastImageBase64` → `VisionService.describe`，9 个聊天宿主通用）。
>
> M7（1.1.0）：新增抖音极速版适配器 `DouyinLiteAdapter`（`hook:hosts`）；`HostSpec` 新增 `supportsAutoGreet`（`MomoSpec` 为 `true`），`ChatPageHooks` 据此触发自动打招呼；朋友圈工具为视图级实现（`MomentsTools`）。
>
> M8（1.2.0）：`EchoEntry` 对扩展包优先分发到 `hook:extras` 的 `ExtraHooks.forPackage`；微信消息读取接入路线 B（`WeChatStorageHook` 结构化读取，`ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath` 结构化优先、视图兜底）；`[语音]` 占位符在 `asr` 已配置时经 `AsrService.transcribe` 转写为「对方发来一段语音：<文字>」。
>
> M9（1.3.0）：`WeChatAdapter.install` 同时安装 `WeChatMomentsHook`（朋友圈真实 hook）；`hook:extras` 扩展在 `ExtraHooks.all` 统一注册（含 `BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook`），全部最佳努力 + `runCatching`；远程协助由 `ScreenShareService` + `AssistAccessibilityService` + relay `assist` 接口承担，聊天记录同步由 `HistorySync.maybeUpload` 承担。

---

## 2. 术语

| 术语 | 含义 |
| --- | --- |
| 宿主（Host） | 被 Xposed/LSPosed 注入的聊天 App 进程（见 1.2） |
| 适配器（HostAdapter） | 每个宿主一个实现，负责识别会话、读取消息、填入/发送、展示回复卡片 |
| 配置（Config） | `EchoConfig`，schema=1 的 JSON 配置，经 ContentProvider 提供给宿主 |
| 场景（Scene） | `private` 私聊 / `group` 群聊 / `official` 公众号或服务通知 |
| 生效范围（Scope） | `reply.scope` 的三个开关，决定哪些场景触发回复能力 |
| 策略（Strategy） | 候选回复的意图标签：`safe` 稳妥 / `follow` 接住 / `push` 推进 / `stop` 收手 |
| 候选（Candidate） | 一次生成返回的一条可直接发送的回复文本及其策略 |
| 回复卡片（ReplyCard） | 宿主聊天页上的候选列表 UI，支持复制 / 填入 / 发送 |
| 手动 / 半自动 / 自动 | 三种触发模式，见 9.2 |

---

## 3. 功能清单与优先级

### 3.1 P0 —— 首个可用版本必须完成

| 编号 | 功能 | 行为要求 | 验收要点 |
| --- | --- | --- | --- |
| P0-1 | 配置中心 | Compose 三页签：试一句 / 模型 / 设置；配置读写统一走 `EchoRepo` | 保存后重启 App 配置仍在；`updatedAt` 每次保存刷新 |
| P0-2 | 模型 BYOK | 预设服务商 + 自定义 endpoint / key / model / temperature / maxTokens / stream；提供“测试连接” | 测试请求成功显示“连接成功”，失败显示错误原因；不泄露 Key |
| P0-3 | 人设 / 语气 | 6 种语气预设 + 自定义人设文本 | 语气指令与人设进入 system 提示词 |
| P0-4 | 聊天回复卡片 | 在宿主聊天页展示 1–4 条候选，带策略标签、复制 / 填入 / 发送 | 候选策略不重复；卡片不阻塞宿主输入与返回 |
| P0-5 | 手动 / 半自动 / 自动 | 手动：用户点击生成；半自动：选候选填入输入框，由用户发送；自动：`autoSend = true` 时直接填入并发送 | 默认关闭自动发送；自动发送前必须由用户显式开启 |
| P0-6 | 生效范围 | `privateChat` / `groupChat` / `official` 三个开关，默认仅私聊 | 不在范围内的会话不展示卡片、不自动发送 |
| P0-7 | 长期记忆 | 按 `contactId` 保存关于对方的记忆要点，生成时注入提示词 | 上限 500 条；只取当前联系人的记忆，最多 20 条进入提示词 |
| P0-8 | 学我说话 | 保存用户本人的表达样本，作为 few-shot 注入 | 上限 300 条；最多 10 条进入提示词 |
| P0-9 | 防撤回留档 | 检测到撤回时保留原文，可写入 `recall.json` | `antiRecall` 与 `recallArchive` 独立开关，默认开启；上限 500 条 |
| P0-10 | 历史 | 记录每次生成的输入与候选（`history.json`） | 上限 200 条；可在 App 内查看与清理 |
| P0-11 | 更新检查 | 检查项目 GitHub Releases 是否有新版本，由用户确认后跳转 | 不自动下载安装；不携带任何设备标识 |

### 3.2 P1 —— 增强能力

| 编号 | 功能 | 行为要求 |
| --- | --- | --- |
| P1-1 | 识图 | `vision.enabled = true` 且配置完整时，把图片消息交给用户配置的视觉模型，得到描述/文字后再生成回复；图片只发送到 `vision.endpoint` |
| P1-2 | ASR | `asr.enabled = true` 时把语音消息转文字后再生成回复；音频只发送到 `asr.endpoint` |
| P1-3 | 朋友圈工具 | 自动刷新、关键词过滤、去广告、隐藏访客（`hooks.moments`），各项独立开关，默认关闭 |
| P1-4 | 自动评论 / 打招呼 | 好友动态自动评论、新好友自动问候（`hooks.autoComment`、`hooks.autoGreet`），默认关闭，需限频 |
| P1-5 | 多宿主 | 为 `HOST_PACKAGES` 中其余 App 提供适配器，每个宿主独立模块 |
| P1-6 | 群聊 | 群聊场景识别与群聊上下文；受 `scope.groupChat` 控制，默认关闭 |
| P1-7 | 微信版本管理 | 按微信版本维护类名/方法映射，版本配置与业务代码分离 |
| P1-8 | 保活 | 宿主进程被回收后恢复模块能力（遵循系统限制），可关闭 |
| P1-9 | 日志 | 本地环形日志 + 用户主动触发的诊断导出；默认不收集、不上传 |

> 实现状态（1.3.0 / M9）：P1-1 识图已接入（`VisionService` + 宿主侧图片路径，见第 12 节 M6 实现说明）；P1-2 ASR 已接入：M6 提供 `AsrService` 与 App 配置，M8 起微信路线 B 在 `[语音]` 占位符且 `asr` 已配置时经 `ChatViewFinder.lastVoicePath` → `AsrService.transcribe` 转写（其他宿主仍为视图链路）；P1-3 朋友圈工具：M7 视图级实现（`MomentsTools`：关键词过滤 / 去广告 / 监控联系人 / `autoRefresh`）+ M9 真实 hook（`WeChatMomentsHook`：自动进入 / 自动刷新 / 隐藏访客 / 禁止视频自动播放 / 自动评论；自动评论在部分宿主版本可能降级为视图级）；P1-4 自动打招呼已接入（`supportsAutoGreet && autoGreet && greetText`，每 talker 一次），M9 起自动评论接入微信朋友圈（`WeChatMomentsHook`）；P1-7 微信版本管理：M8 提供 `VersionManager`（4 个豌豆荚历史版本页链接，浏览器打开），M9 增 `VersionManager.install(context, url, onResult)`（OkHttp 下载到 `cacheDir/update.apk` → `PackageInstaller` 会话安装，失败且有 root 时 `pm install -r -d`）；P1-8 保活提供设置引导与 Magisk 保活模块（`magisk/echoreply_keepalive`）；P1-9 日志提供本地环形文件、手动复制与手动上传（`EchoLog.upload`，`UPLOAD_URL` 占位）。详见第 12 节 M6–M9 实现说明与路线图。

### 3.3 P2 —— 可选插件（默认不编入）

- 面向**其他 App** 的扩展以独立 Gradle 模块 / 独立仓库的插件形式提供；M8 新增的 `hook:extras` 模块已包含 5 个扩展（七猫 / 番茄 / 番茄畅听 / 盐言故事 / 多邻国）并由 `:app` 引入，其余扩展默认不编入主 APK。
- P2 不承诺 API 稳定性；插件同样必须通过 `scripts/provenance_check.py`。

---

## 4. 配置模型（`schema = 1`）

配置为 JSON 文本，顶层类型 `dev.echoreply.core.config.EchoConfig`。字段、类型与默认值如下。

### 4.1 顶层 `EchoConfig`

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `schema` | Int | `1` | 配置 schema 版本；宿主据此判断兼容性 |
| `updatedAt` | Long | `0` | 最后一次保存的 Unix 毫秒时间戳；每次 `EchoRepo.update` 刷新 |
| `model` | ModelConfig | 见 4.2 | 主对话模型（BYOK） |
| `vision` | VisionConfig | 见 4.3 | 识图模型（P1） |
| `asr` | AsrConfig | 见 4.4 | 语音转写模型（P1） |
| `reply` | ReplyConfig | 见 4.5 | 回复生成与生效范围 |
| `hooks` | HooksConfig | 见 4.6 | 防撤回、朋友圈、自动互动 |
| `privacy` | PrivacyConfig | 见 4.7 | 隐私开关 |

### 4.2 `ModelConfig`

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `presetId` | String | `"deepseek"` | 预设 id（见 11.1），仅用于 UI 回显 |
| `kind` | String | `"openai-compatible"` | 协议类型：`openai-compatible` / `anthropic` / `gemini` |
| `endpoint` | String | `"https://api.deepseek.com/v1/chat/completions"` | 模型接口完整地址（用户可改） |
| `key` | String | `""` | 用户自己的 API Key；为空视为“未配置” |
| `name` | String | `"deepseek-chat"` | 模型名 / 接入点 |
| `temperature` | Double | `0.7` | 采样温度（UI 范围 0.0–1.5） |
| `maxTokens` | Int | `700` | 最大输出 token 数 |
| `stream` | Boolean | `true` | 是否使用流式（SSE）请求 |

### 4.3 `VisionConfig`（P1）

| 字段 | 类型 | 默认值 |
| --- | --- | --- |
| `enabled` | Boolean | `false` |
| `endpoint` | String | `""` |
| `key` | String | `""` |
| `name` | String | `""` |

### 4.4 `AsrConfig`（P1）

| 字段 | 类型 | 默认值 |
| --- | --- | --- |
| `enabled` | Boolean | `false` |
| `endpoint` | String | `""` |
| `key` | String | `""` |
| `name` | String | `""` |

### 4.5 `ReplyConfig` 与 `ScopeConfig`

`ReplyConfig`：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `style` | String | `"concise"` | 语气 id（见 8.2） |
| `persona` | String | `""` | 用户人设；空表示“未设置” |
| `strategies` | List\<String\> | `["safe", "follow", "push"]` | 参与生成的策略 id 列表 |
| `candidates` | Int | `3` | 候选条数；组装时限制在 1–4 |
| `autoSend` | Boolean | `false` | 自动发送（直接替用户发出）；默认关闭 |
| `scope` | ScopeConfig | 见下 | 生效范围 |

`ScopeConfig`：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `privateChat` | Boolean | `true` | 私聊生效 |
| `groupChat` | Boolean | `false` | 群聊生效 |
| `official` | Boolean | `false` | 公众号 / 服务通知生效 |

### 4.6 `HooksConfig` 与 `MomentsConfig`

`HooksConfig`：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `antiRecall` | Boolean | `true` | 防撤回（撤回时保留原文显示） |
| `recallArchive` | Boolean | `true` | 撤回消息留档（写入 `recall.json`） |
| `moments` | MomentsConfig | 见下 | 朋友圈工具（P1） |
| `autoGreet` | Boolean | `false` | 自动打招呼（P1；M7 已接入，受 `HostSpec.supportsAutoGreet` 约束） |
| `greetText` | String | `""` | 自动打招呼文本（M7；为空时不触发） |
| `groupQa` | Boolean | `false` | 群答疑提示（M7；群聊生成时在 memory 追加群答疑提示） |
| `autoComment` | Boolean | `false` | 自动评论（P1；M9 起由 `WeChatMomentsHook` 对命中关键词 / 监控联系人的动态点击评论并填入文本；部分版本可能降级为视图级） |
| `autoAnswerCall` | Boolean | `false` | 自动接听来电（M8；`CallGuardReceiver` 监听 `PHONE_STATE`，需 `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS` 权限） |
| `autoHangupCall` | Boolean | `false` | 自动挂断来电（M8；Android 9+ 支持挂断） |
| `historySyncUrl` | String | `""` | 聊天记录同步地址（M9；`hook:common` 的 `HistorySync.maybeUpload` 把 `EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流；为空时不触发） |
| `quizEnabled` | Boolean | `false` | BYD 安全打卡答题开关（1.4.0；默认关闭，由设置页开关控制，`BydQuizExtraHook` 读取 `hooks.quizEnabled`） |

`MomentsConfig`：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `autoRefresh` | Boolean | `false` | 朋友圈自动刷新（M7 视图级：滚到顶部；M9 真实 hook：`ImproveSnsTimelineUI.onResume` 滚顶 / 触发刷新） |
| `keywordFilter` | List\<String\> | `[]` | 关键词过滤列表（M7 视图级：隐藏命中的 feed 行） |
| `hideAds` | Boolean | `false` | 去广告（M7 视图级：隐藏广告 feed 行） |
| `hideVisitor` | Boolean | `false` | 隐藏访客（M9 真实 hook：「谁看过我 / 访客」视图设为 `GONE`） |
| `monitorContacts` | List\<String\> | `[]` | 监控联系人（M7；命中时 toast 提醒；M9 自动评论同样命中该列表） |
| `autoEnter` | Boolean | `false` | 自动进入（M9 真实 hook：LauncherUI 点「发现」→「朋友圈」进入朋友圈页） |
| `disableVideoAutoplay` | Boolean | `false` | 禁止视频自动播放（M9 真实 hook：`OnlineVideoView` / `SnsOnlineVideoActivity`） |

### 4.7 `PrivacyConfig`

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `localOnly` | Boolean | `true` | 本地优先；项目不运营任何官方上传通道（云备份 / 日志上传均为用户自建服务器，默认未配置） |
| `logUpload` | Boolean | `false` | 日志上传；默认关闭，仅在用户主动触发 `EchoLog.upload` 时上传到占位 `UPLOAD_URL`（未替换前不生效） |

### 4.8 编解码规则（`ConfigCodec`）

- 序列化：`ignoreUnknownKeys = true`、`encodeDefaults = true`、`prettyPrint = true`。
- 解码：`null`、空白或非法 JSON 一律返回默认 `EchoConfig()`，不抛异常。
- 缺省字段按上表默认值补齐；未知字段忽略（向前兼容）。
- `schema` 只增不改语义；新增字段必须带默认值。
- 配置中的 Key 不得写入日志，不得随广播明文附带。

### 4.9 示例（默认配置）

```json
{
  "schema": 1,
  "updatedAt": 0,
  "model": {
    "presetId": "deepseek",
    "kind": "openai-compatible",
    "endpoint": "https://api.deepseek.com/v1/chat/completions",
    "key": "",
    "name": "deepseek-chat",
    "temperature": 0.7,
    "maxTokens": 700,
    "stream": true
  },
  "vision": { "enabled": false, "endpoint": "", "key": "", "name": "" },
  "asr": { "enabled": false, "endpoint": "", "key": "", "name": "" },
  "reply": {
    "style": "concise",
    "persona": "",
    "strategies": ["safe", "follow", "push"],
    "candidates": 3,
    "autoSend": false,
    "scope": { "privateChat": true, "groupChat": false, "official": false }
  },
  "hooks": {
    "antiRecall": true,
    "recallArchive": true,
    "moments": {
      "autoRefresh": false,
      "keywordFilter": [],
      "hideAds": false,
      "hideVisitor": false,
      "monitorContacts": [],
      "autoEnter": false,
      "disableVideoAutoplay": false
    },
    "autoGreet": false,
    "greetText": "",
    "groupQa": false,
    "autoComment": false,
    "autoAnswerCall": false,
    "autoHangupCall": false,
    "historySyncUrl": "",
    "quizEnabled": false
  },
  "privacy": { "localOnly": true, "logUpload": false }
}
```

---

## 5. 配置通道

### 5.1 ContentProvider（`dev.echoreply.config`）

- 组件：`dev.echoreply.app.EchoConfigProvider`，`authorities = "dev.echoreply.config"`，`exported = true`，**只读**，仅允许本应用与 `HOST_PACKAGES` 调用。
- `query(content://dev.echoreply.config/active)`：
  - 返回单行 `MatrixCursor`，列名 `config`，值为 `ConfigCodec.encode(config)` 的 JSON 字符串。
- `call("state")`：返回 `Bundle`，字段如下：

| 键 | 类型 | 含义 |
| --- | --- | --- |
| `configured` | Boolean | `model.key` 非空即为 `true` |
| `schema` | Int | 当前配置 schema（默认 1） |
| `app` | String | 固定为 `"echoreply"` |

  - 未知 method：返回 `Bundle`，含 `ok = false`。
- `getType` 返回 `vnd.android.cursor.item/vnd.echoreply.config`。
- `insert` / `update` / `delete` 均为无操作（返回 `null` / `0`）：配置只能由 EchoReply App 写入。

宿主读取示例（Kotlin）：

```kotlin
val uri = Uri.parse("content://dev.echoreply.config/active")
val json = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
    if (c.moveToFirst()) c.getString(0) else null
}
val configured = context.contentResolver
    .call(Uri.parse("content://dev.echoreply.config"), "state", null, null)
    ?.getBoolean("configured") ?: false
```

### 5.2 变更广播

- Action：`dev.echoreply.action.CONFIG_CHANGED`。
- 触发：App 保存配置（`EchoRepo`）后发送（1.0.0 / M6 已落地；此前仅定义常量）。
- 宿主收到广播后重新 `query(active)` 刷新内存配置；未注册广播的宿主应在每次进入会话时读取一次。
- 广播**不携带**配置正文，避免 API Key 在广播中明文扩散。

### 5.3 宿主兜底缓存文件

- 文件名：`echoreply-config.json`（`ConfigKeys.CACHE_FILE`），内容与 `active` 返回的 JSON 完全一致。
- 模块侧：每次保存时写入模块的 `getExternalFilesDir(null)`；不可用时写 `filesDir`。
- 宿主侧：可把最近一次读取到的 JSON 缓存在宿主自己的 `filesDir/echoreply-config.json`；Provider 暂时不可用（如宿主进程启动早期）时读取。
- 宿主读取优先级：`query(active)` → 缓存文件 → 默认 `EchoConfig()`。

### 5.4 兼容与安全

- `schema != 1` 时：宿主应拒绝应用该配置并提示用户升级，不得崩溃。
- Provider 已按调用方 UID 的包名校验：仅本应用与 `HOST_PACKAGES` 可读，其他应用 `query` 返回空游标、`call` 返回 `ok=false`。
- 配置包含用户自己的 API Key：只允许本机读取，不写日志、不随广播发送。

---

## 6. 宿主适配器接口（`HostAdapter`）

包名：`dev.echoreply.hook.api`。

### 6.1 数据模型

`ChatMessage`：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `conversationId` | String | — | 会话 id（好友/群/公众号） |
| `senderId` | String | — | 发送者 id |
| `text` | String | — | 消息文本（图片/语音在 P1 转为文本） |
| `isGroup` | Boolean | `false` | 是否群聊 |
| `isOfficial` | Boolean | `false` | 是否公众号/服务通知 |
| `timestamp` | Long | `0` | 消息时间戳（毫秒） |

`ChatContext`：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `conversationId` | String | — | 当前会话 id |
| `isGroup` | Boolean | `false` | 是否群聊 |
| `isOfficial` | Boolean | `false` | 是否公众号/服务通知 |
| `displayName` | String | `""` | 会话显示名 |
| `lastIncoming` | ChatMessage? | `null` | 对方最后一条消息；无则 `null` |

### 6.2 接口定义

```kotlin
interface HostAdapter {
    val packageName: String
    val displayName: String

    fun install(classLoader: ClassLoader)

    fun chatContext(activity: Activity): ChatContext?

    fun fillInput(activity: Activity, text: String): Boolean

    fun sendMessage(activity: Activity, text: String): Boolean

    fun showReplyUi(activity: Activity, msg: ChatMessage)
}
```

### 6.3 方法契约

| 方法 | 契约 |
| --- | --- |
| `install` | 在 `EchoEntry.handleLoadPackage` 中对匹配宿主调用一次；只注册 hook，不做网络请求；异常由入口捕获并记录日志 |
| `chatContext` | 当前页面不是聊天页或无法识别时返回 `null`；识别成功时返回 `ChatContext`，`lastIncoming` 为对方最后一条消息 |
| `fillInput` | 把文本写入宿主输入框但**不发送**；成功返回 `true` |
| `sendMessage` | 发送文本（必要时先填入）；成功返回 `true` |
| `showReplyUi` | 在宿主界面上展示回复卡片（策略标签 + 候选 + 复制 / 填入 / 发送）；不得抛异常；同一会话只保留一个卡片 |

### 6.4 分发规则（`EchoEntry`）

- `app/src/main/assets/xposed_init` 的内容为 `dev.echoreply.app.EchoEntry`。
- `EchoEntry` 实现 `IXposedHookLoadPackage`，在 `handleLoadPackage` 中先对扩展包调用 `ExtraHooks.forPackage(packageName)`（M8，`hook:extras`，命中即安装并返回），再按 `lpparam.packageName` 分发 9 个聊天宿主：
  - `com.tencent.mm` → `WeChatAdapter`（`hook:wechat` 薄适配器）
  - `com.tencent.mobileqq` → `QQAdapter`
  - `com.tencent.wework` → `WeWorkAdapter`
  - `com.immomo.momo` → `MomoAdapter`
  - `com.ss.android.ugc.aweme` → `DouyinAdapter`
  - `com.ss.android.ugc.aweme.lite` → `DouyinLiteAdapter`（M7，抖音极速版）
  - `cn.soulapp.android` → `SoulAdapter`
  - `com.xingin.xhs` → `XhsAdapter`
  - `com.p1.mobile.putong` → `TantanAdapter`
  - 其余包名返回。
- 扩展 App（M8，`hook:extras`）：`com.kmxs.reader` / `com.dragon.read` / `com.xs.fm` / `com.zhihu.vip.android` / `com.duolingo` → `ExtraHooks.forPackage` 返回对应 `ExtraHook` 并优先分发。
- 扩展 App（M9，`hook:extras`）：新增 `BydQuizExtraHook`（按原版包名与机制）、`HongguoTaskExtraHook`（`com.phoenix.read`）、`TomatoTaskExtraHook`（`com.dragon.read`），统一在 `ExtraHooks.all` 注册，全部最佳努力 + `runCatching`（失败只记日志，不影响宿主）。
- `install` 用 `runCatching` 包裹；失败时调用 `XposedBridge.log("[EchoReply] adapter install failed: ...")`，不得让宿主崩溃。
- 不在 `HOST_PACKAGES` 内（无对应适配器）的包名直接返回。

---

## 7. 提示词策略与输出约定

### 7.1 策略（`Strategy`）

| id | 中文标签 | 含义 | 提示词说明 |
| --- | --- | --- | --- |
| `safe` | 稳妥 | 顺着接住、不出错 | 顺着对方最后一句接住，不冒进、不承诺、不出错。 |
| `follow` | 接住 | 回应情绪或信息，延续对话 | 回应对方的情绪或信息，让对话自然延续。 |
| `push` | 推进 | 往前带一小步 | 往前带一小步：抛一个具体问题或提议，并给对方留退路。 |
| `stop` | 收手 | 主动收尾 | 主动收尾，把空间还给对方，不追问、不加戏。 |

- `Strategy.from(token)`：同时匹配 `id` 与中文 `label`；未知值回退 `safe`。

### 7.2 语气（`StylePresets`）

| id | 标签 | 指令 |
| --- | --- | --- |
| `concise` | 简洁 | 短句为主，不超过 25 字，像平时微信随手打字。 |
| `warm` | 温和 | 语气友好、有温度，先照顾对方感受。 |
| `humor` | 轻松幽默 | 可以带一点玩笑和调侃，但不冒犯。 |
| `formal` | 得体正式 | 用词克制、礼貌，适合工作或不太熟的人。 |
| `flirty` | 暧昧撩人 | 轻轻试探、留一点想象空间，不油腻。 |
| `direct` | 干脆直接 | 不绕弯子，一句话把意思说清楚。 |

- `StylePresets.byId(id)` 未命中时回退第一项 `concise`。

### 7.3 输入（`ReplyInput`）

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `incoming` | String | 必填 | 对方刚刚发来的话 |
| `scene` | String | `"private"` | `private` / `group` / `official` |
| `persona` | String | `""` | 用户人设 |
| `style` | String | `"concise"` | 语气 id |
| `strategies` | List\<Strategy\> | `[safe, follow, push]` | 候选策略 |
| `memory` | List\<String\> | `[]` | 关于对方的记忆（最多取 20 条） |
| `styleSamples` | List\<String\> | `[]` | 用户表达样本（最多取 10 条） |
| `history` | List\<Pair\<String,String\>\> | `[]` | 最近对话 `(role, text)`（最多取 10 条） |
| `candidateCount` | Int | `3` | 候选条数，组装时限制在 1–4 |

### 7.4 提示词组装（`PromptBuilder.build`）

输出 `PromptPair(system, user)`。策略先做 `distinct()` 再 `take(candidateCount.coerceIn(1, 4))`，记为 N。

**system** 依次包含：

1. 角色说明：帮用户写聊天回复，只根据对方发来的话写出可以直接发出去的回复。
2. `【语气】<标签>：<指令>`
3. `【人设】<persona>`（为空时输出“未设置”）
4. `【场景】`：`group` → 群聊；`official` → 公众号/服务通知；其余 → 私聊
5. `【可选策略】`：列出全部 4 个策略及说明（与当前选择无关，固定全量）
6. `【要求】`：
   1. 每条回复都要像真人随手打的：不解释、不加引号、不堆 emoji。
   2. 对方在生气、难过或明确划界时，优先用 safe 或 stop。
   3. 只输出 JSON，格式：`{"candidates":[{"strategy":"safe","text":"..."}]}`；共 N 条，策略不重复，每条不超过 60 字。

**user** 依次包含：

1. `【对方刚刚说】` + `incoming`
2. `【最近对话】` + `history` 最近 10 条（有则输出）
3. `【关于对方的记忆】` + `memory` 最近 20 条（有则输出）
4. `【用户平时说话的样子（示例）】` + `styleSamples` 最近 10 条（有则输出）
5. 结尾：`请给出 N 条回复，策略依次为：<策略 id 用“、”连接>。`

### 7.5 模型输出 JSON 约定

```json
{
  "candidates": [
    { "strategy": "safe", "text": "..." },
    { "strategy": "follow", "text": "..." },
    { "strategy": "push", "text": "..." }
  ]
}
```

- `strategy`：策略 id；`text`：可直接发送的回复文本。
- 条数等于请求的策略数 N，策略不重复，每条不超过 60 字。

### 7.6 `ResponseParser.parse(raw, fallback, max)` 解析规则

1. `limit = max.coerceIn(1, 8)`；`fallback` 为空时默认 `[safe, follow, push]`。
2. **JSON 优先**：
   - 截取 `raw` 中第一个 `{` 到最后一个 `}` 之间的内容；
   - 宽松解析 `{ candidates: [{ strategy, text }] }`（`ignoreUnknownKeys = true`、`isLenient = true`）；
   - 丢弃 `text` 为空白的候选；`strategy` 经 `Strategy.from` 归一化；
   - 若得到至少一条，取前 `limit` 条返回。
3. **按行回退**（JSON 不可用或为空时）：
   - 逐行处理，先去掉首尾空白；
   - 去掉列表/序号前缀：可选 `-`/`*`/`•`，数字 + `.`/`、`/`)`/`）`；
   - 跳过空行与以 `{` 或 `}` 开头的行；
   - 匹配 `^\[(稳妥|接住|推进|收手|safe|follow|push|stop)]\s*(.+)$` 时，取标签对应策略与文本；
   - 否则按 `fallback` 顺序循环分配策略（第 i 条使用 `fallback[i % fallback.size]`）；
   - 收集到 `limit` 条即停止。
4. 结果为空时返回空列表；调用方提示“模型返回为空”并保留原始响应摘要（≤120 字）。

---

## 8. 回复流程与模式

### 8.1 端到端流程

1. 宿主进入聊天页 → 适配器 `chatContext` 返回会话与最后一条对方消息。
2. 检查生效范围：`reply.scope` 中对应场景（`privateChat` / `groupChat` / `official`）必须为 `true`，否则不触发。
3. 组装 `ReplyInput`：人设、语气、策略、候选条数来自 `reply`；`memory`、`styleSamples`、`history` 来自本地存储（`core:data`）。
4. `PromptBuilder.build` → 组装 `LlmRequest`（`model`、`temperature`、`maxTokens`、`stream` 来自 `model` 配置）。
5. `LlmClientFactory.create(model)` → `chat` 或 `chatStream`。
6. `ResponseParser.parse` → 候选列表。
7. `showReplyUi` 展示回复卡片；用户选择候选。

### 8.2 三种模式

| 模式 | 触发 | 行为 |
| --- | --- | --- |
| 手动 | 用户点击“生成”/卡片按钮 | 生成候选并展示，不自动填入、不发送 |
| 半自动 | 生成完成后 | 展示候选卡片；用户点“填入”只调用 `fillInput`，由用户自己点发送 |
| 自动 | `reply.autoSend = true` | 生成后自动 `fillInput` + `sendMessage`；默认关闭；受生效范围约束；发送失败回退为半自动 |

### 8.3 回复卡片

- 显示：场景标签、对方最后一条消息摘要、候选列表（每条：策略标签 + 文本 + 复制 / 填入 / 发送）。
- 交互：复制 → 系统剪贴板；填入 → `fillInput`；发送 → `sendMessage`（M4：手动发送成功后记录表达样本）；记入记忆（M4）→ 把对方最后一条消息写入当前联系人的长期记忆（`store.addMemory(talker, incoming)`）。
- 候选数量 = `reply.candidates`（1–4）。
- 卡片不阻塞宿主原有输入与返回操作；同一会话只保留一个卡片。

### 8.4 App 内“试一句”

- 输入“对方刚刚说”，使用当前 `model` 与 `reply` 配置走同一生成链路（不依赖宿主）。
- `model.key` 或 `model.endpoint` 为空时提示先到“模型”页配置。
- 结果以卡片展示策略标签与文本，支持复制；空结果显示模型返回为空。

---

## 9. 本地数据

### 9.1 配置存储

- SharedPreferences：`echoreply_prefs`，键 `config_json`，值为 `EchoConfig` JSON。
- 内存态：`EchoRepo.config: StateFlow<EchoConfig>`；`update` 同步刷新并刷新 `updatedAt`。
- 缓存文件：`echoreply-config.json`（见 5.3）。

### 9.2 业务数据（`core:data`，M1 为 JSON 文件）

目录：`filesDir/echoreply/`

| 文件 | 类型 | 字段 | 上限（保留最新） |
| --- | --- | --- | --- |
| `memory.json` | `List<MemoryFact>` | `contactId`, `text`, `updatedAt` | 500 条 |
| `style.json` | `List<StyleSample>` | `text`（≤200 字）, `at` | 300 条 |
| `recall.json` | `List<RecallRecord>` | `contactId`, `sender`, `text`, `at` | 500 条 |
| `history.json` | `List<ReplyRecord>` | `contactId`, `incoming`, `candidates`, `at` | 200 条 |
| `usage.json` | 每日用量（M6，`EchoStore.addUsage()` / `usageToday()`） | 按日累计；`usageToday()` 返回今日用量 | 保留 30 天 |

- 读写异常静默降级为空列表/忽略写入，不得导致宿主崩溃。
- M4 起宿主进程（`hook:common` 的通用链路与各宿主适配器）通过 `EchoStore` 直接读写上述文件：生成前读取当前联系人的记忆与表达样本，生成成功写回复历史，手动发送成功写表达样本，防撤回命中写撤回留档，卡片「记入记忆」写记忆。
- 后续版本可平滑迁移到 Room，字段语义不变。

### 9.3 配置导出 / 导入与日志（M6 / M7，App 侧）

- 配置导出 / 导入：`EchoRepo.exportJson()` 输出当前配置 JSON，`EchoRepo.importJson()` 解析并落盘（非法 JSON 不覆盖当前配置）；设置页「数据与工具」通过剪贴板 + `AlertDialog` 提供。
- 日志：`EchoLog` 写入 `filesDir/echoreply-log.txt`；超过 200KB 时截断后保留 100KB；`EchoLog.read()` / `EchoLog.clear()` 供设置页查看 / 清空，可复制到剪贴板；日志只写本机文件。
- 日志上传（M7）：`EchoLog.upload()` 由设置页「日志上传」手动触发，上传目标为占位常量 `UPLOAD_URL`（未替换前不生效）；上传与否受 `privacy.logUpload` 约束，不自动上传。
- 用量：`EchoStore.addUsage()` 累加用量，`EchoStore.usageToday()` 供设置页「今日用量」展示；`usage.json` 保留 30 天。

### 9.4 云备份与 relay 接口（M7）

- **App 侧**：`CloudSync.backup()` / `CloudSync.restore()` 通过用户自行配置的备份服务器地址（SharedPreferences `backup_url`）执行配置备份 / 恢复（备份内容为配置 JSON）：
  - 备份：`PUT <url>/backup/echoreply`
  - 恢复：`GET <url>/backup/echoreply`
- **relay 侧**（可选自建 `relay/`，零依赖 Node）：
  - `PUT /backup/{id}`：写入备份，存储目录 `BACKUP_DIR`；`id` 必须匹配 `[A-Za-z0-9_-]{1,64}`，不合法返回 400。
  - `GET /backup/{id}`：读取备份，不存在返回 404。
  - `POST /log`：日志追加到 `LOG_DIR` 下的按天文件（`relay-YYYY-MM-DD.log`）。
  - `relay/test.mjs` 覆盖以上接口。
- 云备份只备份 / 恢复配置 JSON，**不做聊天记录云同步**；项目不运营任何官方云端服务。

### 9.5 聊天记录同步与远程协助接口（M9）

- **聊天记录同步（`hook:common` 的 `HistorySync`）**：`HooksConfig.historySyncUrl` 非空时，`HistorySync.maybeUpload` 把 `EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流；由 `ChatAutoReplyWatcher.onTick` 末尾调用。仅同步本机 `EchoStore` 的回复历史 / 撤回留档，**不含宿主原生聊天数据库**；设置页「聊天记录同步地址」对应此字段。
- **远程协助 / 屏幕共享（App + `relay`）**：
  - App 侧：`ScreenShareService`（`MediaProjection` + `ImageReader`，每 1.5s 取帧 → JPEG → `PUT ${assist_url}/assist/frame`，前台服务；权限 `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION`）；`AssistAccessibilityService` 轮询 `/assist/cmd` 并执行 `back` / `home` / `tap` / `text`（`dispatchGesture` / `performGlobalAction` / `ACTION_SET_TEXT`）；设置页「远程协助」区提供 `assist_url` 输入、开启屏幕共享与无障碍设置。
  - `relay` 侧：`PUT /assist/frame` / `GET /assist/frame`（屏幕帧）、`POST /assist/cmd` / `GET /assist/cmd?since=`（命令写入与增量拉取）、`PUT /history/{id}` / `GET /history/{id}`（聊天记录同步）。
  - 依赖用户自建 relay；仅提供无障碍命令 + 屏幕帧，**无音频**。
- 以上能力默认未配置地址（`historySyncUrl` 默认 `""`，`assist_url` 需用户在设置页填写），未配置时不产生网络请求；项目不运营任何相关服务。

---

## 10. 模型接口

### 10.1 预设（`ProviderPresets`）

| id | 名称 | kind | endpoint | 默认模型 |
| --- | --- | --- | --- | --- |
| `deepseek` | DeepSeek | openai-compatible | `https://api.deepseek.com/v1/chat/completions` | `deepseek-chat` |
| `qwen` | 通义千问 | openai-compatible | `https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions` | `qwen-plus` |
| `kimi` | Kimi | openai-compatible | `https://api.moonshot.cn/v1/chat/completions` | `moonshot-v1-8k` |
| `openai` | OpenAI | openai-compatible | `https://api.openai.com/v1/chat/completions` | `gpt-4o-mini` |
| `claude` | Claude | anthropic | `https://api.anthropic.com/v1/messages` | `claude-sonnet-4-20250514` |
| `gemini` | Gemini | gemini | `https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent` | `gemini-2.0-flash` |
| `zhipu` | 智谱 GLM | openai-compatible | `https://open.bigmodel.cn/api/paas/v4/chat/completions` | `glm-4-flash` |
| `siliconflow` | 硅基流动 | openai-compatible | `https://api.siliconflow.cn/v1/chat/completions` | `Qwen/Qwen2.5-7B-Instruct` |
| `ark` | 火山方舟 | openai-compatible | `https://ark.cn-beijing.volces.com/api/v3/chat/completions` | `ep-xxxx` |
| `qianfan` | 百度千帆 | openai-compatible | `https://qianfan.baidubce.com/v2/chat/completions` | `ernie-4.0-8k` |
| `hunyuan` | 腾讯混元 | openai-compatible | `https://api.hunyuan.cloud.tencent.com/v1/chat/completions` | `hunyuan-turbos-latest` |
| `minimax` | MiniMax | openai-compatible | `https://api.minimaxi.com/v1/text/chatcompletion_v2` | `MiniMax-Text-01` |
| `openrouter` | OpenRouter | openai-compatible | `https://openrouter.ai/api/v1/chat/completions` | `openai/gpt-4o-mini` |
| `custom` | 自定义 / 本地代理 | openai-compatible | `http://127.0.0.1:3000/v1/chat/completions` | `""` |

- 全部为公开官方地址或本机地址，不含任何第三方中转。
- `ProviderPresets.byId(id)` 未命中时回退最后一项 `custom`。

### 10.2 客户端契约（`LlmClient`）

- `chat(req: LlmRequest): LlmResponse`：一次性返回完整文本与原始响应。
- `chatStream(req: LlmRequest, onDelta: (String) -> Unit): LlmResponse`：每收到一段增量回调一次 `onDelta`，返回完整文本。
- `LlmRequest(model, messages, temperature = 0.7, maxTokens = 700, stream = false)`；`LlmMessage(role, content)`；`LlmResponse(text, raw = "")`。
- 工厂：`anthropic` → `AnthropicClient`；`gemini` → `GeminiClient`；其余（含 `openai-compatible`）→ `OpenAiCompatClient`。
- 默认超时：连接 15s、读取 90s、写入 30s。
- 非 2xx 或空响应抛 `LlmException`（携带 HTTP 状态码与响应摘要 ≤300 字）。

### 10.3 各协议要点

**OpenAI 兼容（`OpenAiCompatClient`）**

- 请求：`POST <endpoint>`，头 `Authorization: Bearer <key>`；body `{model, temperature, max_tokens, stream, messages:[{role, content}]}`。
- 非流式响应：取 `choices[0].message.content`。
- 流式：`Accept: text/event-stream`；逐行读取 `data:` 负载，取 `choices[0].delta.content`，遇 `data: [DONE]` 结束。

**Anthropic（`AnthropicClient`）**

- 请求：`POST <endpoint>`，头 `x-api-key: <key>`、`anthropic-version: 2023-06-01`、`content-type: application/json`。
- system 消息合并为顶层 `system` 字段；对话消息 role 仅 `user` / `assistant`；body 含 `model`、`max_tokens`、`temperature`、`stream`。
- 非流式响应：取 `content[0].text`。
- 流式：逐行读取 `data:` 负载，取 `delta.text`。

**Gemini（`GeminiClient`）**

- URL：将 endpoint 中的 `{model}` 替换为模型名；若 URL 尚无 `key=` 则追加 `key=<key>` 查询参数。
- body：system 消息 → `systemInstruction.parts[].text`；对话消息 → `contents[].parts[].text`，role 为 `user` / `model`；`generationConfig.temperature` 与 `maxOutputTokens`。
- 响应：取 `candidates[0].content.parts[0].text`。
- 流式：由一次性请求模拟（回调一次全文）。

---

## 11. 隐私

1. 所有配置、记忆、表达样本、撤回留档与历史只保存在本机 App 私有目录 / SharedPreferences。
2. 聊天内容仅在生成回复时发送给**用户自己配置的模型接口**（`model.endpoint`；P1 的 `vision` / `asr` 同理）；不经过任何 EchoReply 服务器（项目没有服务器）。
3. API Key 只保存在本机 SharedPreferences（M1 为明文），不写入日志、不随广播发送、不上传。
4. 不收集遥测、统计、崩溃上报、设备标识；不集成广告或分析 SDK。
5. 日志默认不收集、不上传（`privacy.logUpload = false`）；日志导出 / 复制由用户主动触发且只写本机文件；日志上传（`EchoLog.upload`）仅在用户主动触发时发往占位 `UPLOAD_URL`（未配置则不发生）。
6. `privacy.localOnly` 默认 `true`；项目不运营任何官方服务器或云端中转。云备份（`CloudSync`）与日志上传都是可选的用户自建能力：备份服务器地址由用户填写（prefs `backup_url`），`UPLOAD_URL` 为占位常量，未配置时不产生任何网络请求。M9 的聊天记录同步（`hooks.historySyncUrl`）与远程协助 / 屏幕共享（prefs `assist_url`：屏幕帧 + 无障碍命令）同样只发往用户自行填写的 relay，默认未配置。
7. 卸载 App 或“清除数据”即删除全部本地数据。

---

## 12. 里程碑 M0–M9

| 里程碑 | 主题 | 交付物 | 完成判定 |
| --- | --- | --- | --- |
| M0 | 项目基线与 clean-room 规范 | 多模块 Gradle 骨架、`SPEC.md`、`docs/ARCHITECTURE.md`、`README.md`、`PRIVACY.md`、`LICENSE`、CI、`scripts/provenance_check.py` | CI 通过；来源自检 `[OK]` |
| M1 | 配置与模型闭环（已完成） | `core:config` / `core:prompt` / `core:llm` / `core:data`；App 三页签（试一句 / 模型 / 设置）；`EchoConfigProvider`；缓存文件；预设与连接测试；可选自建转发 `relay/`；基础单元测试 | 可填写 BYOK 并生成候选；配置可被 Provider 读取；单测通过 |
| M2 | 模型层与工程质量 | 模型层完善（超时 / 重试 / 取消 / 用量统计）、配置导入导出、配置变更广播、Provider 调用方校验、schema 迁移框架、更新检查、单元测试补齐 | 广播触发宿主刷新；单测覆盖编解码与解析 |
| M3 | 微信适配器（已完成） | 聊天页识别、消息读取、回复卡片、填入 / 发送 | 微信私聊内可生成并发送回复 |
| M4 | 自动回复与个性化（已完成） | 自动回复（半自动 / 自动）、长期记忆、风格学习（学我说话）、防撤回留档、历史；`AutoReplyWatcher` / `AutoReplyGate` / `RecallDiff`；`hook:wechat` 单元测试 | 记忆 / 样本注入提示词；撤回内容入库；单测通过 |
| M5 | 其余宿主适配器（已完成） | `hook:common` 通用视图型宿主适配框架；`hook:wechat` 薄适配器；`hook:hosts` 7 个适配器（QQ / 企业微信 / 陌陌 / 抖音 / Soul / 小红书 / 探探）；`EchoEntry` 分发 8 宿主；群聊 | 8 个宿主均已接入；群聊受 `scope.groupChat` 控制 |
| M6 | 多模态与体验（已完成） | 识图、ASR、App「数据与工具」（配置导出导入 / 今日用量 / 日志 / 检查更新 / 保活与权限 / 支持平台）、宿主侧图片识别；朋友圈工具、自动评论 / 打招呼、微信版本管理未包含（见下方 M6 实现说明与路线图） | 各功能独立开关且默认关闭；日志可由用户主动导出 |
| M7 | 扩展工具与云备份（已完成，1.1.0） | 配置扩展（`monitorContacts` / `autoEnter` / `disableVideoAutoplay` / `greetText` / `groupQa` / `supportsAutoGreet`）；`hook:common` 补齐（`SentTracker` / `MomentsTools` / `RecallNoticeHook` / 自动打招呼 / 群答疑 / 手动打字风格采集）；`hook:hosts` 新增抖音极速版（9 宿主）；App「自动互动」「朋友圈工具」「平台版本」「日志上传」「云备份」（`CloudSync` / `EchoLog.upload`）；`relay` 备份与日志接口；Magisk 三模块（`magisk/` + `scripts/make_magisk_modules.py`）；`core:engine` 的 `QuizMatcher` + `QuizMatcherTest`；无障碍骨架 `AssistAccessibilityService` | 版本 `1.1.0`（`versionCode = 6`）；单测与来源自检通过；未包含项见 M7 实现说明的路线图 |
| M8 | 补齐版：路线 B / 语音 ASR / 扩展 App / 电话处理 / 微信版本 / 答题库（已完成，1.2.0） | 路线 B 微信结构化消息读取（`WeChatStorageHook`）与语音 ASR（`ChatText.Row.voicePath`、`ChatViewFinder.structuredProvider` / `structuredVoicePath` / `lastVoicePath`、`ChatReplyController` `[语音]` → `AsrService.transcribe`）；回复卡片「换一版」（`regenerate` / `onRegenerate`）与顶部 `showBar` 细条；`hook:extras`（`ExtraHook` / `ExtraHooks.forPackage` + 5 个扩展）；`HooksConfig.autoAnswerCall` / `autoHangupCall` 与 `CallGuardReceiver`；`VersionManager`（4 个豌豆荚历史版本页链接）；`QuizBank` + `assets/quiz_bank.json`；设置页「电话处理」「微信版本」「答题库」；`xposed_scope` 加入 5 个扩展包名 | 版本 `1.2.0`（`versionCode = 7`）；单测与来源自检通过；未包含项见 M8 实现说明的路线图 |
| M9 | 真实 hook 与远程协助（已完成，1.3.0） | 微信朋友圈真实 hook（`WeChatMomentsHook`：自动进入 / 自动刷新 / 隐藏访客 / 禁止视频自动播放 / 自动评论，由 `WeChatAdapter.install` 调用）；`hook:extras` 新增 `BydQuizExtraHook` / `HongguoTaskExtraHook` / `TomatoTaskExtraHook`（`ExtraHooks.all` 注册，最佳努力 + `runCatching`）；远程协助 / 屏幕共享（relay `PUT/GET /assist/frame`、`POST/GET /assist/cmd?since=`、`PUT/GET /history/{id}`；App `ScreenShareService` + `AssistAccessibilityService` 命令执行 + 设置页「远程协助」+ Manifest 权限 / service 声明）；聊天记录云同步（`HooksConfig.historySyncUrl` + `HistorySync.maybeUpload`，60 秒节流）；微信版本一键安装（`VersionManager.install` + `REQUEST_INSTALL_PACKAGES` + 「下载并安装」按钮） | 版本 `1.3.0`（`versionCode = 8`）；单测与来源自检通过；未包含项见 M9 实现说明的路线图 |

> **M3 实现说明（0.2.0）**：微信适配器位于 `hook:wechat`，数据流为 `ChatPageHooks`（hook `Activity.onResume` / `onPause` 识别聊天页，`Intent` 读取 talker）→ `WeChatPage`（聊天页状态）→ `ViewFinder`（EditText / 发送按钮 / 聊天列表视图遍历、消息行提取）→ `MessageExtractor`（噪声过滤 + 取最后一条 incoming）→ `WeChatReplyController`（后台线程读配置 → `ReplyEngine` → 主线程弹卡片）→ `ReplyOverlay`（悬浮球 + 回复卡片：复制 / 填入 / 发送）；`WeChatAdapter` 完整实现 `chatContext` / `fillInput` / `sendMessage` / `showReplyUi`，`WeChatTargets` 负责聊天页类名、群聊 / 公众号、发送按钮判定。回复生成走共享的 `core:engine` 的 `ReplyEngine`，宿主配置读取走 `hook:api` 的 `ConfigReader`（Provider 优先 → 宿主 external files 缓存 → 内存缓存 20 秒）。`hook:qq` 的 `QQAdapter` 为 M5 占位骨架。

> **M4 实现说明（0.3.0）**：M4 在 `hook:wechat` 与 `core:data` 上完成长期记忆、风格学习、回复历史、自动回复与防撤回留档。
> - **长期记忆**：宿主进程直接使用 `EchoStore`（`core:data`）读写 `memory.json`；`WeChatReplyController` 生成时把 `store.memories(talker).map { it.text }` 与 `store.styleSamples().map { it.text }` 传入 `ReplyEngine.generate(...)`；回复卡片新增「记入记忆」按钮（`ReplyOverlay.showCard(..., onRemember = ...)`），点击后 `store.addMemory(talker, incoming)`。
> - **风格学习**：用户通过卡片「发送」或 `WeChatAdapter.sendMessage` 成功发送后调用 `store.addStyleSample(text)` 记录样本；自动发送不记录样本。
> - **回复历史**：每次生成成功调用 `store.addReplyRecord(ReplyRecord(talker, incoming, candidates.map { it.text }, now))`。
> - **自动回复**：`AutoReplyWatcher`（`hook:wechat`）在聊天页 `onResume` 启动、`onPause` 停止（`start` / `stop`），每 2500ms 在主线程轮询 `ViewFinder.collectRows` + `MessageExtractor.pickLastIncoming`；`AutoReplyGate`（纯 Kotlin，`shouldReply` / `markHandled` / `markSent` / `reset`）负责去重：同一条不重复、已发文本不触发、默认 3000ms 冷却。`cfg.reply.autoSend = true` 时 `WeChatReplyController.requestReply(..., auto = true, onAutoSent = ...)` 生成后回主线程直接 `ViewFinder.send` 首条候选，并在 `onAutoSent` 回调里 `gate.markSent`。
> - **防撤回留档**：`AutoReplyWatcher.onTick` 维护 `prevIncoming` 快照；`RecallDiff.recalled(prevIncoming, rows)`（纯 Kotlin）仅当出现含「撤回」的系统提示行且当前 incoming 非空时，返回上一快照里消失的 incoming 文本；`hooks.antiRecall` 或 `hooks.recallArchive` 开启时，命中后 `EchoStore.addRecall(RecallRecord(talker, "other", text, now))`（多条以换行合并）并 toast「对方撤回了一条消息（已留档）」。
> - **单元测试**：新增 `AutoReplyGateTest`、`RecallDiffTest`（`hook:wechat` 单元测试）。

> **M5 实现说明（0.4.0）**：M5 抽出通用视图型宿主适配框架 `hook:common`，把宿主差异收敛为 `HostSpec` 配置，并接入 8 个宿主。
> - **`hook:common`**：`HostSpec`（`packageName` / `displayName` / `chatActivities` / `chatActivityContains` / `chatFragments` / `talkerKeys` / `sendLabels` / `groupSuffix` / `officialPrefix`）；`ChatText`（噪声过滤 / `cleanText` / `pickLastIncoming`，替代原 `MessageExtractor`）；`ChatPageState` 与 `ChatPageHooks`（泛化 `Activity.onResume` / `onPause` 识别聊天页 + talker 解析 + scope + 悬浮球 + watcher 启停）；`ChatViewFinder`、`ChatOverlay`、`ChatReplyController`、`ChatAutoReplyWatcher`、`AutoReplyGate`、`RecallDiff`；抽象基类 `ViewHostAdapter`（实现 `HostAdapter`）。
> - **`hook:wechat`**：重构为薄适配器，只保留 `WeChatTargets.kt`（`WeChatSpec`）与 `WeChatAdapter.kt`（`class WeChatAdapter : ViewHostAdapter(WeChatSpec.spec)`）；旧运行时文件与测试已删除。
> - **`hook:hosts`**：新增 7 个适配器 `QQAdapter`、`WeWorkAdapter`、`MomoAdapter`、`DouyinAdapter`、`SoulAdapter`、`XhsAdapter`、`TantanAdapter`（各自 `XxxSpec`）；删除 `hook:qq` 模块（QQ 完整适配器移入 `hook:hosts`）。
> - **分发**：`EchoEntry` 分发 8 个宿主（微信 + QQ / 企业微信 / 陌陌 / 抖音 / Soul / 小红书 / 探探）。
> - **单元测试**：`ChatTextTest`（16）、`AutoReplyGateTest`（11）、`RecallDiffTest`（12）从 `hook:wechat` 迁到 `hook:common`；`WeChatTargetsTest`（11）留在 `hook:wechat`；CI 测试命令加入 `:hook:common:testDebugUnitTest`。

> **M6 实现说明（1.0.0）**：M6 在 `core:llm` / `core:engine` 接入多模态，在 App 补齐「数据与工具」，并在 `hook:common` 接入宿主侧图片识别。
> - **多模态客户端（`core:llm`）**：`VisionClient` / `VisionClientFactory` 支持三种视觉协议 —— OpenAI 兼容 `image_url`、Anthropic `image` block、Gemini `inline_data`，按 endpoint 自动识别；`AsrClient` / `AsrClientFactory` 走 OpenAI 兼容 multipart `/audio/transcriptions`。
> - **多模态服务（`core:engine`）**：`VisionService.describe(config, imageBase64, mime, prompt)` 与 `AsrService.transcribe(config, audio, filename, mime)`；`MultimodalTest` 用 JDK `HttpServer` mock 上游，覆盖三种视觉协议 + ASR + 未配置报错。
> - **App（M6）**：`ModelScreen` 增加「视觉识别」「语音识别」配置段（`enabled` / `endpoint` / `key` / `name`）；`SettingsScreen` 增加「数据与工具」—— 配置导出 / 导入（剪贴板 + `AlertDialog`）、今日用量（`EchoStore.usageToday()`）、日志（`EchoLog.read` / `EchoLog.clear`，可复制到剪贴板）、检查更新（`UpdateChecker`，GitHub Releases API，仓库常量当前为占位 `echoreply/echoreply`）、保活与权限（忽略电池优化 / 应用详情 / 通知使用权 / 无障碍设置）、支持平台（8 个宿主 → 应用详情页，M7 增至 9 个）；`EchoRepo` 保存时发送 `dev.echoreply.action.CONFIG_CHANGED` 广播并新增 `exportJson()` / `importJson()`；`EchoStore.addUsage()` / `usageToday()` 写入 `usage.json`（保留 30 天）；`EchoLog` 写 `filesDir/echoreply-log.txt`（超过 200KB 截断后保留 100KB）；`UpdateChecker` 检查 GitHub Releases。
> - **宿主侧图片识别（`hook:common`）**：`ChatViewFinder.lastIncomingRow()` 与 `lastImageBase64(activity, maxSide = 768)` 从对方消息的 `ImageView` 取 `BitmapDrawable` → 缩放 → JPEG 80 → Base64；`ChatReplyController` 遇到 `[图片]` / `[照片]` / `[Image]` 占位符且 `vision` 已配置时，主线程取图 → `VisionService.describe` → `effectiveIncoming = "对方发来一张图片：<描述>"` 并加入 memory；失败静默降级为原文本。
> - **版本号**：`1.0.0`（`versionCode = 5`）；设置页「关于」文案为「版本 1.0.0 · 多模态与工具」。
> - **未包含（路线图）**：结构化消息读取（路线 B，按宿主版本 hook 存储类）；语音消息在宿主侧的 ASR 接入（视图路线拿不到音频字节）；朋友圈工具 / 自动评论 / 自动打招呼的宿主 hook；微信版本管理（只做平台列表与应用详情跳转，不内置安装包）；各宿主类名 / talker key 需真机按版本微调；更新检查的 GitHub 仓库常量为占位。

> **M7 实现说明（1.1.0）**：M7 以扩展工具与云备份为主题，版本 `1.1.0`（`versionCode = 6`），设置页「关于」文案为「版本 1.1.0 · 扩展工具」。
> - **配置扩展**：`MomentsConfig` 新增 `monitorContacts`（List\<String\>，默认 `[]`）、`autoEnter`（默认 `false`）、`disableVideoAutoplay`（默认 `false`）；`HooksConfig` 新增 `greetText`（默认 `""`）、`groupQa`（默认 `false`）；`HostSpec` 新增 `supportsAutoGreet`（默认 `false`，`MomoSpec` 为 `true`）。
> - **`hook:common` 补齐**：`SentTracker` 记录我方发送的文本，`ChatReplyController` 发送成功后调用 `SentTracker.record`；`ChatReplyController` 在群聊且 `hooks.groupQa = true` 时向 memory 追加群答疑提示；`ChatAutoReplyWatcher` 采集手动打字的 fromMe 文本为风格样本（跳过 `SentTracker` 记录的自动发送文本），撤回留档 toast 带原内容；`ChatPageHooks` 在 `spec.supportsAutoGreet && hooks.autoGreet && hooks.greetText` 非空时自动发送打招呼文本（每个 talker 一次），并接入 `MomentsTools`；`MomentsTools` 为视图级实现（关键词过滤 / 去广告隐藏 feed 行、监控联系人 toast、`autoRefresh` 滚到顶部；`autoEnter` / `disableVideoAutoplay` / `autoComment` 以注释说明与宿主版本相关、未实现）；`RecallNoticeHook` hook `TextView.setText`，把「撤回了一条消息」改写为「撤回了一条消息（原内容：…）」，原内容取 10 分钟内最近一条 `RecallRecord`。
> - **`hook:hosts`**：新增 `DouyinLiteAdapter`（`com.ss.android.ugc.aweme.lite`，抖音极速版）；`MomoSpec` 设 `supportsAutoGreet = true`；`EchoEntry` 分发 9 个宿主，`ConfigKeys.HOST_PACKAGES` 与 `xposed_scope` 加入抖音极速版。
> - **App（M7）**：`SettingsScreen` 新增「自动互动」（`autoGreet` / `greetText` / `groupQa`）、「朋友圈工具」（`autoRefresh` / `hideAds` / `hideVisitor` / `autoComment` / `autoEnter` / `disableVideoAutoplay` / 关键词过滤 / 监控联系人）、「平台版本」（9 个宿主安装版本 + 打开应用详情）、「日志上传」（`EchoLog.upload`，`UPLOAD_URL` 占位）、「云备份」（`CloudSync.backup` / `restore`，备份服务器地址存 prefs `backup_url`）；`CloudSync` 走 `PUT` / `GET <url>/backup/echoreply`；`EchoLog.upload` 上传本机日志。
> - **`relay`**：新增 `PUT /backup/{id}`、`GET /backup/{id}`（`BACKUP_DIR`，id 校验 `[A-Za-z0-9_-]{1,64}`）与 `POST /log`（`LOG_DIR` 按天文件），`relay/test.mjs` 覆盖。
> - **Magisk 模块**：`magisk/echoreply_keepalive`（开机自动授权：deviceidle 白名单、appops、电池优化、通知使用权 / 无障碍写入）、`magisk/echoreply_hide`（denylist 移出宿主 + resetprop 基础隐藏）、`magisk/echoreply_tablet`（resetprop 平板属性）；`scripts/make_magisk_modules.py` 生成 `dist/echoreply_keepalive.zip` / `dist/echoreply_hide.zip` / `dist/echoreply_tablet.zip`。
> - **答题引擎**：`core:engine` 新增 `QuizMatcher`（normalize + 匹配打分：完全匹配 100、包含 60、关键词命中每个 +10 最多 40）与 `QuizMatcherTest`（≥8 个用例）；BYD 安全打卡的宿主 hook 仍未接入（仅提供匹配引擎）。
> - **无障碍骨架**：`app/src/main/java/dev/echoreply/app/assist/AssistAccessibilityService.kt`（仅记录事件，不自动操作）+ `res/xml/accessibility_config.xml` + Manifest 声明；远程协助 / 屏幕共享的完整功能仍未实现。
> - **仍未包含（路线图）**：结构化消息读取（路线 B）；宿主侧语音消息 ASR；朋友圈自动评论 / 自动进入 / 禁止视频自动播放的真实 hook；微信版本一键降级（无 APK 源）；电话接听 / 挂断 / 通话 WebSocket；完整远程协助 / 屏幕共享；BYD 打卡宿主 hook；聊天记录云同步；其他 App 扩展（七猫 / 番茄 / 多邻国 / 知乎 本地会员、金币任务）。

> **M8 实现说明（1.2.0）**：M8 为补齐版，版本 `1.2.0`（`versionCode = 7`），设置页「关于」文案为「版本 1.2.0 · 补齐版」。
> - **路线 B 微信结构化消息读取（`hook:wechat` + `hook:common`）**：`WeChatStorageHook` hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，反射读取 `talker` / `content` / `type` / `isSend` / `imgPath`，记录最近一条对方消息与语音文件路径；`ChatText.Row` 新增 `voicePath`；`ChatViewFinder` 新增 `structuredProvider` / `structuredVoicePath` / `lastVoicePath`（结构化优先、视图兜底）。
> - **语音消息 ASR（`hook:common`）**：`ChatReplyController` 支持 `[语音]` 占位符 —— `asr` 已配置时主线程取语音文件路径 → 读字节 → `AsrService.transcribe` → `effectiveIncoming = "对方发来一段语音：<文字>"`，失败静默降级为原占位符。
> - **换一版与细条菜单（`hook:common`）**：`ChatReplyController` 新增 `regenerate` 参数（换一版：memory 追加「换个说法：别和常见写法重复」）；`ChatOverlay.showCard(..., onRegenerate)` 新增「换一版」按钮；`ChatOverlay.showBar` 在聊天页顶部显示 30dp 细条「✦ AI 回复」，与悬浮球同时显示（`ChatPageHooks`），`hideAll` 一起移除。
> - **其他 App 扩展（`hook:extras`）**：新增 `ExtraHook` 接口与 `ExtraHooks.forPackage`；5 个扩展：七猫 `com.kmxs.reader`（本地会员 / 跳开屏广告）、番茄 `com.dragon.read`（`PrivilegeManager.isVip`）、番茄畅听 `com.xs.fm`、盐言故事 `com.zhihu.vip.android`（允许截图）、多邻国 `com.duolingo`（Max 会员）；`EchoEntry` 对扩展包优先分发，`xposed_scope` 加入 5 个扩展包名（共 14 项）。
> - **App（M8）**：`core/config` 的 `HooksConfig` 新增 `autoAnswerCall` / `autoHangupCall`；`CallGuardReceiver` 监听 `PHONE_STATE`，支持来电通知、自动接听与自动挂断（权限 `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS`，Android 9+ 支持挂断）；`VersionManager` 提供微信 4 个豌豆荚历史版本页链接（浏览器打开，不内置 APK）；`QuizBank` + `assets/quiz_bank.json`（示例安全题 ≥8 条，用 `QuizMatcher` 匹配）；`SettingsScreen` 新增「电话处理」「微信版本」「答题库」区块。
> - **仍未包含（路线图）**：朋友圈自动评论 / 自动进入 / 禁止视频自动播放 / 隐藏访客的真实 hook；聊天记录云同步；完整远程协助 / 屏幕共享（仅无障碍骨架）；BYD 安全打卡的宿主 hook（仅 `QuizMatcher` 匹配引擎 + 本地题库）；其他 App 扩展的「金币任务自动领」；微信版本一键安装（只提供下载页链接）；各宿主类名 / talker key 需真机按版本验证。

> **M9 实现说明（1.3.0）**：M9 以真实 hook 与远程协助为主题，版本 `1.3.0`（`versionCode = 8`）。
> - **微信朋友圈真实 hook（`hook:wechat`，`WeChatMomentsHook`）**：自动进入（LauncherUI 点「发现」→「朋友圈」）；自动刷新（hook `ImproveSnsTimelineUI.onResume`，滚顶 / 触发刷新）；隐藏访客（「谁看过我 / 访客」视图 `GONE`）；禁止视频自动播放（hook `OnlineVideoView` / `SnsOnlineVideoActivity`）；自动评论（对命中关键词 / 监控联系人的动态点击评论并填入文本）；由 `WeChatAdapter.install` 调用安装。
> - **BYD 安全打卡宿主 hook + 金币任务（`hook:extras`）**：`BydQuizExtraHook`（WebView 注入 / 原版机制等价，按原版包名与机制）、`HongguoTaskExtraHook`（`com.phoenix.read`）、`TomatoTaskExtraHook`（`com.dragon.read`），统一在 `ExtraHooks.all` 注册；全部最佳努力 + `runCatching`。
> - **远程协助 / 屏幕共享**：`relay` 新增 `PUT /assist/frame`、`GET /assist/frame`、`POST /assist/cmd`、`GET /assist/cmd?since=`、`PUT /history/{id}`、`GET /history/{id}`；App 新增 `ScreenShareService`（`MediaProjection` + `ImageReader` 每 1.5s 取帧，JPEG 后 `PUT` 到 `${assist_url}/assist/frame`，前台服务）；`AssistAccessibilityService` 轮询 `/assist/cmd` 执行 `back` / `home` / `tap` / `text`（`dispatchGesture` / `performGlobalAction` / `ACTION_SET_TEXT`）；`SettingsScreen` 新增「远程协助」区（`assist_url` 输入、开启屏幕共享、无障碍设置）；Manifest 新增 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PROJECTION` 与 service 声明。
> - **聊天记录云同步（`hook:common`，`HistorySync`）**：`HooksConfig.historySyncUrl`；`HistorySync.maybeUpload` 把 `EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流，`ChatAutoReplyWatcher.onTick` 末尾调用；`SettingsScreen` 新增「聊天记录同步地址」输入框。
> - **微信版本一键安装（`VersionManager.install`）**：`VersionManager.install(context, url, onResult)` 用 OkHttp 下载到 `cacheDir/update.apk` → `PackageInstaller` 会话安装，失败且有 root 时回退 `pm install -r -d`；Manifest 新增 `REQUEST_INSTALL_PACKAGES`；`SettingsScreen` 每个版本链接旁新增「下载并安装」按钮。
> - **仍未做（如实）**：金币任务为最佳努力实现（依赖宿主版本类名，宿主改版后可能失效）；朋友圈自动评论若宿主版本不匹配可能降级为视图级；真机验证 —— 所有 hook 点的类名 / 方法名需按目标版本验证（`WeChatMomentsHook`、`BydQuizExtraHook`、`HongguoTaskExtraHook`、`TomatoTaskExtraHook`）；聊天记录同步仅同步本机 `EchoStore` 的回复历史 / 撤回留档，**不含宿主原生聊天数据库**；远程协助依赖用户自建 relay，仅提供无障碍命令 + 屏幕帧，**无音频**。

---

## 13. 非目标

- 不做账号系统、官方云中转、付费 / 卡密 / 激活码。云备份（`CloudSync`）与日志上传（`EchoLog.upload`）是可选的用户自建能力：服务器地址由用户自行填写（`backup_url` / 占位 `UPLOAD_URL`），默认未配置，项目不运营任何云端服务。
- 不内置第三方中转或代理接口（`relay/` 为可选的自建转发示例，默认不参与 Android 构建）。
- 不收集、不上传聊天内容或用户数据。
- 其他 App 扩展位于 `hook:extras` 模块（M8 的 5 个扩展：七猫 / 番茄 / 番茄畅听 / 盐言故事 / 多邻国；M9 增 `BydQuizExtraHook`、`HongguoTaskExtraHook`、`TomatoTaskExtraHook`，其中金币任务为最佳努力实现，依赖宿主版本类名）。
- 不包含针对宿主安全机制或风控的对抗功能。

---

## 14. 质量与验收

| 检查 | 命令 | 通过标准 |
| --- | --- | --- |
| 单元测试 | `gradle :core:config:test :core:prompt:test :core:engine:test` | 全部通过 |
| 适配器单元测试 | `gradle :hook:common:testDebugUnitTest :hook:wechat:testDebugUnitTest` | 全部通过 |
| 构建 | `gradle :app:assembleDebug` | 产出 `app/build/outputs/apk/debug/app-debug.apk`（Android SDK 36 + JDK 17+） |
| 来源自检 | `python3 scripts/provenance_check.py` | 输出 `[OK]`，退出码 0 |
| CI | `.github/workflows/ci.yml` | push / PR 上以上三项均通过 |

> 说明：`:core:engine:test` 已包含 `MultimodalTest`（`core:llm` / `core:engine` 的视觉与语音客户端、服务层）与 `QuizMatcherTest`（M7 答题匹配引擎），测试命令保持不变。`relay` 测试命令为 `node relay/test.mjs`；Magisk 模块由 `python3 scripts/make_magisk_modules.py` 生成到 `dist/echoreply_*.zip`。M9（1.3.0）未新增测试命令，CI 测试命令保持不变；1.4.0 为 UI v2 重设计与 bug 修复，1.5.0 为 UI v3（MD3 + 液态玻璃）重设计，测试命令均不变。

---

## 15. UI 设计 v2（1.4.0）

> 历史记录：1.5.0 起 App 界面已升级为 v3「MD3 + 液态玻璃」，当前实现见第 16 节；v2 的色板 / 字体 / 纸卡样式不再使用。

1.4.0 将 App 界面统一为「纸墨 / EchoPaper」设计系统（设计文档见 [`docs/UI_DESIGN.md`](docs/UI_DESIGN.md)，预览图见 `docs/ui-preview/`）：暖纸底、衬线大标题、朱砂强调、圆角纸卡、深墨色胶囊 dock 4 tab。

### 15.1 设计 tokens（`EchoPalette` / `EchoTheme.kt`）

| 名称 | 色值 | 用途 |
| --- | --- | --- |
| `paper` | `#F3EEE1` | 页面底色（暖纸） |
| `paperHigh` | `#FFFCF3` | 卡片底色 |
| `ink` | `#1E2A25` | 主文字 / 深色 dock |
| `inkSoft` | `#55655D` | 次级文字 |
| `line` | `#D8CEB8` | 1dp 描边 / 分隔线 |
| `vermilion` | `#C4492E` | 主强调（朱砂） |
| `vermilionTint` | `#F5DCD2` | 强调浅底 |
| `jade` | `#2E5A52` | 次强调（青玉） |
| `jadeTint` | `#D9E7E1` | 青玉浅底 |
| `gold` | `#A9812D` | 数值 / 徽标 |
| `muted` | `#7A8277` | 弱文字 |

- 圆角：卡片 22dp、输入框 14dp、胶囊 999dp、按钮 16dp。
- 字体：大标题 `FontFamily.Serif`（Noto Serif CJK）；正文 Sans；数字 / eyebrow 用 Monospace + letterSpacing。
- 页面左右边距 20dp；区块间距 18dp。
- 每页自带页眉（`EchoPageHeader`：eyebrow + 衬线大标题），不使用 Material 默认 TopAppBar。

### 15.2 底部导航（4 tab）

`MainActivity` 使用深墨色胶囊 dock（`Surface(shape = RoundedCornerShape(30.dp), color = ink)`），4 个 tab：`◈ 总览` · `✎ 试答` · `◉ 模型` · `⚙ 设置`；选中项用朱砂小圆点 + 白字，未选为 60% 白。

### 15.3 页面清单

| 页面 | 文件 | 内容 |
| --- | --- | --- |
| 01 总览（新） | `HomeScreen.kt` | 今日回复、三格统计（模型 / 语气 / 候选）、当前方案、快捷入口、检查清单 |
| 02 试答 | `PlaygroundScreen.kt` | `EchoPageHeader` + 大输入卡 + 「生成 3 条回复 →」+ 结果卡（策略胶囊 / 复制） |
| 03 模型 | `ModelScreen.kt` | 服务商胶囊条 + 连接卡（接口地址 / API Key / 模型名 / 温度）+ 视觉识别 / 语音识别卡 |
| 04 设置 | `SettingsScreen.kt` | 11 组可折叠 `EchoSection` 纸卡（回复风格、互动与防护、朋友圈工具、电话处理、数据与工具、保活与权限、远程协助、平台版本、微信版本、答题库、关于），原有功能全部保留 |

### 15.4 组件（`EchoComponents.kt`）

`EchoPageHeader(eyebrow, title, sub?)`、`EchoCard`、`EchoSection`（可折叠）、`EchoPill`、`EchoStat`、`EchoSwitchRow`、`EchoDivider`、`EchoScreenTitle`、`EchoTextField`、`EchoSmallButton`。

---

## 16. UI v3（1.5.0）

1.5.0 将 App 界面升级为「MD3 + 液态玻璃」（设计文档见 [`docs/UI_DESIGN.md`](docs/UI_DESIGN.md)，实现契约见 [`docs/UI_V3_SPEC.md`](docs/UI_V3_SPEC.md)，预览图见 `docs/ui-preview/v3/`）：背板改用 MD3 动态取色 `surface`，玻璃只用于控件层（卡片、底部导航等），正文与设置列表保持不透明 / 半不透明 surface。

### 16.1 设计 tokens（`EchoTheme.kt`）

- **主题**：`EchoTheme(darkTheme = isSystemInDarkTheme(), dynamicColor = true)`。Android 12+（API 31+）用 `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`（壁纸取色）；低版本或 `dynamicColor = false` 回退 M3 基线 `lightColorScheme()` / `darkColorScheme()`。
- **基线色值**（回退时）：

| 角色 | 浅色 | 深色 |
| --- | --- | --- |
| `surface` | `#FEF7FF` | `#141218` |
| `surfaceContainer` | `#F3EDF7` | `#211F26` |
| `surfaceContainerHigh` | `#ECE6F0` | `#2B2930` |
| `onSurface` | `#1D1B20` | `#E6E1E5` |

- **颜色约束**：所有组件颜色取 `MaterialTheme.colorScheme.*`（`primary` / `onPrimary` / `primaryContainer` / `onPrimaryContainer` / `secondaryContainer` / `onSecondaryContainer` / `surfaceContainerLow` / `onSurface` / `onSurfaceVariant` / `outline` / `outlineVariant` / `error` 等），不再导出 `EchoPalette`，不写死色值（透明与白色高光遮罩除外）。
- **字体令牌 `EchoType`**（`display` / `headline` / `title` / `body` / `small` 为 `FontFamily.SansSerif`，`eyebrow` 为 `FontFamily.Monospace`；全部映射进 M3 `Typography`，颜色保持 `Color.Unspecified`）：

| 令牌 | 字号 / 字重 / 行高 | 用途 |
| --- | --- | --- |
| `display` | 32sp / w600 / 38sp | 页标题、大数字 |
| `headline` | 22sp / w600 / 28sp | 小节标题 |
| `title` | 16sp / w600 / 22sp | 卡片标题 |
| `body` | 14sp / Normal / 20sp | 正文 |
| `small` | 12sp / Normal / 16sp | 辅助文字 |
| `eyebrow` | 11sp / Medium / 14sp / 等宽 / 字距 1.2sp | 页眉小标签 |

- **圆角**：卡片 24dp、导航栏 28dp、输入框 12dp、胶囊 999dp、小按钮 14dp、导航选中项 22dp。页面左右边距 20dp。

### 16.2 背板与玻璃参数（`ui/glass/Backdrop.kt`、`ui/glass/Glass.kt`）

- `EchoBackdrop`：`drawEchoScene(scheme, sceneSize, time)` 绘制 MD3 `surface` 底 + 3 个径向色团（`primary` 左上 0.22/0.26、`tertiary` 右上 0.82/0.30、`secondary` 底部居中 0.50/0.95；半径 `min(w,h) × 0.55`；alpha 深色 0.16 / 浅色 0.10）+ 27 条斜纹（`onSurface`，alpha 深 0.035 / 浅 0.028）。场景尺寸取 `LocalWindowInfo.current.containerSize` → `displayMetrics` → 1080×2400。
- `GlassSurface` 的背景层按 `positionInRoot()` 平移后重画同一场景，保证折射内容与背景连续；`content` 在玻璃之上、不参与折射。

| `GlassParams` 字段 | 默认值 | 含义 |
| --- | --- | --- |
| `refractionHeight` | 26f | 折射带宽度（px） |
| `refractionAmount` | 10f | 折射位移（px） |
| `dispersion` | 0.35f | 色散 0–1 |
| `depth` | 0.35f | 深度 0–1 |
| `frost` | 0.35f | 0 液态 · 0.5 混合 · 1 磨砂 |
| `highlight` | 0.85f | 边缘高光 |
| `tintAlpha` | 0.10f | 着色（`primary`） |

| `GlassDefaults` 档位 | refractionHeight / Amount | dispersion | depth | frost | 使用 |
| --- | --- | --- | --- | --- | --- |
| `card` | 22 / 8 | 0.25 | 0.30 | 0.40 | `EchoCard` / `EchoSection` |
| `navBar` | 30 / 14 | 0.55 | 0.45 | 0.15 | 底部浮动导航 `EchoDock` |
| `dialog` | 26 / 12 | 0.40 | 0.40 | 0.25 | 预留（当前对话框为 M3 `AlertDialog`） |
| `chip` | 14 / 5 | 0.15 | 0.20 | 0.50 | 预留（`EchoPill` 仍为实心 / 描边） |

四档的 `highlight` / `tintAlpha` 均沿用默认值（0.85 / 0.10）。

### 16.3 着色器（`assets/shaders/liquid_glass.agsl`）

AGSL，入口 `half4 main(float2 coord)`，经 `RenderEffect.createRuntimeShaderEffect(shader, "content")` 作用于 `Modifier.graphicsLayer`（`shape` + `clip = true`）。

| uniform | 类型 | 说明 |
| --- | --- | --- |
| `content` | shader | 本图层内容（`createRuntimeShaderEffect` 的输入名 `"content"`） |
| `size` | float2 | 图层尺寸（px） |
| `cornerRadii` | float4 | 四角圆角 `(tl, tr, bl, br)`（px） |
| `refractionHeight` | float | 折射带宽度（px） |
| `refractionAmount` | float | 折射位移（px） |
| `depthEffect` | float | 深度（法线向中心混合） |
| `chromaticAberration` | float | 色散强度 |
| `frost` | float | 磨砂（0 液态 · 0.5 混合 · 1 磨砂） |
| `highlight` | float | 边缘高光 |
| `tint` | float4 | `rgb + alpha` 着色（`primary` × `tintAlpha`） |

算法：圆角矩形 SDF（`sdRoundedRect`）→ 法线（`gradSdRoundedRect`）→ 边缘带内 `circleMap` 折射位移 → `depthEffect` 向心混合 → 7 次分通道色散采样（红 / 橙 / 黄 / 绿 / 青 / 蓝 / 紫）→ 12 点环形 `frost` 模糊（半径 `6 + frost × 26`）→ `tint` 混合 → 边缘高光（`smoothstep(2.6, 0, edge)`，顶光更亮）。Compose 侧叠层另加 `primary × tintAlpha`、上半部白色高光渐变（0.18 × highlight）与 1dp `outlineVariant` 描边。

### 16.4 降级链（`minSdk = 26`）

| 条件 | 背景层 | 叠层 |
| --- | --- | --- |
| API 33+ 且 shader 可用 | `RuntimeShader` 折射（`createRuntimeShaderEffect`） | tint + 高光 + 描边 |
| API 31–32 | `Modifier.blur(16.dp, BlurredEdgeTreatment(shape))` | tint + 高光 + 描边 |
| API 26–30 / shader 读取或创建失败 | 原样绘制场景 | `surfaceContainer` 55% 遮罩 + tint + 高光 + 描边 |

所有 shader 路径均包 `runCatching`，失败时 `shaderFailed = true` 永久回退半透明方案，不崩溃。`EchoTheme` 的 API 31+ 动态取色同样带 `Build.VERSION.SDK_INT` 判断。

### 16.5 组件与 4 tab（`EchoComponents.kt`、`MainActivity.kt`）

- 9 个 `Echo*` 组件：`EchoPageHeader`、`EchoCard`（`glass = true` 用 `GlassSurface(24dp, GlassDefaults.card)`；`false` 用 M3 `Surface(surfaceContainerLow)`）、`EchoPill`、`EchoSection`（可折叠）、`EchoStat`、`EchoSwitchRow`、`EchoSmallButton`、`EchoDivider`、`EchoTextField`。签名与 v2 保持一致。
- 玻璃容器 / 背板：`GlassSurface(modifier, shape, params, content)`、`EchoBackdrop(modifier)`。
- `MainActivity.EchoRoot`：`Box { EchoBackdrop; Scaffold(containerColor = Transparent, bottomBar = EchoDock) }`；`EchoDock` 为浮动玻璃导航（28dp，`GlassDefaults.navBar`，水平 16dp / 垂直 10dp 外边距，`navigationBarsPadding`），4 个等宽项 `总览`（`Icons.Default.Home`）/ `试答`（`Icons.Default.Edit`）/ `模型`（`Icons.Default.Star`）/ `设置`（`Icons.Default.Settings`），选中项 `secondaryContainer` 胶囊 + `onSecondaryContainer` 前景，未选 `onSurfaceVariant`。
- 4 个屏幕：`HomeScreen(config, repo, onNavigate)`（总览，检查清单「版本 1.5.0」）、`PlaygroundScreen`（试答）、`ModelScreen`（模型）、`SettingsScreen`（设置，11 组可折叠玻璃卡，原有 32 个 state、保存逻辑、Dialog 与全部设置项保留）。

### 16.6 文件清单

| 文件 | 说明 |
| --- | --- |
| `app/src/main/java/dev/echoreply/app/ui/EchoTheme.kt` | `EchoType` 字体令牌 + `EchoTheme`（MD3 动态取色 / 基线回退） |
| `app/src/main/java/dev/echoreply/app/ui/EchoComponents.kt` | 9 个 `Echo*` 组件（基于 M3 + `GlassSurface`） |
| `app/src/main/java/dev/echoreply/app/ui/HomeScreen.kt` | 总览页 |
| `app/src/main/java/dev/echoreply/app/ui/PlaygroundScreen.kt` | 试答页（换皮，逻辑不变） |
| `app/src/main/java/dev/echoreply/app/ui/ModelScreen.kt` | 模型页（换皮，逻辑不变） |
| `app/src/main/java/dev/echoreply/app/ui/SettingsScreen.kt` | 设置页（换皮，逻辑与设置项不变） |
| `app/src/main/java/dev/echoreply/app/ui/glass/Glass.kt` | `GlassParams` / `GlassDefaults` / `GlassSurface` / `rememberLiquidGlassShader` |
| `app/src/main/java/dev/echoreply/app/ui/glass/Backdrop.kt` | `EchoBackdrop` / `drawEchoScene` / `rememberEchoSceneSize` |
| `app/src/main/java/dev/echoreply/app/MainActivity.kt` | `EchoRoot` + 浮动玻璃导航 `EchoDock` + 4 tab |
| `app/src/main/assets/shaders/liquid_glass.agsl` | 液态玻璃 AGSL 着色器（API 33+） |
| `docs/ui-preview/v3/` | v3 预览图（`home.png` / `home-light.png` / `playground.png` / `model.png` / `settings.png` / `overview.png`） |

版本号：`1.5.0`（`versionCode = 10`）；未新增第三方依赖（`material3` 的 `dynamicLightColorScheme` / `dynamicDarkColorScheme` 与系统 `android.graphics.RuntimeShader` 均已在现有依赖 / SDK 内）。
