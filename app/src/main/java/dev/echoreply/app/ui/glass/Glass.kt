package dev.echoreply.app.ui.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * 液态玻璃参数（UI v3 冻结 API）。
 * `refractionHeight` / `refractionAmount` 单位均为 px，直接传给 AGSL uniform。
 */
data class GlassParams(
    val refractionHeight: Float = 26f,   // px，折射带宽度
    val refractionAmount: Float = 10f,   // px，折射位移
    val dispersion: Float = 0.35f,       // 色散 0..1
    val depth: Float = 0.35f,            // 深度 0..1
    val frost: Float = 0.35f,            // 0 液态 · 0.5 混合 · 1 磨砂
    val highlight: Float = 0.85f,        // 边缘高光
    val tintAlpha: Float = 0.10f,        // 着色（用 colorScheme.primary）
)

/** 四档玻璃预设（UI v3 冻结 API）。 */
object GlassDefaults {
    /** 卡片：frost 0.4, refract 22/8, disp 0.25, depth 0.3 */
    val card: GlassParams = GlassParams(
        refractionHeight = 22f,
        refractionAmount = 8f,
        dispersion = 0.25f,
        depth = 0.3f,
        frost = 0.4f,
    )

    /** 底部导航：frost 0.15, refract 30/14, disp 0.55, depth 0.45 */
    val navBar: GlassParams = GlassParams(
        refractionHeight = 30f,
        refractionAmount = 14f,
        dispersion = 0.55f,
        depth = 0.45f,
        frost = 0.15f,
    )

    /** 对话框：frost 0.25, refract 26/12, disp 0.4, depth 0.4 */
    val dialog: GlassParams = GlassParams(
        refractionHeight = 26f,
        refractionAmount = 12f,
        dispersion = 0.4f,
        depth = 0.4f,
        frost = 0.25f,
    )

    /** chip / 小按钮：frost 0.5, refract 14/5, disp 0.15, depth 0.2 */
    val chip: GlassParams = GlassParams(
        refractionHeight = 14f,
        refractionAmount = 5f,
        dispersion = 0.15f,
        depth = 0.2f,
        frost = 0.5f,
    )
}

private const val LIQUID_GLASS_ASSET = "shaders/liquid_glass.agsl"

private const val FALLBACK_RADIUS_DP = 24f

/** 四角圆角（px），顺序与 AGSL uniform `cornerRadii` = (tl, tr, bl, br) 一致。 */
private data class CornerRadii(val tl: Float, val tr: Float, val bl: Float, val br: Float)

/**
 * 从 assets 读取 AGSL 源码并构造 [RuntimeShader]。
 * API < 33 或任何失败（文件缺失 / 编译失败）返回 null，由调用方走降级路径。
 */
@Composable
internal fun rememberLiquidGlassShader(): RuntimeShader? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val source = context.assets.open(LIQUID_GLASS_ASSET).use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }
            RuntimeShader(source)
        }.getOrNull()
    }
}

/** 从 [Shape] 提取四角圆角（px）；取不到时回退 24dp。 */
private fun Shape.cornerRadiiPx(density: Density, layerSize: IntSize): CornerRadii {
    val fallback = with(density) { FALLBACK_RADIUS_DP.dp.toPx() }
    val rounded = this as? CornerBasedShape
        ?: return CornerRadii(fallback, fallback, fallback, fallback)
    return runCatching {
        val shapeSize = Size(layerSize.width.toFloat(), layerSize.height.toFloat())
        CornerRadii(
            tl = rounded.topStart.toPx(shapeSize, density),
            tr = rounded.topEnd.toPx(shapeSize, density),
            bl = rounded.bottomStart.toPx(shapeSize, density),
            br = rounded.bottomEnd.toPx(shapeSize, density),
        )
    }.getOrElse { CornerRadii(fallback, fallback, fallback, fallback) }
}

/**
 * 液态玻璃容器（UI v3 冻结 API）。
 *
 * 结构（外层 `Box(modifier)` 内三层）：
 * 1. **背景层**（`matchParentSize`，不参与测量）：用 [drawEchoScene] 按元素在窗口中的绝对位置平移绘制
 *    与 [EchoBackdrop] 同款的场景；API 33+ 经 RuntimeShader 折射，API 31–32 用 `Modifier.blur` 磨砂，
 *    其余情况原样绘制。
 * 2. **叠层**（`matchParentSize`）：tint（primary × tintAlpha）+ 顶部高光渐变（仅上半部）+
 *    1dp 描边（outlineVariant）；纯色降级时额外叠 `surfaceContainer` alpha 0.55 遮罩。
 * 3. **content**：正常参与布局（撑开高度），绘制在玻璃之上，不参与折射，保证文字清晰。
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    params: GlassParams = GlassDefaults.card,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sceneSize = rememberEchoSceneSize()
    val density = LocalDensity.current
    val shader = rememberLiquidGlassShader()
    val sdkInt = Build.VERSION.SDK_INT

    var origin by remember { mutableStateOf(Offset.Zero) }
    var layerSize by remember { mutableStateOf(IntSize.Zero) }
    var shaderFailed by remember { mutableStateOf(false) }

    val radii = remember(shape, density, layerSize) { shape.cornerRadiiPx(density, layerSize) }
    val tintColor = scheme.primary

    // 三条路径：Shader（API 33+ 且 shader 可用）→ Blur（API 31–32）→ Solid（API 26–30 或 shader 失败）。
    val useShader = sdkInt >= Build.VERSION_CODES.TIRAMISU && shader != null && !shaderFailed
    val useBlur = sdkInt >= Build.VERSION_CODES.S && sdkInt < Build.VERSION_CODES.TIRAMISU
    val useSolid = !useShader && !useBlur

    // 尺寸 / 参数 / 主题色变化时重设 uniform 并重建 RenderEffect（同一 shader 实例）。
    val effect: ComposeRenderEffect? = remember(useShader, shader, layerSize, params, radii, tintColor) {
        val activeShader = shader
        if (!useShader || activeShader == null || layerSize.width <= 0 || layerSize.height <= 0) {
            null
        } else {
            runCatching {
                activeShader.setFloatUniform("size", layerSize.width.toFloat(), layerSize.height.toFloat())
                activeShader.setFloatUniform("cornerRadii", radii.tl, radii.tr, radii.bl, radii.br)
                activeShader.setFloatUniform("refractionHeight", params.refractionHeight)
                activeShader.setFloatUniform("refractionAmount", params.refractionAmount)
                activeShader.setFloatUniform("depthEffect", params.depth)
                activeShader.setFloatUniform("chromaticAberration", params.dispersion)
                activeShader.setFloatUniform("frost", params.frost)
                activeShader.setFloatUniform("highlight", params.highlight)
                activeShader.setFloatUniform("tint", tintColor.red, tintColor.green, tintColor.blue, params.tintAlpha)
                AndroidRenderEffect
                    .createRuntimeShaderEffect(activeShader, "content")
                    .asComposeRenderEffect()
            }.getOrNull()
        }
    }

    // shader 路径创建 RenderEffect 失败 → 永久降级到半透明纯色，不再重试。
    if (useShader && layerSize.width > 0 && layerSize.height > 0 && effect == null) {
        SideEffect { shaderFailed = true }
    }

    Box(modifier = modifier) {
        // 1) 背景层：与 EchoBackdrop 同一场景，按元素绝对位置平移进本层，再折射 / 磨砂 / 原样。
        Box(
            modifier = Modifier
                .matchParentSize()
                .onSizeChanged { layerSize = it }
                .onGloballyPositioned { origin = it.positionInRoot() }
                .clip(shape)
                .then(
                    when {
                        useShader -> Modifier.graphicsLayer {
                            renderEffect = effect
                            this.shape = shape
                            clip = true
                        }
                        useBlur -> Modifier.blur(16.dp, BlurredEdgeTreatment(shape))
                        else -> Modifier
                    }
                )
                .drawBehind {
                    runCatching {
                        translate(-origin.x, -origin.y) {
                            drawEchoScene(scheme, sceneSize)
                        }
                    }
                }
        )

        // 2) 叠层：纯色降级遮罩 + tint + 顶部高光 + 1dp 描边。
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .drawBehind {
                    runCatching {
                        val w = size.width
                        val h = size.height
                        if (w > 0f && h > 0f) {
                            if (useSolid) {
                                drawRect(color = scheme.surfaceContainer.copy(alpha = 0.55f))
                            }
                            val tintA = params.tintAlpha.coerceIn(0f, 1f)
                            if (tintA > 0f) {
                                drawRect(color = scheme.primary.copy(alpha = tintA))
                            }
                            val highlightAmt = params.highlight.coerceIn(0f, 1f)
                            if (highlightAmt > 0f) {
                                val topHeight = h * 0.5f
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.18f * highlightAmt),
                                            Color.Transparent,
                                        ),
                                        startY = 0f,
                                        endY = topHeight,
                                    ),
                                    topLeft = Offset.Zero,
                                    size = Size(w, topHeight),
                                )
                            }
                            val outline = shape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                color = scheme.outlineVariant,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                }
        )

        // 3) 内容：正常参与布局（撑开 GlassSurface 高度），绘制在玻璃之上，不参与折射。
        content()
    }
}
