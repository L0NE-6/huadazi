# 更新日志（CHANGELOG）

格式参考 Keep a Changelog，版本号遵循 SemVer。

## [1.6.0] - 2026-12-30

两版 UI 并行（二选一）：**简洁版（v4，默认）** 与 **设计系统版（v5）**，同一份代码用 Gradle 属性 `-PuiVariant=clean|ds` 切换，产出两个 APK。版本 `1.6.0`（`versionCode = 11`）。

### 简洁版（v4，`-PuiVariant=clean`，默认）

- 参考 LSPosed / KernelSU 的干净界面：浅灰底 `#F5F5F7` + 纯白 20dp 圆角卡片 + 大标题（30sp），深色 `#0E0F11` / `#1C1C1F`；保留 MD3 动态取色作为 primary
- 去掉彩色色团与卡片玻璃（`EchoBackdrop` 改为纯底色）；`EchoCard` / `EchoSection` 改白卡；新增 `EchoRow` / `EchoSectionLabel`
- **透明顶栏**（无 Scaffold 顶栏底色）；**当前项展开文字**的底部浮动毛玻璃胶囊（`EchoBottomBar`，`blurLayer` 采样 + 半透明底 + 描边，选中项 `AnimatedVisibility` 展开文字）
- 宽屏（≥600dp）切换为**右侧毛玻璃竖轨**（`EchoRail`）+ 悬停提示（`Popup`）；**菜单旁快捷操作**（`EchoQuickActions`：新建试答 / 导出配置）
- 设置页改为「分组标签 + 白卡片 + 列表行」；三屏底部留白交给外壳

### 设计系统版（v5，`-PuiVariant=ds`）

- `ui/ds/`：`DsTokens`（Atlassian 风格 light/dark 语义令牌，组件不写死色值）、`DsTheme`（令牌 + MaterialTheme 映射）、`DsComponents`（`DsButton` Primary/Secondary/Subtle/Danger 层级、`DsCard`、`DsGrid` 24 栅格、`DsStatusBanner`、`DsErrorBanner`、`DsCheckbox`）、`DsShell`（Apple HIG 安全区域 `WindowInsets.safeDrawing` + 三档窗口：compact 底部 NavigationBar / medium、expanded 左侧 NavigationRail + 960dp 限宽）、`DsHome`（24 栅格 4/2/1 列 + Fluent 按钮层级）、`DsHistory`（Carbon 风格表格 + 全选 + 选中弹出上下文操作栏：复制 / 导出 / 取消）
- 试答 / 模型 / 设置三屏直接复用 v4 版本（在 `DsTheme` 下自动吃令牌配色）
- 构建开关：`app/build.gradle.kts` 增加 `buildConfig = true` 与 `buildConfigField("String", "UI_VARIANT", ...)`；`MainActivity` 按 `BuildConfig.UI_VARIANT` 选择 `EchoRoot` 或 `DsRoot`

### 产物

- `dist/echoreply-clean-1.6.0.apk`（简洁版）
- `dist/echoreply-ds-1.6.0.apk`（设计系统版）
- 预览图：`docs/ui-preview/v4v5/`

## [1.5.0] - 2026-12-30

UI v3「MD3 + 液态玻璃」重设计：背板改用 MD3 动态取色 `surface` + 柔和色团，控件层套用 AGSL 液态玻璃着色器（API 33+），低版本按降级链回退。版本 `1.5.0`（`versionCode = 10`）。

### UI 重设计（MD3 + 液态玻璃）

- **动态取色主题**：`EchoTheme` 改用 MD3 动态取色（Android 12+ `dynamicLightColorScheme` / `dynamicDarkColorScheme` 壁纸取色，低版本回退 M3 基线 `lightColorScheme` / `darkColorScheme`）；删除 v2 的 `EchoPalette` 写死色板，颜色一律取 `MaterialTheme.colorScheme.*`；`EchoType` 改为 M3 无衬线字阶（display / headline / title / body / small + 等宽 eyebrow）
- **背板 `EchoBackdrop`**（`ui/glass/Backdrop.kt`）：MD3 `surface` + 3 个淡色团（primary / tertiary / secondary，alpha 0.10–0.16）+ 极淡斜纹，为玻璃折射提供内容；与玻璃背景层共用 `drawEchoScene`
- **液态玻璃容器**（`ui/glass/Glass.kt`）：`GlassParams`、`GlassDefaults` 四档预设（card / navBar / dialog / chip）、`GlassSurface`（背景层按绝对位置平移重画场景后折射 / 磨砂 / 半透明；叠层 tint + 高光 + 1dp 描边；content 不参与折射）
- **AGSL 着色器**（`assets/shaders/liquid_glass.agsl`）：圆角矩形 SDF + `circleMap` 边缘折射 + depth + 7 次色散采样 + 12 点 frost 模糊 + highlight + tint（API 33+ `RuntimeShader` + `RenderEffect.createRuntimeShaderEffect`）
- **降级链**：API 33+ RuntimeShader → API 31–32 `Modifier.blur(16.dp)` 磨砂 → API 26–30 半透明 `surfaceContainer` + 描边；shader 读取 / 创建失败自动永久回退，不崩溃
- **组件库**（`EchoComponents.kt`）：9 个 `Echo*` 组件全部改用 M3 语义色；`EchoCard` / `EchoSection` 默认玻璃卡（`GlassDefaults.card`，24dp 圆角）
- **浮动玻璃导航 `EchoDock`**：底部 4 个等宽项 总览 / 试答 / 模型 / 设置（Material Icons），选中项 `secondaryContainer` 胶囊；`EchoDock` 使用 `GlassDefaults.navBar`
- **四屏换皮**：总览 / 试答 / 模型 / 设置统一换皮（逻辑与设置项全部保留），总览检查清单版本更新为 1.5.0
- **预览图**：`docs/ui-preview/v3/`（home / home-light / overview / playground / model / settings）

### 文档与依赖

- 重写 `docs/UI_DESIGN.md` 为 v3（设计来源、玻璃参数、着色器 uniform 与算法、降级链、组件与页面）
- 更新 `README.md`、`SPEC.md`（新增第 16 节 UI v3）、`docs/ARCHITECTURE.md` 至 1.5.0
- 未新增第三方依赖（沿用现有 Compose BOM / Material3 与系统 `android.graphics.RuntimeShader`）

## [1.4.0] - 2026-12-30

UI v2「纸墨 / EchoPaper」重设计 + bug 修复：暖纸底 `#F3EEE1`、衬线大标题、朱砂强调 `#C4492E`、圆角纸卡 22dp，底部深墨色胶囊 dock 4 tab（总览 / 试答 / 模型 / 设置）；新增 `HomeScreen.kt` 总览页与 `EchoComponents.kt` 组件库，`EchoTheme.kt` 重写，`PlaygroundScreen` / `ModelScreen` / `SettingsScreen` 全面换皮。版本 `1.4.0`（`versionCode = 9`）。

### UI 重设计（纸墨 EchoPaper）

- **设计系统「纸墨 / EchoPaper」**：暖纸底 `#F3EEE1`、衬线大标题、朱砂强调 `#C4492E`、圆角纸卡 22dp；底部深墨色胶囊 dock 4 tab（总览 / 试答 / 模型 / 设置）
- **新增 `HomeScreen.kt` 总览页**：今日回复、三格统计、当前方案、快捷入口、检查清单
- **全面换皮**：`PlaygroundScreen`、`ModelScreen`、`SettingsScreen` 改用 `EchoPageHeader` / `EchoCard` / `EchoSection`（可折叠）/ `EchoPill` / `EchoSwitchRow` / `EchoTextField` / `EchoSmallButton`，设置页全部原有功能保留
- **新增 UI 组件 `EchoComponents.kt`**、重写 `EchoTheme.kt`、`MainActivity` 新 dock
- **设计文档与预览图**：`docs/UI_DESIGN.md`；`docs/ui-preview/`（01-home.png、02-playground.png、03-model.png、04-settings.png、00-overview.png）

### bug 修复

- `UpdateChecker` 改读 prefs `update_repo`
- `EchoLog.upload` 读 prefs `log_upload_url`
- `VersionManager.install` 遇非 .apk 链接改走浏览器
- BYD 答题默认关闭改由 `hooks.quizEnabled` 控制（默认 false）+ 设置页开关
- 纯数字不再当噪声
- `EchoEntry` 扩展 hook 与宿主适配器同包共存不再 return
- `ChatViewFinder.activeSendLabels` 用 `HostSpec.sendLabels`
- `ConfigReader.warmUp` 后台预热
- `POST_NOTIFICATIONS` 权限
- `WeChatStorageHook` 类找不到可重试
- SILK 语音日志提示

### 变更

- 版本号 `1.4.0`（`versionCode = 9`）
- 底部导航由 3 tab 改为 4 tab 深墨色胶囊 dock（总览 / 试答 / 模型 / 设置）
- 设置页由纯列表改为可折叠 `EchoSection` 纸卡分组（全部原有功能保留）
- 新增 UI 设计文档 `docs/UI_DESIGN.md` 与预览图 `docs/ui-preview/`
- 测试命令保持不变

## [1.3.0] - 2026-12-30

M9 真实 hook 与远程协助：微信朋友圈真实 hook（`hook:wechat` 的 `WeChatMomentsHook`）、BYD 安全打卡宿主 hook 与金币任务扩展（`hook:extras`）、远程协助 / 屏幕共享（relay 新接口 + App `ScreenShareService` + `AssistAccessibilityService` 命令执行）、聊天记录云同步（`hook:common` 的 `HistorySync`）、微信版本一键安装（`VersionManager.install`）。版本 `1.3.0`（`versionCode = 8`）。

### 新增

- **微信朋友圈真实 hook（`hook:wechat`，`WeChatMomentsHook`）**：
  - 自动进入：在 LauncherUI 点击「发现」→「朋友圈」进入朋友圈页
  - 自动刷新：hook `ImproveSnsTimelineUI.onResume`，滚动到顶部并触发刷新
  - 隐藏访客：「谁看过我 / 访客」视图设为 `GONE`
  - 禁止视频自动播放：hook `OnlineVideoView` / `SnsOnlineVideoActivity`
  - 自动评论：对命中关键词 / 监控联系人的动态点击评论并填入评论文本
  - 由 `WeChatAdapter.install` 调用安装
- **BYD 安全打卡宿主 hook + 金币任务（`hook:extras`）**：
  - `BydQuizExtraHook`：WebView 注入 / 原版机制等价（按原版包名与机制）
  - `HongguoTaskExtraHook`（`com.phoenix.read`）、`TomatoTaskExtraHook`（`com.dragon.read`）
  - 在 `ExtraHooks.all` 注册；全部最佳努力 + `runCatching`
- **远程协助 / 屏幕共享**：
  - `relay` 新增 `PUT /assist/frame`、`GET /assist/frame`、`POST /assist/cmd`、`GET /assist/cmd?since=`、`PUT /history/{id}`、`GET /history/{id}`
  - App 新增 `ScreenShareService`：`MediaProjection` + `ImageReader` 每 1.5s 取帧，JPEG 后 `PUT` 到 `${assist_url}/assist/frame`，前台服务
  - `AssistAccessibilityService` 轮询 `/assist/cmd`，执行 `back` / `home` / `tap` / `text`（`dispatchGesture` / `performGlobalAction` / `ACTION_SET_TEXT`）
  - `SettingsScreen` 新增「远程协助」区：`assist_url` 输入、开启屏幕共享、无障碍设置
  - `AndroidManifest.xml` 新增 `FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PROJECTION` 权限与 service 声明
- **聊天记录云同步（`hook:common`，`HistorySync`）**：
  - `HooksConfig` 新增 `historySyncUrl`（String，默认 `""`）
  - `HistorySync.maybeUpload`：把 `EchoStore` 的 `replyHistory` / `recallRecords` 最近 50 条 `PUT` 到 `${historySyncUrl}/history/{talker}`，60 秒节流；`ChatAutoReplyWatcher.onTick` 末尾调用
  - `SettingsScreen` 新增「聊天记录同步地址」输入框
- **微信版本一键安装（`VersionManager.install`）**：
  - `VersionManager.install(context, url, onResult)`：OkHttp 下载到 `cacheDir/update.apk` → `PackageInstaller` 会话安装；失败且有 root 时回退 `pm install -r -d`
  - `AndroidManifest.xml` 新增 `REQUEST_INSTALL_PACKAGES`
  - `SettingsScreen` 每个版本链接旁新增「下载并安装」按钮
- **版本号**：`1.3.0`（`versionCode = 8`）

### 变更

- 朋友圈工具由视图级（`MomentsTools`）升级为真实 hook（`WeChatMomentsHook`）：自动进入 / 自动刷新 / 隐藏访客 / 禁止视频自动播放 / 自动评论接入微信宿主
- `hook:extras` 新增 3 个扩展（`BydQuizExtraHook`、`HongguoTaskExtraHook`、`TomatoTaskExtraHook`），统一在 `ExtraHooks.all` 注册，全部最佳努力 + `runCatching`
- 远程协助由无障碍事件记录骨架升级为「屏幕帧上传 + 无障碍命令执行」：`ScreenShareService` + `AssistAccessibilityService` + relay `assist` 接口
- 聊天记录同步：`HistorySync.maybeUpload` 以 60 秒节流上传本机 `EchoStore` 的回复历史 / 撤回留档最近 50 条到用户自建 relay
- `VersionManager` 由「仅打开历史版本下载页」升级为「下载并安装」（`VersionManager.install`，支持 root 回退）
- 设置页新增「远程协助」「聊天记录同步地址」
- CI 测试命令保持不变（`:core:engine:test`；`relay` 测试为 `node relay/test.mjs`）

### 仍未包含（路线图）

- 金币任务为最佳努力实现，依赖宿主版本类名，宿主改版后可能失效
- 朋友圈自动评论在部分宿主版本可能降级为视图级（依赖宿主版本类名 / 方法名）
- 真机验证：所有 hook 点的类名 / 方法名需按目标版本验证（`WeChatMomentsHook`、`BydQuizExtraHook`、`HongguoTaskExtraHook`、`TomatoTaskExtraHook`）
- 聊天记录同步仅同步本机 `EchoStore` 的回复历史 / 撤回留档，**不含宿主原生聊天数据库**
- 远程协助依赖用户自建 relay，仅提供无障碍命令 + 屏幕帧，**无音频**

## [1.2.0] - 2026-12-30

M8 补齐版：路线 B 结构化消息读取与语音 ASR 落地（`hook:wechat` + `hook:common`），新增 `hook:extras` 模块提供 5 个其他 App 扩展，App 新增电话处理（`CallGuardReceiver`）、微信版本页（`VersionManager`）与本地答题库（`QuizBank`），设置页新增「电话处理」「微信版本」「答题库」区块。版本 `1.2.0`（`versionCode = 7`）。

### 新增

- **路线 B / 语音 ASR（`hook:wechat` + `hook:common`）**：
  - `WeChatStorageHook`（`hook:wechat`）：hook 微信消息存储类 `com.tencent.mm.storage.g9` 等，反射读取 `talker` / `content` / `type` / `isSend` / `imgPath`，记录最近一条对方消息与语音文件路径
  - `ChatText.Row.voicePath`：消息行新增语音文件路径字段
  - `ChatViewFinder` 新增 `structuredProvider` / `structuredVoicePath` / `lastVoicePath`：结构化消息优先，视图遍历兜底
  - `ChatReplyController`：支持 `[语音]` 占位符 —— `asr` 已配置时在主线程取语音文件路径 → 读字节 → `AsrService.transcribe` → `effectiveIncoming = "对方发来一段语音：<文字>"`，失败静默降级；新增 `regenerate` 参数（换一版：memory 追加「换个说法：别和常见写法重复」）
  - `ChatOverlay`：`showCard(..., onRegenerate)` 新增「换一版」按钮；新增 `showBar` 顶部细条（30dp，文案「✦ AI 回复」），与悬浮球同时显示，`hideAll` 一起移除
  - `ChatPageHooks`：聊天页同时显示细条与悬浮球
- **其他 App 扩展（新模块 `hook:extras`）**：
  - `ExtraHook` 接口 + `ExtraHooks.forPackage` 分发
  - 5 个扩展：七猫 `com.kmxs.reader`（本地会员 / 跳开屏广告）、番茄 `com.dragon.read`（`PrivilegeManager.isVip`）、番茄畅听 `com.xs.fm`、盐言故事 `com.zhihu.vip.android`（允许截图）、多邻国 `com.duolingo`（Max 会员）
  - `EchoEntry` 对扩展包优先分发；`xposed_scope` 加入 5 个扩展包名
- **App（M8）**：
  - `core/config`：`HooksConfig` 新增 `autoAnswerCall`（Boolean，默认 `false`）、`autoHangupCall`（Boolean，默认 `false`）
  - `CallGuardReceiver`：监听 `PHONE_STATE`，支持来电通知、自动接听、自动挂断（权限 `READ_PHONE_STATE` / `ANSWER_PHONE_CALLS`；Android 9+ 支持挂断）
  - `VersionManager`：微信 4 个豌豆荚历史版本页链接，用浏览器打开，不内置 APK
  - `QuizBank` + `assets/quiz_bank.json`：示例安全题 ≥8 条，用 `QuizMatcher` 匹配
  - `SettingsScreen` 新增「电话处理」「微信版本」「答题库」区块；「关于」文案更新为「版本 1.2.0 · 补齐版」
- **版本号**：`1.2.0`（`versionCode = 7`）

### 变更

- 微信消息读取：路线 B 结构化读取（`WeChatStorageHook`）优先，视图链路兜底；语音消息可经 `AsrService` 转写后进入回复生成
- 回复卡片新增「换一版」；聊天页新增顶部 30dp 细条「✦ AI 回复」（`showBar`），`hideAll` 一并移除
- `EchoEntry` 先分发 `hook:extras` 扩展包，再分发 9 个聊天宿主
- 设置页新增「电话处理」「微信版本」「答题库」；「关于」文案更新
- 支持范围新增 5 个扩展包（`xposed_scope` 共 14 项）
- CI 测试命令保持不变（`:core:engine:test` 已包含 `QuizMatcherTest`；`relay` 测试为 `node relay/test.mjs`）

### 仍未包含（路线图）

- 朋友圈自动评论 / 自动进入 / 禁止视频自动播放 / 隐藏访客的真实 hook
- 聊天记录云同步（`CloudSync` 仍只备份 / 恢复配置 JSON）
- 完整远程协助 / 屏幕共享（仅 `AssistAccessibilityService` 无障碍骨架）
- BYD 安全打卡的宿主 hook（仅 `QuizMatcher` 匹配引擎 + 本地 `quiz_bank.json` 题库）
- 其他 App 扩展的「金币任务自动领」
- 微信版本一键安装（`VersionManager` 只提供下载页链接，不内置 APK）
- 各宿主类名 / talker key 需真机按版本验证

## [1.1.0] - 2026-12-30

M7 扩展工具与云备份：配置扩展，`hook:common` 补齐自动打招呼 / 群答疑 / 手动打字风格采集 / 撤回提示改写 / 朋友圈工具（视图级），`hook:hosts` 新增抖音极速版（9 宿主），App 新增「自动互动」「朋友圈工具」「平台版本」「日志上传」「云备份」，`relay` 增加备份与日志接口，新增 Magisk 三模块、答题匹配引擎 `QuizMatcher` 与无障碍骨架。版本 `1.1.0`（`versionCode = 6`）。

### 新增

- **配置扩展**：
  - `MomentsConfig` 新增 `monitorContacts`（List\<String\>，默认 `[]`）、`autoEnter`（Boolean，默认 `false`）、`disableVideoAutoplay`（Boolean，默认 `false`）
  - `HooksConfig` 新增 `greetText`（String，默认 `""`）、`groupQa`（Boolean，默认 `false`）
  - `HostSpec` 新增 `supportsAutoGreet`（Boolean，默认 `false`；`MomoSpec` 为 `true`）
- **`hook:common` 补齐**：
  - `SentTracker`：记录我方发送的文本；`ChatReplyController` 发送成功后调用 `SentTracker.record`
  - `ChatReplyController`：群聊且 `hooks.groupQa = true` 时，在 memory 追加群答疑提示
  - `ChatAutoReplyWatcher`：采集手动打字的 fromMe 文本为风格样本（跳过 `SentTracker` 记录的自动发送文本）；撤回留档 toast 带原内容
  - `ChatPageHooks`：自动打招呼（`spec.supportsAutoGreet && hooks.autoGreet && hooks.greetText` 非空，每个 talker 一次）；接入 `MomentsTools`
  - `MomentsTools`（视图级）：关键词过滤 / 去广告隐藏 feed 行、监控联系人 toast、`autoRefresh` 滚到顶部；`autoEnter` / `disableVideoAutoplay` / `autoComment` 以注释说明与宿主版本相关、未实现
  - `RecallNoticeHook`：hook `TextView.setText`，把「撤回了一条消息」改写为「撤回了一条消息（原内容：…）」，原内容取 10 分钟内最近一条 `RecallRecord`
- **`hook:hosts` 与分发**：
  - 新增 `DouyinLiteAdapter`（`com.ss.android.ugc.aweme.lite`，抖音极速版）
  - `MomoSpec` 设 `supportsAutoGreet = true`
  - `EchoEntry` 分发 9 个宿主；`ConfigKeys.HOST_PACKAGES` 与 `xposed_scope` 加入抖音极速版
- **App（M7）**：
  - `SettingsScreen` 新增：
    - 「自动互动」：`autoGreet` / `greetText` / `groupQa`
    - 「朋友圈工具」：`autoRefresh` / `hideAds` / `hideVisitor` / `autoComment` / `autoEnter` / `disableVideoAutoplay` / 关键词过滤 / 监控联系人
    - 「平台版本」：9 个宿主安装版本 + 打开应用详情
    - 「日志上传」：`EchoLog.upload`（`UPLOAD_URL` 为占位常量）
    - 「云备份」：`CloudSync.backup` / `CloudSync.restore`，备份服务器地址存 SharedPreferences `backup_url`
  - `CloudSync`：`PUT <url>/backup/echoreply` 备份、`GET <url>/backup/echoreply` 恢复
  - `EchoLog.upload`：把本机日志上传到 `UPLOAD_URL`（占位，未替换前不生效）
  - 设置页「关于」文案更新为「版本 1.1.0 · 扩展工具」
- **`relay` 备份与日志接口**：
  - `PUT /backup/{id}` / `GET /backup/{id}`：备份写入 / 读取，存储目录 `BACKUP_DIR`，id 校验 `[A-Za-z0-9_-]{1,64}`
  - `POST /log`：日志追加到 `LOG_DIR` 下的按天文件
  - `relay/test.mjs` 补充对应测试覆盖
- **Magisk 模块（`magisk/`）**：
  - `magisk/echoreply_keepalive`：开机自动授权（deviceidle 白名单、appops、电池优化、通知使用权 / 无障碍写入）
  - `magisk/echoreply_hide`：denylist 移出宿主 + resetprop 基础隐藏
  - `magisk/echoreply_tablet`：resetprop 平板属性
  - `scripts/make_magisk_modules.py` 生成 `dist/echoreply_keepalive.zip` / `dist/echoreply_hide.zip` / `dist/echoreply_tablet.zip`
- **答题匹配引擎（`core:engine`）**：
  - `QuizMatcher`：normalize + 匹配打分（完全匹配 100、包含 60、关键词命中每个 +10 最多 40）
  - `QuizMatcherTest`（≥8 个用例）
- **无障碍骨架（`app`）**：
  - `app/src/main/java/dev/echoreply/app/assist/AssistAccessibilityService.kt`（仅记录事件，不自动操作）+ `res/xml/accessibility_config.xml` + Manifest 声明
- **版本号**：`1.1.0`（`versionCode = 6`）

### 变更

- 宿主侧回复生成：群聊 + `hooks.groupQa` 开启时在 memory 追加群答疑提示
- 风格学习：宿主侧新增手动打字采集（`ChatAutoReplyWatcher` 读取 fromMe 文本，跳过 `SentTracker` 记录的自动发送）
- 防撤回：撤回提示改写为带原内容（`RecallNoticeHook`），留档 toast 同样带原内容
- 朋友圈工具进入视图级实现（`MomentsTools`），`autoEnter` / `disableVideoAutoplay` / `autoComment` 仍为占位配置
- 设置页新增「自动互动」「朋友圈工具」「平台版本」「日志上传」「云备份」；「关于」文案更新
- 支持宿主由 8 个增至 9 个（新增抖音极速版）
- CI 测试命令保持不变（`:core:engine:test` 已包含 `QuizMatcherTest`；`relay` 测试为 `node relay/test.mjs`）

### 仍未包含（路线图）

- 结构化消息读取（路线 B，按宿主版本 hook 存储类）
- 宿主侧语音消息 ASR（视图路线拿不到音频字节）
- 朋友圈自动评论 / 自动进入 / 禁止视频自动播放的真实 hook（当前仅配置与注释说明）
- 微信版本一键降级（无 APK 源）
- 电话接听 / 挂断 / 通话 WebSocket 接入
- 完整远程协助 / 屏幕共享（当前仅有无障碍事件记录骨架）
- BYD 安全打卡的宿主 hook（当前仅提供 `QuizMatcher` 匹配引擎）
- 聊天记录云同步（当前 `CloudSync` 只备份 / 恢复配置 JSON）
- 其他 App 扩展（七猫 / 番茄 / 多邻国 / 知乎 本地会员、金币任务）

## [1.0.0] - 2026-12-30

M6 多模态与工具：`core:llm` / `core:engine` 接入视觉识别与语音转写，App 新增「数据与工具」（配置导入导出、今日用量、日志、检查更新、保活与权限、支持平台），宿主侧接入图片识别。版本 `1.0.0`（`versionCode = 5`）。

### 新增

- **多模态客户端（`core:llm`）**：
  - `VisionClient` / `VisionClientFactory`：支持三种视觉协议 —— OpenAI 兼容 `image_url`、Anthropic `image` block、Gemini `inline_data`，按 endpoint 自动识别
  - `AsrClient` / `AsrClientFactory`：OpenAI 兼容 multipart `/audio/transcriptions`
- **多模态服务（`core:engine`）**：
  - `VisionService.describe(config, imageBase64, mime, prompt)`
  - `AsrService.transcribe(config, audio, filename, mime)`
  - 单元测试 `MultimodalTest`：用 JDK `HttpServer` mock 上游，覆盖三种视觉协议 + ASR + 未配置报错
- **App（M6）**：
  - `ModelScreen` 增加「视觉识别」「语音识别」配置段（`enabled` / `endpoint` / `key` / `name`）
  - `SettingsScreen` 增加「数据与工具」：
    - 配置导出 / 导入（剪贴板 + `AlertDialog`）
    - 今日用量（`EchoStore.usageToday()`）
    - 日志（`EchoLog.read` / `EchoLog.clear`，可复制到剪贴板）
    - 检查更新（`UpdateChecker`，GitHub Releases API；仓库常量当前为占位 `echoreply/echoreply`）
    - 保活与权限（忽略电池优化 / 应用详情 / 通知使用权 / 无障碍设置）
    - 支持平台（8 个宿主 → 应用详情页）
  - `EchoRepo`：保存时发送 `dev.echoreply.action.CONFIG_CHANGED` 广播；新增 `exportJson()` / `importJson()`
  - `EchoStore.addUsage()` / `usageToday()`：写入 `usage.json`，保留 30 天
  - `EchoLog`：日志文件 `filesDir/echoreply-log.txt`，超过 200KB 时截断后保留 100KB
  - `UpdateChecker`：GitHub Releases API 检查更新
- **宿主侧图片识别（`hook:common`）**：
  - `ChatViewFinder.lastIncomingRow()`、`lastImageBase64(activity, maxSide = 768)`：从对方消息的 `ImageView` 取 `BitmapDrawable` → 缩放 → JPEG 80 → Base64
  - `ChatReplyController`：遇到 `[图片]` / `[照片]` / `[Image]` 占位符且 `vision` 已配置时，主线程取图 → `VisionService.describe` → `effectiveIncoming = "对方发来一张图片：<描述>"` 并加入 memory；失败静默降级
- **版本号**：`1.0.0`（`versionCode = 5`）；设置页「关于」文案更新为「版本 1.0.0 · 多模态与工具」

### 变更

- 宿主侧图片消息不再只以占位符文本进入提示词：`vision` 已配置时先经视觉模型转写为文字描述，再生成回复
- 设置页新增「数据与工具」区，承载配置导出 / 导入、今日用量、日志、检查更新、保活与权限、支持平台
- `EchoRepo` 保存配置后发送 `CONFIG_CHANGED` 广播（此前仅定义常量）
- CI 测试命令保持不变（`:core:engine:test` 已包含 `MultimodalTest`）

### 未包含（路线图）

- 结构化消息读取（路线 B，按宿主版本 hook 存储类）
- 语音消息在宿主侧的 ASR 接入（视图路线拿不到音频字节）
- 朋友圈工具 / 自动评论 / 自动打招呼的宿主 hook
- 微信版本管理（只做平台列表与应用详情跳转，不内置安装包）
- 各宿主类名 / talker key 需真机按版本微调
- 更新检查的 GitHub 仓库常量为占位，发布前需替换为实际仓库

## [0.4.0] - 2026-12-30

M5 多宿主适配：抽出通用视图型宿主适配框架 `hook:common`，`hook:wechat` 收敛为薄适配器，新增 `hook:hosts`（7 个宿主适配器），`EchoEntry` 分发 8 个宿主。

### 新增

- **`hook:common` 模块（通用视图型宿主适配框架）**：
  - `HostSpec`：宿主描述（`packageName` / `displayName` / `chatActivities` / `chatActivityContains` / `chatFragments` / `talkerKeys` / `sendLabels` / `groupSuffix` / `officialPrefix`）
  - `ChatText`：噪声过滤 / `cleanText` / `pickLastIncoming`（替代原 `MessageExtractor`）
  - `ChatPageState`、`ChatPageHooks`：泛化 `Activity.onResume` / `onPause` 识别聊天页 + talker 解析 + scope + 悬浮球 + watcher 启停
  - `ChatViewFinder`、`ChatOverlay`、`ChatReplyController`、`ChatAutoReplyWatcher`、`AutoReplyGate`、`RecallDiff`
  - `ViewHostAdapter`：抽象基类，实现 `HostAdapter`
- **`hook:hosts` 模块**：7 个宿主适配器 `QQAdapter`、`WeWorkAdapter`、`MomoAdapter`、`DouyinAdapter`、`SoulAdapter`、`XhsAdapter`、`TantanAdapter`（各自 `XxxSpec`）
- **`EchoEntry` 分发 8 个宿主**：微信 + QQ / 企业微信 / 陌陌 / 抖音 / Soul / 小红书 / 探探
- **单元测试迁移**：`ChatTextTest`（16）、`AutoReplyGateTest`（11）、`RecallDiffTest`（12）从 `hook:wechat` 迁到 `hook:common`；`WeChatTargetsTest`（11）留在 `hook:wechat`

### 变更

- `hook:wechat` 重构为薄适配器：只保留 `WeChatTargets.kt`（`WeChatSpec`）与 `WeChatAdapter.kt`（`class WeChatAdapter : ViewHostAdapter(WeChatSpec.spec)`）
- 版本号升至 `0.4.0`（`versionCode = 4`）；设置页「关于」文案更新为「版本 0.4.0 · M5 多宿主适配」
- CI 测试命令加入 `:hook:common:testDebugUnitTest`（保留 `:core:data:testDebugUnitTest` 与 `:hook:wechat:testDebugUnitTest`）

### 删除

- 删除 `hook:qq` 模块（QQ 完整适配器移入 `hook:hosts`）
- 删除 `hook:wechat` 的旧运行时文件（`WeChatPage`、`ChatPageHooks`、`ViewFinder`、`MessageExtractor`、`ReplyOverlay`、`WeChatReplyController`、`AutoReplyWatcher`、`AutoReplyGate`、`RecallDiff`）及对应旧测试（`MessageExtractorTest` 等）

### 待办（下一里程碑）

- M3.1：结构化消息读取（路线 B）与图片 / 语音消息
- M6：识图 / ASR / 朋友圈工具 / 版本管理 / 保活 / 日志
- 各宿主类名 / talker key 为启发式配置，需按真机版本微调（`HostSpec`）

## [0.3.0] - 2026-12-30

M4 自动回复与个性化：长期记忆、风格学习、回复历史接入宿主链路，新增自动回复轮询与防撤回留档。

### 新增

- **长期记忆接入（`hook:wechat` + `core:data`）**：
  - 宿主进程直接使用 `EchoStore` 读写记忆；`WeChatReplyController` 生成时把 `store.memories(talker).map { it.text }` 与 `store.styleSamples().map { it.text }` 传入 `ReplyEngine.generate(...)`
  - 回复卡片新增「记入记忆」按钮：`ReplyOverlay.showCard(..., onRemember = ...)` → `store.addMemory(talker, incoming)`
- **风格学习**：用户通过卡片「发送」或 `WeChatAdapter.sendMessage` 成功发送后，`store.addStyleSample(text)` 记录表达样本；自动发送不记录
- **回复历史**：每次生成成功调用 `store.addReplyRecord(ReplyRecord(talker, incoming, candidates.map { it.text }, now))`
- **自动回复（`AutoReplyWatcher`，`hook:wechat`）**：
  - 聊天页 `onResume` 启动、`onPause` 停止（`AutoReplyWatcher.start` / `stop`）；每 2500ms 在主线程轮询 `ViewFinder.collectRows` + `MessageExtractor.pickLastIncoming`
  - `AutoReplyGate`（纯 Kotlin）：`shouldReply` / `markHandled` / `markSent` / `reset`；同一条不重复、已发文本不触发、默认 3000ms 冷却
  - `cfg.reply.autoSend = true` 时 `WeChatReplyController.requestReply(..., auto = true, onAutoSent = ...)` 生成后回主线程直接 `ViewFinder.send` 首条候选，并在 `onAutoSent` 回调里 `gate.markSent`
- **防撤回留档**：
  - `AutoReplyWatcher.onTick` 维护 `prevIncoming` 快照；`RecallDiff.recalled(prevIncoming, rows)`（纯 Kotlin）仅在出现含「撤回」的系统提示行且当前 incoming 非空时，返回上一快照里消失的 incoming 文本
  - `hooks.antiRecall` 或 `hooks.recallArchive` 开启时命中后 `EchoStore.addRecall(RecallRecord(talker, "other", text, now))`（多条以换行合并）并 toast「对方撤回了一条消息（已留档）」
- **单元测试**：`AutoReplyGateTest`、`RecallDiffTest`（`hook:wechat` 单元测试）

### 变更

- 版本号升至 `0.3.0`（`versionCode = 3`）
- 回复卡片新增「记入记忆」动作；设置页「关于」文案更新为「版本 0.3.0 · M4 自动回复/记忆/防撤回」

### 待办（下一里程碑）

- M5：QQ 等其余宿主完整实现（`hook:qq` 目前为骨架）
- M6：识图 / ASR / 朋友圈工具 / 版本管理 / 保活 / 日志

## [0.2.0] - 2026-12-30

M3 微信适配器（Android/Xposed 运行时）落地，抽出共享回复引擎，新增 QQ 适配器骨架（M5 占位）。

### 新增

- **微信适配器（M3，`hook:wechat`）**：
  - `WeChatPage`：聊天页状态（会话 id、群聊 / 公众号、显示名、最后一条对方消息）
  - `ChatPageHooks`：hook `Activity.onResume` / `onPause` 识别聊天页，并从 `Intent` 读取 talker
  - `ViewFinder`：EditText / 发送按钮 / 聊天列表视图遍历与消息行提取
  - `MessageExtractor`：噪声过滤（时间戳、系统提示等）+ 取最后一条 incoming 消息
  - `ReplyOverlay`：悬浮球 + 回复卡片（复制 / 填入 / 发送）
  - `WeChatReplyController`：后台线程读配置 → `ReplyEngine` → 主线程弹卡片
  - `WeChatAdapter`：完整实现 `chatContext` / `fillInput` / `sendMessage` / `showReplyUi`
  - `WeChatTargets`：聊天页类名、群聊 / 公众号、发送按钮判定
- **`core:engine`**：`ReplyEngine`（配置 + 消息 → 候选回复），App 与宿主适配器共用同一生成链路；新增单元测试 `ReplyEngineTest`
- **`hook:api` 的 `ConfigReader`**：Provider 优先 → 宿主 external files 缓存 → 内存缓存 20 秒
- **`hook:qq` 模块骨架**：`QQAdapter`（M5 实现 QQ 聊天页识别、消息读取、回复卡片、填入 / 发送）
- App「试一句」页改为调用 `ReplyEngine`

### 变更

- `EchoEntry` 的宿主分发新增 `"com.tencent.mobileqq" -> QQAdapter()`
- 单元测试命令补充 `:core:engine:test`、`:hook:wechat:testDebugUnitTest`

### 待办（下一里程碑）

- M4：自动回复、长期记忆、风格学习、防撤回留档
- M5：QQ 适配器完整实现（`hook:qq` 目前为骨架）；其余宿主适配器
- M6：识图 / ASR / 朋友圈工具 / 版本管理 / 保活 / 日志

## [0.1.0] - 2026-12-30

M1 骨架（可编译、可安装、可配置模型并对话；宿主 hook 仅骨架）。

### 新增

- 多模块工程：`app` / `core:config` / `core:prompt` / `core:llm` / `core:data` / `hook:api` / `hook:wechat` / `stubs:xposed`
- Jetpack Compose（Material 3）三页 UI：**试一句** / **模型** / **设置**
- 配置 schema v1（`model / vision / asr / reply / hooks / privacy`）+ `ConfigCodec` 编解码
- 配置通道：`content://dev.echoreply.config/active`（query 返回 JSON，call("state") 返回本地状态；按调用方包名校验，仅本应用与 8 个宿主可读），兜底缓存文件 `echoreply-config.json`
- 模型客户端：OpenAI 兼容（SSE 流式）、Anthropic Messages（SSE）、Gemini generateContent
- 服务商预设：DeepSeek、通义千问、Kimi、OpenAI、Claude、Gemini、智谱、硅基流动、火山方舟、百度千帆、腾讯混元、MiniMax、OpenRouter、自定义
- 提示词引擎：`PromptBuilder`（人设 / 语气 / 四策略 / 记忆 / 风格示例）+ `ResponseParser`（JSON 优先、按行回退）
- 本地存储：`EchoStore`（记忆 / 风格 / 撤回留档 / 回复历史，JSON 文件，仅本机）
- Xposed 入口 `EchoEntry` + `HostAdapter` 接口 + `WeChatAdapter` 骨架（`assets/xposed_init`）
- 可选自建转发 `relay/`（Node，零依赖，OpenAI 兼容，支持流式 / 鉴权 / 每日限额）
- 单元测试：`ResponseParserTest`、`PromptBuilderTest`、`ConfigCodecTest`
- 开源文档：`SPEC.md`、`docs/ARCHITECTURE.md`、`README.md`、`PRIVACY.md`、`CONTRIBUTING.md`、`LICENSE`（GPL-3.0）
- CI（GitHub Actions）与 `scripts/provenance_check.py` 来源自检

### 待办（下一里程碑）

- M2：模型层完善（超时/重试/取消/用量统计）、配置导入导出
- M3：微信适配器（聊天页识别、消息读取、回复卡片、填入/发送）
- M4：自动回复、长期记忆、风格学习、防撤回留档
- M5：其余宿主适配器
- M6：识图 / ASR / 朋友圈工具 / 版本管理 / 保活 / 日志
