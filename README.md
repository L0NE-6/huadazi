<div align="center">

# 话搭子

**本地优先的 AI 聊天回复助手 · Xposed / LSPosed 模块 · Jetpack Compose · MD3 + 液态玻璃**

**你一句，我一句 —— 你的聊天搭子。**

<img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
<img src="https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" />
<img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" />
<img src="https://img.shields.io/badge/Xposed%20%7C%20LSPosed-Module-00AF9A?style=for-the-badge" />
<img src="https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge" />
<img src="https://img.shields.io/badge/BYOK-No%20Account%20No%20Key-FFC75F?style=for-the-badge" />

[简体中文](README.md) · [架构设计](docs/ARCHITECTURE.md) · [UI 设计](docs/UI_DESIGN.md) · [规格说明](SPEC.md) · [更新日志](CHANGELOG.md) · [隐私](PRIVACY.md)

</div>

---

## ✨ 这是什么

**话搭子**（包名 `dev.echoreply.app`）是一个 **Xposed / LSPosed 模块**：在你聊天时读取对方刚发来的消息，调用**你自己配置的模型接口**（BYOK，自带 Key），生成 1–4 条可以直接发送的候选回复（稳妥 / 接住 / 推进 / 收手），也可以用悬浮球一键复制、填入或直接发送。

- **本地优先**：配置、记忆、回复历史、日志全部存在本机私有目录，不上传任何第三方服务器（除你自己配置的模型接口）
- **BYOK 免费**：不内置任何代理、没有账号、没有卡密、没有付费墙；支持 OpenAI 兼容 / Anthropic / Gemini 三类协议，14 个官方预设
- **多宿主**：9 个聊天宿主（微信 / QQ / 企业微信 / 陌陌 / 抖音 / 抖音极速版 / Soul / 小红书 / 探探）+ 7 个其他 App 扩展
- **界面**：Jetpack Compose + Material 3 动态取色；v8 合并版融合「简洁白卡 + 拟物按键 + 液态玻璃 + 动效流式 + 滚动折叠底栏」
- **开源 GPL-3.0**：源码完整，可自行审计与二次开发

> 当前版本 **1.6.0**（versionCode 11）。完整能力与未完成项见文末「路线图」。

---

## 📸 界面预览

| 总览（完整底栏） | 滚动收起底栏 | 宽屏：右侧竖轨 + 悬停提示 |
|---|---|---|
| ![v8-home](docs/ui-preview/v8/v8-home.png) | ![v8-collapsed](docs/ui-preview/v8/v8-collapsed.png) | ![v8-wide](docs/ui-preview/v8/v8-wide.png) |

- 合并版（v8）总览拼图：[docs/ui-preview/v8/overview.png](docs/ui-preview/v8/overview.png)
- 应用图标（「对话环」）：[docs/ui-preview/icon/launcher.png](docs/ui-preview/icon/launcher.png)
- 设计规范 / 迭代记录：[docs/UI_DESIGN.md](docs/UI_DESIGN.md)、[docs/UI_V3_SPEC.md](docs/UI_V3_SPEC.md)、[docs/UI_V4_SPEC.md](docs/UI_V4_SPEC.md)、[docs/UI_V5_SPEC.md](docs/UI_V5_SPEC.md)

> 预览图为设计稿 mockup（HTML 渲染），真机界面以 Compose 实现为准。

---

## 🧩 功能总览

| 模块 | 说明 |
|---|---|
| **配置中心** | App 内 4 页：总览 / 试答 / 模型 / 设置；配置通过 ContentProvider 暴露给宿主进程 |
| **模型 BYOK** | OpenAI 兼容 / Anthropic / Gemini 自动识别；14 个预设；温度、max token、流式开关、测试连接 |
| **回复引擎** | 6 种语气预设、4 种回复策略、JSON 优先 + 按行回退的解析器；App「试一句」与宿主适配器共用 |
| **多模态** | 图片识别（视觉模型）、语音转写（ASR，OpenAI 兼容 `/audio/transcriptions`） |
| **长期记忆 / 风格学习** | 按联系人记忆事实；采集你的打字风格（手动发送的文本）作为风格样本 |
| **自动回复** | 每 2.5s 轮询聊天页，去重 / 冷却门控；可自动发送首条候选 |
| **防撤回留档** | 检测撤回提示，保存撤回前的内容；撤回提示可改写为「撤回了一条消息（原内容：…）」 |
| **多宿主适配** | 通用视图型框架 `hook:common`（`HostSpec` 描述宿主差异）；微信另有结构化消息读取（路线 B） |
| **朋友圈工具** | 微信朋友圈真实 hook：自动进入 / 自动刷新 / 隐藏访客 / 禁止视频自动播放 / 自动评论 |
| **其他 App 扩展** | 七猫 / 番茄 / 番茄畅听 / 盐言故事 / 多邻国 / BYD 安全打卡 / 红果 等（最佳努力） |
| **电话处理** | 来电通知、自动接听、自动挂断（Android 9+） |
| **远程协助** | 无障碍命令（back / home / tap / text）+ 屏幕帧上传（每 1.5s JPEG，需自建 relay） |
| **云备份 / 历史同步** | 配置 JSON 备份与恢复；回复历史 / 撤回留档最近 50 条同步到自建 relay |
| **Magisk 三模块** | 保活（deviceidle 白名单等）/ 隐藏（denylist）/ 平板属性 |

---

## 🏗 架构

```mermaid
flowchart TB
    subgraph App["话搭子 App（dev.echoreply.app）"]
        UI["Compose UI<br/>总览 / 试答 / 模型 / 设置"]
        Repo["EchoRepo<br/>StateFlow 配置 + 导出/导入"]
        Store["EchoStore<br/>记忆 / 风格 / 撤回 / 历史 / 用量"]
        Log["EchoLog<br/>本地日志"]
        Provider["EchoConfigProvider<br/>content://dev.echoreply.config/active"]
        Repo --> Provider
        UI --> Repo
        UI --> Store
        UI --> Log
    end

    subgraph Host["宿主进程（微信 / QQ / …）"]
        Entry["EchoEntry<br/>IXposedHookLoadPackage"]
        Adapter["HostAdapter<br/>ViewHostAdapter / WeChatAdapter"]
        Hooks["ChatPageHooks<br/>onResume / onPause / talker"]
        Finder["ChatViewFinder<br/>输入框 / 发送键 / 消息行 / 图片 / 语音"]
        Ctrl["ChatReplyController<br/>生成 / 识别 / 复制 / 填入 / 发送"]
        Watch["ChatAutoReplyWatcher<br/>2.5s 轮询 + 门控"]
        Overlay["ChatOverlay<br/>悬浮球 / 回复卡片 / 细条"]
        Entry --> Adapter --> Hooks --> Watch
        Hooks --> Overlay
        Watch --> Ctrl
        Ctrl --> Finder
    end

    subgraph Core["核心模块（纯 Kotlin / JVM 可测）"]
        Prompt["core:prompt<br/>PromptBuilder / ResponseParser"]
        Engine["core:engine<br/>ReplyEngine / VisionService / AsrService / QuizMatcher"]
        Llm["core:llm<br/>OpenAI / Anthropic / Gemini 客户端"]
        Config["core:config<br/>EchoConfig / ConfigCodec"]
        Data["core:data<br/>EchoStore（JSON 文件）"]
    end

    Provider -. "ContentProvider 读取（20s 缓存）" .-> Config
    Hooks --> Config
    Ctrl --> Engine
    Engine --> Prompt
    Engine --> Llm
    Engine --> Data
    Watch --> Data

    Relay["自建 relay（可选）<br/>relay/server.mjs"]
    LLMUp["你自己的模型接口<br/>OpenAI / Anthropic / Gemini"]
    Llm --> LLMUp
    UI -.-> Relay

    style App fill:#eef4ff,stroke:#4285f4
    style Host fill:#eefaf4,stroke:#00af9a
    style Core fill:#fff7e6,stroke:#ffb300
```

### 一次回复的完整链路

```mermaid
sequenceDiagram
    autonumber
    participant H as 宿主聊天页
    participant W as ChatAutoReplyWatcher
    participant G as AutoReplyGate
    participant C as ChatReplyController
    participant R as ReplyEngine
    participant M as 模型接口（你的 Key）
    participant O as ChatOverlay

    H->>W: onResume（识别 talker）
    loop 每 2.5s
        W->>H: 读取消息行（结构化优先 / 视图兜底）
        H-->>W: 最近一条对方消息
        W->>G: 去重 / 冷却判断
        alt 通过门控
            G-->>W: 放行
            W->>C: requestReply(incoming)
            C->>R: generate(config, incoming, 记忆, 风格样本, 历史)
            R->>M: 请求（流式 / 非流式）
            M-->>R: 候选回复
            R-->>C: 1–4 条候选（策略标签）
            alt autoSend = 开
                C->>H: 自动发送首条候选
            else 手动
                C->>O: 显示回复卡片（复制 / 填入 / 发送 / 换一版 / 记入记忆）
            end
            C->>W: 写回复历史 / 用量
        end
    end
```

### 配置通道

```mermaid
flowchart LR
    A["App 修改配置<br/>EchoRepo.update"] --> B["落盘 prefs / JSON"]
    B --> C["broadcast<br/>CONFIG_CHANGED"]
    B --> D["ContentProvider<br/>content://dev.echoreply.config/active"]
    D --> E["ConfigReader（宿主进程）<br/>Provider → 外部缓存文件 → 内存"]
    E --> F["20 秒缓存"]
    F --> G["ChatPageHooks / ChatReplyController"]
```

### 多宿主适配

```mermaid
flowchart TB
    E["EchoEntry.handleLoadPackage"] --> X{"ExtraHooks.forPackage<br/>扩展 hook？"}
    X -- 是 --> XH["ExtraHook.install"]
    X -- 否 --> A{"包名匹配"}
    XH --> A
    A --> W["WeChatAdapter<br/>WeChatSpec"]
    A --> QQ["QQAdapter"]
    A --> WW["WeWorkAdapter"]
    A --> MM["MomoAdapter"]
    A --> DY["DouyinAdapter / DouyinLiteAdapter"]
    A --> SL["SoulAdapter / XhsAdapter / TantanAdapter"]
    W --> V["ViewHostAdapter.install<br/>ChatPageHooks + 存储 hook + 朋友圈 hook"]
    QQ --> V
    WW --> V
    MM --> V
    DY --> V
    SL --> V
    V --> S["HostSpec<br/>chatActivities / talkerKeys / sendLabels / groupSuffix / …"]
```

---

## 📱 支持的宿主

| 宿主 | 包名 | 状态 |
|---|---|---|
| 微信 | `com.tencent.mm` | ✅ 聊天页识别、消息读取（结构化路线 B）、悬浮球 + 卡片、自动回复、记忆 / 风格 / 防撤回、朋友圈真实 hook |
| QQ | `com.tencent.mobileqq` | ✅ 视图型通用框架 |
| 企业微信 | `com.tencent.wework` | ✅ 视图型通用框架 |
| 陌陌 | `com.immomo.momo` | ✅ 支持自动打招呼 |
| 抖音 | `com.ss.android.ugc.aweme` | ✅ 视图型通用框架 |
| 抖音极速版 | `com.ss.android.ugc.aweme.lite` | ✅ 视图型通用框架 |
| Soul | `cn.soulapp.android` | ✅ 视图型通用框架 |
| 小红书 | `com.xingin.xhs` | ✅ 视图型通用框架 |
| 探探 | `com.p1.mobile.putong` | ✅ 视图型通用框架 |

**其他 App 扩展（`hook:extras`，最佳努力）**

| App | 包名 | 说明 |
|---|---|---|
| 七猫 | `com.kmxs.reader` | 本地会员 / 跳开屏广告 |
| 番茄 | `com.dragon.read` | `PrivilegeManager.isVip`；金币任务 |
| 番茄畅听 | `com.xs.fm` | 扩展 hook |
| 盐言故事 | `com.zhihu.vip.android` | 允许截图 |
| 多邻国 | `com.duolingo` | Max 会员 |
| BYD 安全打卡 | `com.tencent.wework`（WebView） | 打卡页注入（默认关闭，需在设置里开启 `quizEnabled`） |
| 红果 | `com.phoenix.read` | 金币任务 |

---

## 📥 安装

### 前置条件

- Android 8.0+（API 26）设备，已安装 **LSPosed / Xposed**（或 KernelSU / Magisk 环境）
- 宿主 App（如微信）已安装
- 一个可用的模型接口（OpenAI 兼容 / Anthropic / Gemini，或自建代理）

### 步骤

1. 到 Releases 下载最新的 `huadazi-*.apk`（或自行构建，见下）；
2. 安装 APK → 打开「话搭子」，在「模型」页填入接口地址、API Key、模型名 → 点「测试连接」；
3. 打开 LSPosed 管理器 → 模块 → 启用「话搭子」→ 作用域勾选你要用的宿主（如微信 `com.tencent.mm`）；
4. 重启宿主 App（或重启手机）；聊天页出现悬浮球即生效；
5. 需要自动发送 / 防撤回等，在「设置」里打开对应开关并「保存设置」。

> 首次使用建议先保持「自动发送」关闭，用回复卡片手动确认效果。

---

## 🔑 BYOK 配置（模型）

- 支持三类协议，按接口地址自动识别：**OpenAI 兼容**（`/v1/chat/completions`）、**Anthropic**（`/v1/messages`）、**Gemini**（`generateContent`）
- 内置 14 个服务商预设（DeepSeek / 通义千问 / Kimi / OpenAI / Claude / Gemini / 智谱 / 豆包 / 硅基流动 等）
- **自定义模型 API**：模型页切到「自定义模型 API」→ 填 Provider ID / 显示名称 / API 地址 / API 协议（OpenAI Chat Completions · Anthropic Messages · Gemini generateContent）/ API 密钥 → 点「获取可用模型」拉取目录（`/models`）→ 勾选要用的模型或手动「添加模型」→ 保存；目录外 ID 也可直接填写
- 视觉（识图）与语音（ASR）可在模型页单独配置；语音走 OpenAI 兼容 `/audio/transcriptions`
- 可选：自建 `relay/server.mjs` 作为统一代理 / 备份 / 历史同步 / 远程协助服务端（Node.js，无第三方依赖）

```bash
cd relay && npm test        # 跑 relay 单元测试
node server.mjs             # 默认 :8787（可用 env 覆盖）
```

---

## 🛠 构建

### 环境

| 项 | 版本 |
|---|---|
| JDK | 17+（开发时用 JDK 20） |
| Android SDK | compileSdk 36 / build-tools 36.0.0 |
| Gradle | 9.8.2（`GRADLE_HOME`） |
| Kotlin | 2.3.21（AGP 9 内置） |

### 命令

```bash
export ANDROID_HOME=/path/to/sdk
./gradlew :app:assembleDebug             # 产出 app/build/outputs/apk/debug/app-debug.apk

# 全量单测（148 个）
./gradlew :core:config:test :core:prompt:test :core:engine:test \
          :core:data:testDebugUnitTest :hook:common:testDebugUnitTest \
          :hook:wechat:testDebugUnitTest

python3 scripts/provenance_check.py      # 来源自检（必须 [OK]）
bash scripts/make_release.sh             # 一键：测试 → 自检 → 构建 → 打源码包
python3 scripts/make_magisk_modules.py   # 生成 Magisk 三个模块 zip
```

**UI 变体**（`-PuiVariant=`，默认 `clean`）：

| 值 | 说明 |
|---|---|
| `clean` | 简洁版（浅灰底 + 白卡 + 毛玻璃折叠底栏） |
| `ds` | 设计系统版（Atlassian 令牌 / Fluent 按钮 / Carbon 表格 / Ant 栅格） |
| `a` / `b` / `c` | 拟物质感 / 液态玻璃景深 / 动效流式 |
| `7a` / `7b` | 界面连续性（iOS 风）/ 移动端网页风 |
| `8` | **合并版**（当前发布版：简洁 + 拟物 + 液态玻璃 + 动效流式 + 滚动折叠底栏） |

```bash
./gradlew :app:assembleDebug -PuiVariant=8   # 合并版
```

---

## 🗂 目录结构

```
app/                        App 模块（Compose UI + 配置中心 + 各种 Service）
  src/main/java/dev/echoreply/app/
    MainActivity.kt         入口 + UI 变体分发
    EchoRepo.kt             配置仓库（StateFlow）
    EchoConfigProvider.kt   配置 ContentProvider
    EchoLog.kt / CloudSync.kt / UpdateChecker.kt / VersionManager.kt / QuizBank.kt
    CallGuardReceiver.kt    电话处理
    ui/                     UI 层（EchoTheme / EchoComponents / 各屏 / 各变体）
    ui/glass/               液态玻璃（AGSL 着色器 + GlassSurface）
    ui/nav/                 导航（毛玻璃胶囊 / 竖轨）
    ui/v6a|v6b|v6c|v7a|v7b|v8/  各 UI 变体
    ui/ds/                  设计系统版
    assist/                 远程协助（无障碍 + 屏幕共享）
  src/main/assets/shaders/  liquid_glass.agsl（AGSL 着色器）
core/
  config/                   EchoConfig / ConfigCodec / ConfigKeys
  prompt/                   PromptBuilder / ResponseParser / 语气预设
  llm/                      OpenAI / Anthropic / Gemini 客户端（聊天 + 视觉 + ASR）
  engine/                   ReplyEngine / VisionService / AsrService / QuizMatcher / BydQuizSupport
  data/                     EchoStore（记忆 / 风格 / 撤回 / 历史 / 用量）
hook/
  api/                      ConfigReader（宿主侧配置读取）
  common/                   通用视图型宿主框架（ChatPageHooks / ChatViewFinder / ChatReplyController …）
  wechat/                   微信适配器（WeChatTargets / WeChatStorageHook / WeChatMomentsHook）
  hosts/                    QQ / 企业微信 / 陌陌 / 抖音 / 抖音极速版 / Soul / 小红书 / 探探
  extras/                   其他 App 扩展（ExtraHooks / BydQuizExtraHook / 金币任务…）
stubs/xposed/               Xposed API 编译桩
relay/                      Node.js 自建 relay（代理 / 备份 / 历史 / 协助 / 日志）
magisk/                     Magisk 模块模板（keepalive / hide / tablet）
scripts/                    provenance_check.py / make_release.sh / make_magisk_modules.py
docs/                       架构 / UI 设计 / 规范 / 预览图
.github/workflows/ci.yml    CI：单测 + 来源自检 + 构建
```

---

## 🔒 隐私

- 配置（含 API Key）、记忆、风格样本、回复历史、撤回留档、日志全部存于 App 私有目录（`/data/data/dev.echoreply.app/`），不上传任何第三方服务器
- 唯一的外部请求是**你自己配置的模型接口**（以及你自己填写的备份 / 同步 / 协助地址）
- 日志不会写入聊天原文、API Key 等敏感内容
- 详见 [PRIVACY.md](PRIVACY.md)

---

## 🧭 路线图（尚未包含）

- **真机验证**：所有 hook 点的类名 / 方法名需按目标宿主版本验证（如微信存储类、朋友圈 UI 类、BYD WebView 页面）
- **金币任务 / 扩展 hook**：最佳努力，宿主改版后可能失效
- **朋友圈自动评论**：部分宿主版本可能降级为视图级
- **聊天记录同步**：仅同步本机 `EchoStore` 的回复 / 撤回记录，不含宿主原生数据库
- **远程协助**：仅无障碍命令 + 屏幕帧，无音频；依赖自建 relay
- **通话 WebSocket**：未接入
- **各宿主类名 / talker key**：`HostSpec` 与微信存储类名需按真机版本微调

---

## ❓ FAQ

**Q：需要 root 吗？**
A：需要 LSPosed / Xposed 环境（通常随 root 环境安装）；App 本身不需要 root 权限。

**Q：API Key 会泄露吗？**
A：Key 只存在本机私有目录，只发送给你配置的模型接口。仓库里没有任何内置 Key 或代理。

**Q：为什么聊天页没有悬浮球？**
A：检查 LSPosed 作用域是否勾选了宿主包名、是否重启过宿主 App、模型 Key / 地址是否已填好。

**Q：自动回复没触发？**
A：确认「设置 → 自动发送」已开且已保存；确认生效范围（私聊 / 群聊 / 公众号）勾选正确；确认消息不是纯标点或被判定为系统提示。

**Q：能用自己的模型 / 本地 Ollama 吗？**
A：可以。模型页填 OpenAI 兼容地址（如 `http://192.168.x.x:11434/v1/chat/completions`）即可。

---

## 📄 License

[GPL-3.0](LICENSE) © 2026 L0NE-6

> 本项目仅供学习与个人使用；请遵守你所在地区的法律法规以及宿主 App 的用户协议。
