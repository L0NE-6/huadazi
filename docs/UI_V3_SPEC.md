# EchoReply UI v3 — MD3 + 液态玻璃（实现契约）

> 2026-12-30。目标：把 EchoReply 的界面换成 **Material Design 3（动态取色 / 动态主题）+ 液态玻璃**，
> 背板（背景/表面）色直接沿用三个参考 APK（KernelSU / LSPosed / XRadiant）的 **MD3 动态色 surface**，
> 不再用 v2 的「纸墨」暖纸色。玻璃只用在「控件层」：底部导航、卡片、对话框、chip、FAB。

## 1. 背板色（来自三个参考 APK 的结论）

三个参考 APK 都使用 Material 3 动态取色（`DynamicMaterialExpressiveTheme` / `dynamicLightColorScheme` / `dynamicDarkColorScheme`）：

- **Android 12+**：`dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`（壁纸取色，Material You）
- **回退（< Android 12）**：Material 3 基线 `lightColorScheme()` / `darkColorScheme()`
  - light：`surface #FEF7FF`、`surfaceContainer #F3EDF7`、`surfaceContainerHigh #ECE6F0`、`onSurface #1D1B20`
  - dark：`surface #141218`、`surfaceContainer #211F26`、`surfaceContainerHigh #2B2930`、`onSurface #E6E1E5`

即：**背板 = MD3 的 neutral surface**（浅色近白 / 深色近黑），不是暖纸色。
`EchoBackdrop` 在 surface 上再叠 3 个很淡的 primary / tertiary / secondary 色团（alpha ≈ 0.10–0.16），
给玻璃提供可折射的内容，但不改变整体「中性背板」的观感。

## 2. 包与文件

```
app/src/main/assets/shaders/liquid_glass.agsl        ← 液态玻璃 AGSL（API 33+ RuntimeShader）
app/src/main/java/dev/echoreply/app/ui/glass/Glass.kt      ← GlassParams / GlassDefaults / GlassSurface / EchoBackdrop
app/src/main/java/dev/echoreply/app/ui/EchoTheme.kt        ← EchoTheme / EchoType（MD3 + dynamic color）
app/src/main/java/dev/echoreply/app/ui/EchoComponents.kt   ← 组件（基于 M3 + GlassSurface）
app/src/main/java/dev/echoreply/app/MainActivity.kt        ← 壳：EchoBackdrop + 玻璃底部导航 + 4 tab
app/src/main/java/dev/echoreply/app/ui/HomeScreen.kt       ← 总览
app/src/main/java/dev/echoreply/app/ui/PlaygroundScreen.kt ← 试答
app/src/main/java/dev/echoreply/app/ui/ModelScreen.kt      ← 模型
app/src/main/java/dev/echoreply/app/ui/SettingsScreen.kt   ← 设置
```

## 3. 冻结 API

### 3.1 `dev.echoreply.app.ui.glass`

```kotlin
data class GlassParams(
    val refractionHeight: Float = 26f,   // px，折射带宽度
    val refractionAmount: Float = 10f,   // px，折射位移
    val dispersion: Float = 0.35f,       // 色散 0..1
    val depth: Float = 0.35f,            // 深度 0..1
    val frost: Float = 0.35f,            // 0 液态 · 0.5 混合 · 1 磨砂
    val highlight: Float = 0.85f,        // 边缘高光
    val tintAlpha: Float = 0.10f,        // 着色（用 colorScheme.primary）
)

object GlassDefaults {
    val card: GlassParams      // 卡片：frost 0.4, refract 22/8, disp 0.25, depth 0.3
    val navBar: GlassParams    // 底部导航：frost 0.15, refract 30/14, disp 0.55, depth 0.45
    val dialog: GlassParams    // 对话框：frost 0.25, refract 26/12, disp 0.4, depth 0.4
    val chip: GlassParams      // chip / 小按钮：frost 0.5, refract 14/5, disp 0.15, depth 0.2
}

/** 全屏背景：MD3 surface + 3 个柔和色团（primary / tertiary / secondary）。放在页面最底层。 */
@Composable
fun EchoBackdrop(modifier: Modifier = Modifier)

/**
 * 液态玻璃容器。
 * - 背景层：把 EchoBackdrop 的同款绘制（按元素在窗口中的绝对位置平移）画进本层，
 *   再经 RuntimeShader 折射（API 33+）；API < 33 用 Modifier.blur 磨砂 / 半透明纯色降级。
 * - 叠层：tint（primary × tintAlpha）+ 1dp 描边（outlineVariant）+ 顶部高光。
 * - content 在玻璃之上，不参与折射（保证文字清晰）。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    params: GlassParams = GlassDefaults.card,
    content: @Composable BoxScope.() -> Unit,
)
```

实现要点：
- `EchoBackdrop` 与玻璃背景层必须用**同一个绘制函数**（如 `DrawScope.drawEchoScene(scheme, sceneSize, time)`），
  玻璃层通过 `onGloballyPositioned { origin = it.positionInRoot() }` 得到自身在窗口中的位置，
  在 `drawBehind` 里 `translate(-origin.x, -origin.y)` 后画同一场景 → 视觉上与真背景连续。
- 场景尺寸用 `LocalWindowInfo.current.containerSize`（Compose UI 1.8 可用）或 `LocalDensity` 推算，注意容错（0 时回退 1080×2400）。
- RuntimeShader：
  - `remember { RuntimeShader(agslText) }`（从 `assets/shaders/liquid_glass.agsl` 读取，失败返回 null）
  - `RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()`
  - 在 `Modifier.graphicsLayer { renderEffect = effect; clip = true; shape = shape }` 上应用（API 33+）。
  - 每次尺寸/参数变化时 `shader.setFloatUniform(...)`；参数：`size (w,h)`、`cornerRadii (r,r,r,r)`、`refractionHeight`、`refractionAmount`、`depthEffect`、`chromaticAberration`、`frost`、`highlight`、`tint (r,g,b,a)`。
- 降级：
  - API 31–32：背景层 `Modifier.blur(16.dp, BlurredEdgeTreatment(shape))` + tint + 描边。
  - API 26–30：背景层直接画半透明 `surfaceContainer` + 描边 + 高光渐变。
  - 任何异常（shader 编译失败等）→ runCatching 回退到半透明方案，不允许崩。
- AGSL 源码在 `app/src/main/assets/shaders/liquid_glass.agsl`，参考 `design_refs/liquid_glass_shaders/LiquidGlassLensDispersion.agsl`（只读参考，重写为带 `frost / highlight / tint` 的版本）。

### 3.2 `dev.echoreply.app.ui`（EchoTheme.kt）

```kotlin
object EchoType {
    val display: TextStyle   // headlineLarge 32sp / w600
    val headline: TextStyle  // titleLarge 22sp / w600
    val title: TextStyle     // titleMedium 16sp / w600
    val body: TextStyle      // bodyMedium 14sp
    val small: TextStyle     // bodySmall 12sp
    val eyebrow: TextStyle   // labelMedium 11sp + letterSpacing 1.2sp（用 onSurfaceVariant 色，不要写死颜色）
}

@Composable
fun EchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
)
```
- 动态色：`Build.VERSION.SDK_INT >= 31 && dynamicColor` → `dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`；否则 M3 基线 `lightColorScheme()` / `darkColorScheme()`。
- Typography 用 M3 默认字体（SansSerif），按 `EchoType` 覆盖 display/headline/title/body/label 映射。
- **不要**再导出 `EchoPalette`（旧「纸墨」色板删除）。

### 3.3 `dev.echoreply.app.ui`（EchoComponents.kt）—— 签名与 v2 保持一致，便于屏幕复用

```kotlin
@Composable fun EchoPageHeader(eyebrow: String, title: String, subtitle: String? = null)
@Composable fun EchoCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, glass: Boolean = true, content: @Composable ColumnScope.() -> Unit)
@Composable fun EchoPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)
@Composable fun EchoSection(title: String, caption: String = "", defaultExpanded: Boolean = false, content: @Composable ColumnScope.() -> Unit)
@Composable fun EchoStat(value: String, label: String, modifier: Modifier = Modifier)
@Composable fun EchoSwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit)
@Composable fun EchoSmallButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false)
@Composable fun EchoDivider()
@Composable fun EchoTextField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, singleLine: Boolean = true, placeholder: String? = null, minLines: Int = 1, supportingText: String? = null)
```
- 所有颜色一律取 `MaterialTheme.colorScheme.*`（`primary`、`onPrimary`、`primaryContainer`、`onPrimaryContainer`、`secondaryContainer`、`onSecondaryContainer`、`surface`、`surfaceContainer*`、`onSurface`、`onSurfaceVariant`、`outline`、`outlineVariant`、`error` …），**不得写死色值**。
- `EchoCard`：`glass=true` 时用 `GlassSurface(shape = RoundedCornerShape(24.dp), params = GlassDefaults.card)` 包住 `Column(Modifier.padding(16.dp), content=content)`；`glass=false` 时用 M3 `Surface(shape, color = colorScheme.surfaceContainerLow)`。
- `EchoSection`：可折叠，标题行 + `＋/－`（或 `ExpandMore/ExpandLess` 文字），展开时显示 content；外层用 `EchoCard`。
- `EchoPill`：选中 `primary` 底 `onPrimary` 字；未选 `outline` 描边 + `onSurfaceVariant` 字；`RoundedCornerShape(999.dp)`。
- `EchoSmallButton`：primary=true → `Button(colors = primary/onPrimary)`；false → `OutlinedButton`。
- `EchoTextField`：`OutlinedTextField`，`focusedBorderColor = primary`，`unfocusedBorderColor = outline`，圆角 12dp。

### 3.4 `MainActivity.kt`

- `EchoRoot(repo)`：`Box(Modifier.fillMaxSize()) { EchoBackdrop(Modifier.matchParentSize()); Scaffold(containerColor = Color.Transparent, bottomBar = { EchoDock(tab) { tab = it } }) { padding -> ... } }`
- `EchoDock`：**浮动玻璃导航栏**——`Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp))` 内放 `GlassSurface(shape = RoundedCornerShape(28.dp), params = GlassDefaults.navBar, modifier = Modifier.fillMaxWidth())`，里面 Row 4 个等宽项：`总览 / 试答 / 模型 / 设置`，图标用 Material Icons（`Icons.Rounded.Home` 等，需要 `material-icons-extended`？没有该依赖 → 用文字符号或 `Icons.Default.*` 中已有的：`Icons.Default.Home`、`Icons.Default.Edit`、`Icons.Default.Settings`、`Icons.Default.Star` 等，`androidx.compose.material.icons.Icons` 在 material3 依赖里可用）。
  - 选中项：`secondaryContainer` 胶囊底 + `onSecondaryContainer` 图标文字；未选 `onSurfaceVariant`。
- 4 个 tab 内容：`HomeScreen(config, repo, onNavigate = { tab = it })`、`PlaygroundScreen(config, repo)`、`ModelScreen(config, repo)`、`SettingsScreen(config, repo)`。
- 内容区 `Box(Modifier.fillMaxSize().padding(padding))`。

### 3.5 屏幕

- `HomeScreen(config: EchoConfig, repo: EchoRepo, onNavigate: (Int) -> Unit)`：总览页，用 `EchoPageHeader`、`EchoCard`（glass）、`EchoStat`、`EchoSmallButton`；文案可沿用 v2（"把想说的话，先在这里回一遍。" 等），色值全用 colorScheme。
- `PlaygroundScreen` / `ModelScreen` / `SettingsScreen`：**逻辑一字不改**，只换皮肤：
  - 去掉 `EchoPalette.*` / `EchoType` 里写死颜色的用法，改用 `MaterialTheme.colorScheme.*`；
  - `EchoCard` 默认 glass，`EchoSection` 折叠卡保持；
  - Settings 全部 11 个分组、32 个 state、保存逻辑、Dialog、新增字段（quizEnabled / logUploadUrl / updateRepo / apkDirectUrl）全部保留。

## 4. 硬约束

- 不得出现禁用词（`scripts/provenance_check.py` 必须 `[OK]`）。
- 不得写死颜色（除透明/黑白遮罩外）。
- minSdk 26：所有 API 33+ 用法必须做版本判断 + 降级。
- 不要 git commit；不要改 `core:*`、`hook:*`、`relay/`。
- 版本号升到 1.5.0（versionCode 10）。
