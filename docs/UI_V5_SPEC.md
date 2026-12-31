# EchoReply UI v5 — 设计系统版（Design Systems Edition，与 v4「简洁版」二选一）

> 用户要求：再做一版，按 6 条设计系统要求实现，供与 v4（LSPosed 风格干净白卡 + 毛玻璃导航）二选一。
> 包名：`dev.echoreply.app.ui.ds`；入口 `DsRoot(repo)`；通过 Gradle 属性 `-PuiVariant=ds` 切换（默认 `clean` = v4）。

## 六条要求 → 落点

| # | 设计系统 | 要求 | 本版实现 |
|---|---|---|---|
| 1 | **Apple HIG** | 安全区域规则 + 官方示例思路，一份代码适配手机/平板/电脑 | `DsRoot` 用 `BoxWithConstraints` 分三档：compact `<600dp`（底部 NavigationBar）、medium `600–839dp`（左侧 NavigationRail）、expanded `≥840dp`（NavigationRail + 内容最大宽度 960dp 居中）；所有内容用 `WindowInsets.safeDrawing` / `statusBarsPadding()` / `navigationBarsPadding()` 避开刘海、状态栏、手势条（安全区域）。 |
| 2 | **Material 3** | 参考官方邮件 App：按窗口尺寸自动适配内容排版 | 同一份 `when(tab)` 内容在 compact 用底部导航、medium/expanded 用 rail；expanded 内容限宽居中（阅读宽度）；`DsGrid` 列数随窗口宽度变化（见 6）。 |
| 3 | **Microsoft Fluent** | 按钮优先级：核心操作高亮，次要操作普通样式，复用项目已有组件 | `DsButton(kind = Primary / Secondary / Subtle / Danger)`：Primary 用 accent 实心高亮，Secondary 用中性描边，Subtle 文本按钮，Danger 危险操作；全站只此一套按钮组件。试答/模型/设置三屏直接复用已有 `PlaygroundScreen` / `ModelScreen` / `SettingsScreen`（不重写逻辑）。 |
| 4 | **IBM Carbon** | 后台表格批量操作：选中记录 → 弹出操作栏 | 新增「记录」页 `DsHistory`：表格（表头全选 + 每行 Checkbox + 列：类型/内容/时间）；选中 ≥1 行时顶部弹出**上下文操作栏**（`已选 N 项` + 复制 + 导出 + 取消），`AnimatedVisibility` 滑入。 |
| 5 | **Atlassian** | 多主题：色值来自 token 不写死；错误提示深浅色都清晰 | `DsTokens.kt` 定义 light/dark 两套语义色（`DsColors`：background/surface/border/text/textSecondary/accent/danger/dangerBg/dangerBorder/…），组件只引用 token；`DsTheme` 把 token 同时映射进 `MaterialTheme.colorScheme`（复用屏也吃 token）；`DsErrorBanner` / `DsStatusBanner` 用 danger/success token，深浅色对比度均 ≥ 4.5:1。 |
| 6 | **Ant Design** | 24 栅格响应式：电脑端等宽并排，移动端单列 | `DsGrid(items, spanLg, spanMd, spanXs)`：按窗口宽度取断点（xs <576 / sm <768 / md <992 / lg ≥992），lg 4 列（span 6）、md 2 列（span 12）、xs 1 列（span 24）；总览页 4 张统计卡用它排版。 |

## 文件

```
app/src/main/java/dev/echoreply/app/ui/ds/DsTokens.kt       ← DsColors（light/dark）+ LocalDsColors + DsTheme
app/src/main/java/dev/echoreply/app/ui/ds/DsComponents.kt   ← DsButton / DsCard / DsGrid / DsErrorBanner / DsStatusBanner / DsCheckbox / DsSectionTitle / DsPageTitle / DsChip
app/src/main/java/dev/echoreply/app/ui/ds/DsShell.kt        ← DsRoot(repo)：自适应导航（NavigationBar / NavigationRail）+ 安全区域 + 5 个目的地
app/src/main/java/dev/echoreply/app/ui/ds/DsHome.kt         ← 总览：状态横幅 + 24 栅格统计卡 + Fluent 按钮层级 + 最近记录
app/src/main/java/dev/echoreply/app/ui/ds/DsHistory.kt      ← 记录：Carbon 表格 + 批量选择 + 上下文操作栏
```

## 令牌（Atlassian 风格）

| token | light | dark |
|---|---|---|
| background | `#FFFFFF` | `#101214` |
| surface | `#FFFFFF` | `#161A1D` |
| surfaceRaised | `#FFFFFF` | `#1D2125` |
| surfaceSunken | `#F7F8F9` | `#0C0E10` |
| border | `#DCDFE4` | `#2C333A` |
| borderStrong | `#C1C7D0` | `#44546F` |
| text | `#172B4D` | `#DEE4EA` |
| textSecondary | `#44546F` | `#9FADBC` |
| textTertiary | `#6B778C` | `#738496` |
| accent | `#0C66E4` | `#579DFF` |
| accentSubtle | `#E9F2FF` | `#1C2B41` |
| onAccent | `#FFFFFF` | `#0B1220` |
| danger | `#C9372C` | `#FD9891` |
| dangerBg | `#FFECEB` | `#42221F` |
| dangerBorder | `#FFD5D2` | `#6E2B28` |
| success | `#22A06B` | `#7EE2B8` |
| successBg | `#DCFFF1` | `#1C3329` |
| warning | `#A54800` | `#F5CD47` |
| warningBg | `#FFF7D6` | `#332E1B` |

## 冻结 API

```kotlin
// DsTokens.kt
@Immutable data class DsColors(...)
val DsLightColors: DsColors
val DsDarkColors: DsColors
val LocalDsColors = staticCompositionLocalOf { DsLightColors }
@Composable fun DsTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit)
// DsTheme 内：CompositionLocalProvider(LocalDsColors provides colors) + MaterialTheme(colorScheme = 由 token 映射的 light/dark ColorScheme)

// DsComponents.kt
enum class DsButtonKind { Primary, Secondary, Subtle, Danger }
@Composable fun DsButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: DsButtonKind = DsButtonKind.Primary, enabled: Boolean = true, icon: ImageVector? = null)
@Composable fun DsCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit)
@Composable fun DsPageTitle(title: String, subtitle: String? = null)
@Composable fun DsSectionTitle(text: String)
@Composable fun DsStatusBanner(title: String, subtitle: String, tone: DsTone = DsTone.Accent, icon: ImageVector? = null, modifier: Modifier = Modifier)
enum class DsTone { Accent, Success, Warning, Danger }
@Composable fun DsErrorBanner(text: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null)
@Composable fun DsCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier)
@Composable fun <T> DsGrid(items: List<T>, modifier: Modifier = Modifier, spanLg: Int = 6, spanMd: Int = 12, spanSm: Int = 24, spanXs: Int = 24, gutter: Dp = 12.dp, content: @Composable (T) -> Unit)
// 24 栅格：lg(>=992dp) spanLg、md(>=768) spanMd、sm(>=576) spanSm、xs spanXs；每行 = 24/span 列等宽。

// DsShell.kt
@Composable fun DsRoot(repo: EchoRepo)
```

## 复用

- 试答/模型/设置三屏直接调用现有 `PlaygroundScreen(config, repo)` / `ModelScreen(config, repo)` / `SettingsScreen(config, repo)`（v4 版，已用 `MaterialTheme.colorScheme`，在 `DsTheme` 下自动吃 token 配色）。
- 总览 `DsHome(config, repo, onNavigate: (Int) -> Unit)`、记录 `DsHistory(config, repo)` 为新写。

## 约束

- 不写死色值（除 `Color.Transparent`）；所有颜色走 `LocalDsColors.current.*` 或 `MaterialTheme.colorScheme.*`。
- 不出现禁用词；不要 git commit；不要改 `core:*` / `hook:*`。
- 版本 1.6.0（与 v4 同版本号，用不同 APK 文件名区分）。
