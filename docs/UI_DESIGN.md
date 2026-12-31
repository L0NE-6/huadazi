# EchoReply UI v3 — MD3 + 液态玻璃

> 版本 1.5.0（`versionCode = 10`）。实现契约见 [`UI_V3_SPEC.md`](UI_V3_SPEC.md)；本文是设计说明。
> 上一版 v2「纸墨 / EchoPaper」已被取代，旧预览图保留在 `docs/ui-preview/` 供对照。

## 1. 设计来源

三个参考 APK（KernelSU / LSPosed / XRadiant）都使用 Material 3 动态取色（`DynamicMaterialExpressiveTheme`），背板色直接取 MD3 的 `surface` 色阶，而不是固定的暖纸色。v3 沿用这条路线：

- **Android 12+**：`dynamicLightColorScheme(context)` / `dynamicDarkColorScheme(context)`（壁纸取色，Material You）。
- **回退（Android 12 以下，或 `dynamicColor = false`）**：M3 基线 `lightColorScheme()` / `darkColorScheme()`。

| 角色 | 浅色 | 深色 |
| --- | --- | --- |
| `surface` | `#FEF7FF` | `#141218` |
| `surfaceContainer` | `#F3EDF7` | `#211F26` |
| `surfaceContainerHigh` | `#ECE6F0` | `#2B2930` |
| `onSurface` | `#1D1B20` | `#E6E1E5` |

玻璃与语义色全部从 `MaterialTheme.colorScheme.*` 取（`primary` / `onPrimary` / `primaryContainer` / `onPrimaryContainer` / `secondaryContainer` / `onSecondaryContainer` / `surfaceContainerLow` / `onSurface` / `onSurfaceVariant` / `outline` / `outlineVariant` / `error`），**不写死色值**（透明与白色高光遮罩除外）。动态取色打开后，强调色是壁纸派生的 `primary`，不再有 v2 固定的「朱砂」。

## 2. 玻璃原则

- **玻璃只用于控件层**：底部导航、卡片、对话框、chip、FAB。正文、表格、设置列表项、输入框一律用不透明 / 半不透明的 MD3 surface，保证可读性。
- **当前落地**：`EchoCard`（含 `EchoSection` 折叠卡）用 `GlassDefaults.card`；底部导航 `EchoDock` 用 `GlassDefaults.navBar`。`GlassDefaults.dialog` / `GlassDefaults.chip` 已定义并预留；当前对话框仍为 M3 `AlertDialog`，`EchoPill` 仍为实心 / 描边胶囊。
- **背板 `EchoBackdrop`**：MD3 `surface` + 3 个淡色团（`primary` 左上 0.22/0.26、`tertiary` 右上 0.82/0.30、`secondary` 底部居中 0.50/0.95；半径 `min(w,h) × 0.55`；alpha 深色 0.16 / 浅色 0.10）+ 极淡斜纹（`onSurface`，alpha 深 0.035 / 浅 0.028，共 27 条，斜率 0.6）。色团与斜纹给玻璃提供可折射的内容，整体仍保持「中性背板」观感。
- **连续性**：`EchoBackdrop` 与 `GlassSurface` 的背景层调用同一个 `DrawScope.drawEchoScene(scheme, sceneSize, time)`；玻璃层用 `onGloballyPositioned { positionInRoot() }` 取得自身在窗口中的位置，在 `drawBehind` 里 `translate(-origin.x, -origin.y)` 后重画同一场景，因此玻璃里折射出的内容与真实背景严格连续。
- **场景尺寸 `rememberEchoSceneSize()`**：`LocalWindowInfo.current.containerSize` → `displayMetrics` → 回退 1080×2400。

## 3. 液态玻璃参数

`GlassParams`（`ui/glass/Glass.kt`）：

| 参数 | 默认 | 含义 |
| --- | --- | --- |
| `refractionHeight` | 26f | 折射带宽度（px）：离边缘多近开始弯折 |
| `refractionAmount` | 10f | 折射位移（px） |
| `dispersion` | 0.35f | 色散 0–1 |
| `depth` | 0.35f | 深度 0–1：法线向中心混合，形成透镜厚度感 |
| `frost` | 0.35f | 0 纯液态 · 0.5 混合 · 1 磨砂 |
| `highlight` | 0.85f | 边缘高光 |
| `tintAlpha` | 0.10f | 着色（用 `colorScheme.primary`） |

`GlassDefaults` 四档（`highlight` / `tintAlpha` 均沿用默认值 0.85 / 0.10）：

| 档位 | refractionHeight / Amount | dispersion | depth | frost | 使用处 |
| --- | --- | --- | --- | --- | --- |
| `card` | 22 / 8 | 0.25 | 0.30 | 0.40 | `EchoCard` / `EchoSection` |
| `navBar` | 30 / 14 | 0.55 | 0.45 | 0.15 | `EchoDock` 浮动底部导航 |
| `dialog` | 26 / 12 | 0.40 | 0.40 | 0.25 | 预留（对话框） |
| `chip` | 14 / 5 | 0.15 | 0.20 | 0.50 | 预留（chip / 小按钮） |

## 4. 着色器（`assets/shaders/liquid_glass.agsl`）

AGSL，入口 `half4 main(float2 coord)`，经 `RenderEffect.createRuntimeShaderEffect(shader, "content")` 绑定本图层内容作为 `content` 输入，作用在 `Modifier.graphicsLayer { renderEffect = effect; shape; clip = true }` 上。

### 4.1 Uniform

| uniform | 类型 | 说明 |
| --- | --- | --- |
| `content` | shader | 本图层内容（`createRuntimeShaderEffect` 的输入名 `"content"`） |
| `size` | float2 | 图层尺寸（px） |
| `cornerRadii` | float4 | 四角圆角 `(tl, tr, bl, br)`（px），由 `radiusAt` 按象限选取 |
| `refractionHeight` | float | 折射带宽度（px） |
| `refractionAmount` | float | 折射位移（px） |
| `depthEffect` | float | 0–1，法线向中心混合 |
| `chromaticAberration` | float | 0–1，色散强度 |
| `frost` | float | 0–1，磨砂（0 液态 · 0.5 混合 · 1 磨砂） |
| `highlight` | float | 0–1，边缘高光 |
| `tint` | float4 | `rgb + alpha` 着色（`primary` 与 `tintAlpha`） |

`GlassSurface` 在图层尺寸 / 参数 / 主题色变化时重设全部 uniform 并重建 `RenderEffect`；`cornerRadii` 由 Compose `Shape`（`CornerBasedShape`）在像素空间提取，取不到时回退 24dp。

### 4.2 算法要点

1. **圆角矩形 SDF**：`sdRoundedRect(p, halfSize, radius)`（负值在内部）；`gradSdRoundedRect` 给出指向外侧的法线；`radiusAt` 按所在象限取 `cornerRadii`。
2. **边缘折射**：`edge = max(-sd, 0)`，仅在 `edge < refractionHeight` 的带宽内折射；`f = 1 - edge / band`，`d = circleMap(f) × refractionAmount`（`circleMap(x) = 1 - sqrt(1 - x²)`，贴边位移最大）；中心区取原坐标。
3. **深度**：`grad = normalize(gradSdRoundedRect(..., min(radius × 1.5, maxRadius)) + depthEffect × normalize(centeredCoord))`，`refractedCoord = coord + d × grad`。
4. **色散**：`dispersionIntensity = chromaticAberration × (centeredCoord.x × centeredCoord.y) / (halfSize.x × halfSize.y)`（对角最强、十字方向为 0）；`dispersedCoord = d × grad × dispersionIntensity`；带内做 **7 次分通道采样**（红 / 橙 / 黄 / 绿 / 青 / 蓝 / 紫，权重归一化），色散为 0 时退化为单次采样。
5. **frost**：12 点环形采样模糊（角度 `i·π/6`，半径 `(6 + frost × 26) × (0.35 + 0.65 × fract(i × 0.3819))`），按 `frost` 与折射结果线性混合。
6. **tint**：`c3` 与 `tint.rgb` 按 `tint.a` 混合。
7. **highlight**：`rim = smoothstep(2.6, 0, edge) × highlight`；`topLight = 0.35 + 0.65 × max(grad.y, 0)`；叠加 `white × rim × (0.18 + 0.5 × topLight)`，顶光更亮。
8. 输出 `half4(r, g, b, 1.0)`。

Compose 侧叠层（不占 uniform）：`primary × tintAlpha` 着色、上半部白色高光渐变（0.18 × highlight）、1dp `outlineVariant` 描边。

## 5. 降级链

`minSdk = 26`，所有 API 33+ 用法均做版本判断：

| 条件 | 背景层 | 叠层 | 效果 |
| --- | --- | --- | --- |
| API 33+ 且 shader 可用 | `graphicsLayer { renderEffect = RuntimeShader; shape; clip }` | tint + 高光 + 描边 | 液态玻璃（折射 + 色散 + 霜） |
| API 31–32 | `Modifier.blur(16.dp, BlurredEdgeTreatment(shape))` | tint + 高光 + 描边 | 磨砂玻璃 |
| API 26–30 / shader 不可用或创建失败 | 原样绘制场景 | `surfaceContainer` 55% 遮罩 + tint + 高光 + 描边 | 半透明纯色 |

- shader 从 assets 读取 / `RuntimeShader(...)` 构造失败、或 `createRuntimeShaderEffect` 失败 → `shaderFailed = true` 永久降级到半透明方案，不崩溃。
- 所有 shader 路径与绘制均包在 `runCatching` 中。

## 6. 组件

`EchoComponents.kt` 提供 9 个 `Echo*` 组件，`ui/glass/` 提供 `GlassSurface` 与 `EchoBackdrop`：

| 组件 | 说明 |
| --- | --- |
| `EchoPageHeader(eyebrow, title, subtitle?)` | 页眉：等宽 eyebrow（`primary`）+ display 大标题（`onSurface`）+ small 副标题（`onSurfaceVariant`） |
| `EchoCard(modifier, onClick?, glass = true, content)` | 卡片：`glass = true` 用 `GlassSurface(24dp, GlassDefaults.card)`；`glass = false` 用 M3 `Surface(surfaceContainerLow)`；内边距 16dp，可点 |
| `EchoPill(text, selected, onClick, modifier)` | 胶囊选项：999dp；选中 `primary` / `onPrimary`，未选透明底 + `outlineVariant` 描边 + `onSurfaceVariant` 字 |
| `EchoSection(title, caption, defaultExpanded, content)` | 可折叠玻璃卡：标题行 + ＋/－，用于设置页分组 |
| `EchoStat(value, label, modifier)` | 大数字统计：display 数值 + small 说明 |
| `EchoSwitchRow(title, subtitle?, checked, onChange)` | 开关行 + M3 `Switch` |
| `EchoSmallButton(text, onClick, modifier, primary = false)` | `primary = true` → `Button(primary / onPrimary)`；否则 `OutlinedButton`（`outlineVariant`），14dp 圆角 |
| `EchoDivider()` | 1dp `outlineVariant` 分隔线 |
| `EchoTextField(value, onValueChange, label, ...)` | M3 `OutlinedTextField`：12dp 圆角，聚焦 `primary` / 未聚焦 `outline` |
| `GlassSurface(modifier, shape = 24dp, params = card, content)` | 液态玻璃容器：背景层（折射）+ 叠层（tint / 高光 / 描边）+ content（不参与折射） |
| `EchoBackdrop(modifier)` | 全屏背景：`drawEchoScene`（`surface` + 3 色团 + 斜纹） |

`EchoTheme.kt` 的 `EchoType` 字体令牌：`display` 32sp / w600、`headline` 22sp / w600、`title` 16sp / w600、`body` 14sp、`small` 12sp、`eyebrow` 等宽 11sp + 1.2sp 字距；全部映射进 M3 `Typography`，颜色保持 `Color.Unspecified`。`EchoTheme` 只负责 `colorScheme`（动态取色 / 基线回退）与 `typography`。

## 7. 4 tab 结构与页面

`MainActivity` → `EchoRoot`：`Box { EchoBackdrop(matchParentSize); Scaffold(containerColor = Transparent, bottomBar = { EchoDock }) { padding -> 当前 tab 的屏幕 } }`。

**浮动玻璃导航 `EchoDock`**：`navigationBarsPadding()` + 水平 16dp / 垂直 10dp 外边距，`GlassSurface(28dp, GlassDefaults.navBar)`；4 个等宽项，选中项 `secondaryContainer` 胶囊（22dp）+ `onSecondaryContainer` 前景，未选 `onSurfaceVariant`。

| tab | 图标（Material Icons） | 屏幕 | 内容 |
| --- | --- | --- | --- |
| 总览 | `Icons.Default.Home` | `HomeScreen` | 页眉；今日回复大数字玻璃卡；三格统计（模型 / 语气 / 候选）；当前方案；快捷入口（去试答 / 配置模型 / 打开设置）；检查清单（版本 1.5.0） |
| 试答 | `Icons.Default.Edit` | `PlaygroundScreen` | 输入对方消息 → 生成候选回复；结果玻璃卡 + 策略胶囊 + 复制 |
| 模型 | `Icons.Default.Star` | `ModelScreen` | 服务商胶囊条；连接玻璃卡（接口地址 / API Key / 模型名 / 温度）；视觉识别、语音识别折叠玻璃卡 |
| 设置 | `Icons.Default.Settings` | `SettingsScreen` | 11 组可折叠玻璃卡（回复风格、互动与防护、朋友圈工具、电话处理、数据与工具、保活与权限、远程协助、平台版本、微信版本、答题库、关于），全部设置项与逻辑保留 |

## 8. 与 v2「纸墨」的区别

| 维度 | v2（1.4.0） | v3（1.5.0） |
| --- | --- | --- |
| 背板 | 暖纸 `#F3EEE1`（写死色值） | MD3 动态取色 `surface`（Android 12+ 壁纸取色；回退 `#FEF7FF` / `#141218`） |
| 强调色 | 朱砂 `#C4492E` + 青玉 / 金 | MD3 `primary`（随壁纸与明暗变化） |
| 字体 | 衬线大标题（`FontFamily.Serif`） | M3 无衬线字阶（`FontFamily.SansSerif`）+ 等宽 eyebrow |
| 卡片 | 22dp 不透明纸卡 | 24dp 液态玻璃 `GlassSurface`（API 33+ 折射 + 色散） |
| 底部导航 | 深墨不透明胶囊 `#1E2A25`，4 项 | 浮动玻璃导航（28dp，`GlassDefaults.navBar`），4 项 |
| 颜色来源 | `EchoPalette` 固定色板 | 全部取 `MaterialTheme.colorScheme.*`，不写死色值 |

## 9. 预览图

- **v3（当前）**：`docs/ui-preview/v3/` — `home.png`、`home-light.png`、`playground.png`、`model.png`、`settings.png`、`overview.png`（四屏拼图；由 `make_v3.py` 生成，双倍像素 780×1688）。
- **v2（历史存档）**：`docs/ui-preview/` — `00-overview.png`、`01-home.png`、`02-playground.png`、`03-model.png`、`04-settings.png`（由 `make_mockups.py` 生成）。
- **设计实验室**：`../md3_glass_site/`（MD3 × 液态玻璃可交互规范网站：五根支柱、着色器实验台、调色板、组件、适配与规范速查）。
