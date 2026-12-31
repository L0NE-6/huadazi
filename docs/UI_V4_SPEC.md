# EchoReply UI v4 — 干净留白 + 毛玻璃导航（按用户截图整改）

> 参考截图：LSPosed 2.2.x、KernelSU 3.3.x（浅色：浅灰底 + 纯白圆角卡片 + 大标题 + 底部浮动胶囊导航，选中项才展开文字）、
> 以及某社区 App 的底部毛玻璃导航（选中项胶囊展开、背景模糊、切换有动效）。
> 用户原话：「太花里胡哨了，参考这几张」——去掉彩色色团/玻璃卡片，只保留「毛玻璃导航」。

## 1. 视觉基准（照截图）

| 项 | 浅色 | 深色 |
|---|---|---|
| 页面底色 | `#F5F5F7` | `#0E0F11` |
| 卡片 | `#FFFFFF`，圆角 20dp，无描边、极轻阴影 | `#1C1C1F` |
| 主文字 | `#111114` | `#ECECEE` |
| 次文字 | `#6B6B72` | `#9A9AA0` |
| 分组标签 | 13sp、`#8A8A90`，在卡片上方 | 同 |
| 大标题 | 30–32sp Bold，左上角，直接放在底色上（**无顶栏底色**） | 同 |
| 强调色 | 沿用 MD3 动态取色（Android 12+ 壁纸取色；回退 M3 基线）的 `primary` | 同 |
| 列表行 | 图标 + 标题(16sp) + 副标题(13sp 灰) + 尾部（Switch / 箭头 / 值），同卡内行间 1px 分隔线 | 同 |

**禁止**：彩色渐变色团背景、卡片上玻璃/折射、花哨描边。玻璃只用于**导航**（底部胶囊 + 右侧竖轨）。

## 2. 六条硬性要求（用户原文）

1. **透明顶栏**：去掉实心底色，导航融入背景（大标题直接印在页面底色上，内容可滚到其下；不要 Surface/Scaffold 顶栏底色）。
2. **当前项展开文字**：底部导航选中项展开为「图标 + 名称」的胶囊；未选中项只显示图标。
3. **右侧竖轨菜单**：宽屏（`maxWidth >= 600.dp`）时导航改为**右侧竖向图标轨**（浮在右侧），主区域完整留给内容。
4. **图标菜单配大标题**：竖轨只留图标；页面顶部用醒目大标题告诉用户当前位置。
5. **图标轨加悬停提示**：鼠标/触控笔悬停竖轨图标时，在图标左侧弹出名称提示（tooltip）。
6. **菜单旁放快捷操作**：在导航旁放常用动作（新建试答、导出配置）：宽屏放在竖轨左侧的快捷按钮列；窄屏放在页头右上角的小图标按钮。

## 3. 结构

```
MainActivity.kt
  EchoRoot(repo)
    BoxWithConstraints
      wide = maxWidth >= 600.dp
      ┌ 内容区（记录到 GraphicsLayer，供导航毛玻璃采样）
      │   Box(Modifier.fillMaxSize().padding(bottom = if(wide) 0 else 84.dp, end = if(wide) 80.dp else 0.dp)
      │       .statusBarsPadding().drawWithContent { 记录 mainLayer / blurLayer; drawLayer(mainLayer) })
      │       when(tab) { Home / Playground / Model / Settings }
      ├ if (!wide) EchoBottomBar(tab, onSelect, blurLayer)     // 浮动毛玻璃胶囊
      └ if (wide)  EchoRail(tab, onSelect, blurLayer) + EchoQuickActions(...)  // 右侧竖轨 + 快捷操作
```

### 3.1 `ui/nav/EchoNav.kt`（新建）

```kotlin
package dev.echoreply.app.ui.nav

@Composable fun EchoBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    blurLayer: GraphicsLayer?,      // 由 MainActivity 录制的内容层（API 31+ 可 blur），null 时用半透明降级
    modifier: Modifier = Modifier,
)

@Composable fun EchoRail(
    selected: Int,
    onSelect: (Int) -> Unit,
    blurLayer: GraphicsLayer?,
    modifier: Modifier = Modifier,
)

@Composable fun EchoQuickActions(
    onNewReply: () -> Unit,
    onExport: () -> Unit,
    vertical: Boolean,
    modifier: Modifier = Modifier,
)
```

- 四个入口：总览 `Icons.Default.Home` / 试答 `Icons.Default.Edit` / 模型 `Icons.Default.Star` / 设置 `Icons.Default.Settings`，文案「总览 / 试答 / 模型 / 设置」。
- **EchoBottomBar**：居中浮动胶囊（`Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 10.dp)`），高度约 60dp，圆角 999dp。
  - 毛玻璃：`Modifier.drawBehind { clipPath(pillPath) { drawLayer(blurLayer) } }`（API 31+ 且 blurLayer 非空，blurLayer 已在 MainActivity 设 `renderEffect = BlurEffect(28dp, 28dp, TileMode.Clamp)`）；再叠 `surface.copy(alpha = 0.72f)` 半透明底 + 1dp `outlineVariant` 描边 + 轻阴影。
  - 选中项：`Row`（icon 22dp + 8dp 间距 + 名称 `labelMedium`），背景 `secondaryContainer` 圆角 999dp，**宽度/透明度用 `animateDpAsState` / `animateFloatAsState`（spring）**；未选中：只有 icon（`IconButton` 或 40dp 点击区）。
  - 选中项切换时胶囊宽度平滑变化（用 `Modifier.animateContentSize()` 或对每个 item 用 `animateDpAsState`）。
  - 整个胶囊进入时淡入 + 上滑（`AnimatedVisibility` 或 `animateFloatAsState`）。
- **EchoRail**：右侧浮动竖轨（`Modifier.align(Alignment.CenterEnd).padding(end = 10.dp).width(64.dp)`），圆角 32dp，毛玻璃同 BottomBar（同一个 `blurLayer`）；4 个图标上下排列（每个 48dp 点击区），选中项背景 `secondaryContainer` 圆形/胶囊 + 图标 `onSecondaryContainer`。
  - **悬停提示**：`Modifier.hoverable(interactionSource)` + `collectIsHoveredAsState()`；悬停时在图标**左侧**显示一个小浮层（`Popup` 或绝对定位的 `Box`）：`Surface(shape = RoundedCornerShape(10.dp), color = inverseSurface)` 内 `Text(name, color = inverseOnSurface, style = labelMedium)`，带 `AnimatedVisibility` 淡入。
- **EchoQuickActions**：两个圆形/胶囊小按钮：`新建`（`Icons.Default.Add`，回调 `onNewReply` → 切到试答 tab）与 `导出`（`Icons.Default.Share` 或 `Icons.Default.Save`，回调 `onExport` → 导出配置 JSON 到剪贴板并 toast）。宽屏时 `vertical = true` 放在竖轨**左侧**（`Alignment.CenterEnd` 再 `padding(end = 84.dp)`），窄屏时 `vertical = false` 放在页头右上（由 MainActivity 叠加在内容区右上角，`statusBarsPadding().padding(top = 8.dp, end = 12.dp)`）。

### 3.2 `MainActivity.kt`（重写）

- `EchoTheme { EchoRoot(repo) }`。
- `EchoRoot`：
  - `val config by repo.config.collectAsState()`、`var tab by remember { mutableIntStateOf(0) }`
  - `val mainLayer = rememberGraphicsLayer()`、`val blurLayer = rememberGraphicsLayer()`
  - `if (Build.VERSION.SDK_INT >= 31) blurLayer.renderEffect = BlurEffect(28.dp.toPx(), 28.dp.toPx(), TileMode.Clamp)`（用 `with(LocalDensity.current)`）
  - `BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))`
  - 内容区 `Box(Modifier.fillMaxSize().padding(bottom = if (wide) 0.dp else 84.dp, end = if (wide) 78.dp else 0.dp).statusBarsPadding().drawWithContent { mainLayer.record { this@drawWithContent.drawContent() }; blurLayer.record { this@drawWithContent.drawContent() }; drawLayer(mainLayer) }) { when(tab){...} }`
    - 注意：`blurLayer.record { ... }` 只在 `Build.VERSION.SDK_INT >= 31` 时录制。
    - 注意：`drawWithContent` 里 `record` 的 lambda 接收者是 `GraphicsLayerScope`，里面调用 `this@drawWithContent.drawContent()` 要写对（参考：`mainLayer.record { this@drawWithContent.drawContent() }` 在 `DrawScope.drawWithContent` 里可用，Compose 官方示例即如此）。
  - 窄屏：`EchoBottomBar(tab, { tab = it }, blurLayer, Modifier.align(Alignment.BottomCenter))` + 页头右上 `EchoQuickActions(onNewReply = { tab = 1 }, onExport = { exportToClipboard(ctx, repo) }, vertical = false, Modifier.align(Alignment.TopEnd))`
  - 宽屏：`EchoRail(tab, { tab = it }, blurLayer, Modifier.align(Alignment.CenterEnd))` + `EchoQuickActions(..., vertical = true, Modifier.align(Alignment.CenterEnd).padding(end = 82.dp))`
  - `exportToClipboard(ctx, repo)`：`repo.exportJson()` → `ClipboardManager.setPrimaryClip(ClipData.newPlainText("echoreply-config", json))` → `Toast`「配置已复制到剪贴板」。
- 不要用 `Scaffold`（无顶栏底色，无 bottomBar 槽）。

### 3.3 `EchoTheme.kt`（改）

- 保留动态取色（`dynamicLightColorScheme` / `dynamicDarkColorScheme`，API 31+；否则 `lightColorScheme()` / `darkColorScheme()`）。
- **覆盖中性色为截图配色**（保留 primary/secondary/tertiary/error 等动态色）：
  - light：`background = #F5F5F7`、`surface = #FFFFFF`、`surfaceContainerLowest = #FFFFFF`、`surfaceContainerLow = #FFFFFF`、`surfaceContainer = #FFFFFF`、`surfaceContainerHigh = #F2F2F5`、`surfaceContainerHighest = #E9E9EE`、`onSurface = #111114`、`onSurfaceVariant = #6B6B72`、`onBackground = #111114`、`outline = #C9C9CF`、`outlineVariant = #E4E4E9`
  - dark：`background = #0E0F11`、`surface = #1C1C1F`、`surfaceContainerLowest = #141416`、`surfaceContainerLow = #1C1C1F`、`surfaceContainer = #1C1C1F`、`surfaceContainerHigh = #252528`、`surfaceContainerHighest = #2E2E32`、`onSurface = #ECECEE`、`onSurfaceVariant = #9A9AA0`、`onBackground = #ECECEE`、`outline = #55555C`、`outlineVariant = #33333A`
- `EchoType`：`display` 30sp Bold（大标题）；`headline` 22sp SemiBold；`title` 16sp SemiBold；`body` 15sp；`small` 13sp；`eyebrow` 12sp、`onSurfaceVariant`（不要写死颜色）。
- 新增 `EchoType.sectionLabel`（13sp，`onSurfaceVariant`）可选。

### 3.4 `EchoComponents.kt`（改）

保持 9 个函数签名不变（`EchoPageHeader/EchoCard/EchoPill/EchoSection/EchoStat/EchoSwitchRow/EchoSmallButton/EchoDivider/EchoTextField`），只换外观：
- `EchoPageHeader(eyebrow, title, subtitle)`：eyebrow 改成 12sp `onSurfaceVariant`（无小横线）；title 30sp Bold `onSurface`；subtitle 13sp `onSurfaceVariant`。
- `EchoCard`：**纯白卡片**（`Surface(shape = RoundedCornerShape(20.dp), color = colorScheme.surface, tonalElevation = 0.dp, shadowElevation = 0.5.dp)`），padding 16dp；`glass` 参数保留但忽略（不再用玻璃）。
- `EchoSwitchRow`：标题 16sp + 副标题 13sp 灰 + 右侧 Switch；行高 56dp 左右；可选 `EchoDivider` 在行间。
- `EchoSection`：保留可折叠（标题行 16sp + caption 13sp 灰 + ＋/－），外层 EchoCard。
- `EchoPill`：选中 `primary` 底 `onPrimary`；未选透明 + 1dp `outlineVariant` 边。
- `EchoSmallButton`：primary → `Button` primary；否则 `OutlinedButton`。
- `EchoTextField`：圆角 14dp、`focusedBorderColor = primary`、`unfocusedBorderColor = outline`。
- `EchoStat`：数值 `EchoType.display`、标签 `EchoType.small`。

### 3.5 `HomeScreen.kt`（改）

按 KernelSU 首页结构：
- 大标题「EchoReply」+ 副标题「本地优先 · BYOK · 开源」（`EchoPageHeader`）。
- **状态卡**（类似「工作中」绿卡）：`EchoCard` 内 `Row`：左侧 Column（状态文字「已就绪」或「未配置模型」、`今日回复 N 次`、`支持宿主 15 个`），右侧大号 `✓`/`!` 图标（`colorScheme.primary`），背景用 `primaryContainer`（把 `EchoCard` 换成 `Surface(color = colorScheme.primaryContainer, shape = 20dp)` 自定义）。
- 分组标签「快捷入口」+ 卡片：3 行（去试答 / 配置模型 / 打开设置），每行左图标 + 标题 + 右箭头 `›`。
- 分组标签「当前方案」+ 卡片：人设 / 自动发送 / 生效范围 三行（label + value）。
- 分组标签「检查」+ 卡片：模型 Key 已配置 / 支持宿主 15 个 / 版本 1.5.0 三行。
- 外层 `padding(horizontal = 20.dp, vertical = 14.dp)`（**不要** bottom=96，外壳负责留白）；`verticalScroll`。

### 3.6 `PlaygroundScreen.kt` / `ModelScreen.kt` / `SettingsScreen.kt`（改）

- 去掉底部 96dp 留白 → `padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp)`（外壳已留出导航空间）。
- 颜色继续用 `MaterialTheme.colorScheme.*`；逻辑一律不动。
- `SettingsScreen`：尽量贴近 LSPosed 设置页：分组用「小号灰标签 + 白卡片」；行用 `EchoSwitchRow` / 自定义 Row。可保留 `EchoSection` 折叠，但视觉上要像截图那样干净。
- `PlaygroundScreen`：结果卡改成白卡片；策略 pill 保留。
- `ModelScreen`：服务商 chips 保留；字段用 `EchoTextField`（Key 用 `PasswordVisualTransformation` 的 OutlinedTextField）。

## 4. 验收

- 编译通过；148 单测通过；`provenance_check.py` `[OK]`。
- 无彩色色团背景、无卡片玻璃；底部导航是毛玻璃胶囊且选中项展开文字、有动画；宽屏右侧竖轨 + 悬停提示 + 快捷操作。
- 版本 1.6.0（versionCode 11）。
