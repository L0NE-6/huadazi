package dev.echoreply.app.ui.v7b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.Strategy
import dev.echoreply.core.prompt.StylePresets

/** v7b 版本号（与 app/build.gradle.kts 的 versionName 1.6.0 对齐）。 */
private const val V7B_VERSION: String = "1.6.0"

/** 快捷入口数据：图标 + 标题 + 说明 + 目标 tab 下标。 */
private data class V7BQuickEntry(
    val icon: ImageVector,
    val title: String,
    val desc: String,
    val tab: Int,
)

/**
 * v7b 总览页（移动端网页风）。
 *
 * 结构：
 * - 顶部 hero：与内容同色的整块底色，背景延伸到状态栏后面（[statusBarsPadding] 只给内容让位），
 *   让状态栏自然承接页面主色；壳层在顶边再叠一条 4dp 同色细条，页面一开始滚动就撤除。
 * - 卡片列表（9 张）：今日回复、当前模型、回复语气、候选与发送、当前方案、快捷入口、
 *   滚动提示、添加到主屏幕（PWA）、版本信息——内容足够长，向下滚 / 向上滚都能触发底栏收放。
 * - 滚动：自己持有 [rememberLazyListState] + [rememberCollapseState]，把 [CollapseState]
 *   通过 [onCollapseState] 交给壳层驱动 [V7BBottomBar]；滚动位置变化通过 [onScrolled]
 *   通知壳层撤除顶边细条；[topTick] 变化（轻点当前 tab）时平滑回到顶部。
 * - 底部留白：`V7BBarRoom + 导航栏安全区`，最后一张卡不被浮动底栏压住。
 *
 * 「添加到主屏幕」卡片的 manifest 详情是就地展开的（放回文档流、随列表滚动），
 * 不用固定全屏遮罩，也不留任何 opacity=0 的全屏层——对应站点「遮罩放回文档流内 /
 * 不用的全屏层用 visibility:hidden」两条取色细节。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun V7BHome(
    config: EchoConfig,
    repo: EchoRepo,
    onNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onScrolled: (Boolean) -> Unit = {},
    onCollapseState: (CollapseState) -> Unit = {},
    topTick: Int = 0,
) {
    val ctx = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val dark = LocalV7BDarkTheme.current
    val heroColor = if (dark) V7BPalette.DarkHero else V7BPalette.LightHero

    // 滚动与收放状态：每个 tab 自己管自己的滚动，总览页用 LazyColumn + rememberCollapseState
    val listState = rememberLazyListState()
    val collapse = rememberCollapseState(listState)
    LaunchedEffect(collapse) { onCollapseState(collapse) }

    val scrolled by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    LaunchedEffect(scrolled) { onScrolled(scrolled) }

    LaunchedEffect(topTick) {
        if (topTick > 0) listState.animateScrollToItem(0)
    }

    // 数据（与 v6c 总览同源，只读 EchoRepo 的配置 + 本地用量）
    val usage = remember(config.updatedAt) { EchoStore(ctx).usageToday() }
    val modelReady = config.model.key.isNotBlank() &&
        config.model.endpoint.isNotBlank() &&
        config.model.name.isNotBlank()
    val modelName = config.model.name.ifBlank { "未配置" }
    val endpoint = config.model.endpoint.ifBlank { "未配置接口地址" }
    val style = remember(config.reply.style) { StylePresets.byId(config.reply.style) }
    val strategyLabels = remember(config.reply.strategies) {
        config.reply.strategies.map { Strategy.from(it).label }
    }
    val scopeLabels = remember(config.reply.scope) {
        val list = mutableListOf<String>()
        if (config.reply.scope.privateChat) list.add("私聊")
        if (config.reply.scope.groupChat) list.add("群聊")
        if (config.reply.scope.official) list.add("公众号")
        if (list.isEmpty()) list.add("未启用")
        list.joinToString(" · ")
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomRoom = V7BBarRoom + navBottom

    var showManifest by remember { mutableStateOf(false) }

    val quickEntries = remember {
        listOf(
            V7BQuickEntry(Icons.Default.Edit, "去试答", "输入一句话，看它逐字浮现", 1),
            V7BQuickEntry(Icons.Default.Star, "配置模型", "接口、Key 与模型名", 2),
            V7BQuickEntry(Icons.Default.Settings, "打开设置", "回复语气、范围与钩子", 3),
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .v7bCollapseScroll(collapse),
        contentPadding = PaddingValues(bottom = bottomRoom),
    ) {
        // 1. Hero：底色延伸到状态栏后面（顶边衔接页面主色）
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroColor)
                    .statusBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    V7BAppIcon(size = 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = V7BPwa.SHORT_NAME,
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.weight(1f))
                    V7BPill(text = "v7b", highlighted = true)
                }
                Spacer(Modifier.height(20.dp))
                V7BPageHeader(
                    title = "话搭子",
                    eyebrow = "总览",
                    subtitle = "把想说的话，说得刚刚好。移动网页风：底栏随滚动收放，点击不留高亮，状态栏承接页面主色。",
                )
            }
        }

        // 2. 今日回复
        item(key = "today") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        V7BCardTitle("今日回复")
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = usage.toString(),
                                fontSize = 44.sp,
                                lineHeight = 46.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "次",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                    V7BPill(
                        text = if (modelReady) "已就绪" else "待配置",
                        highlighted = modelReady,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (usage > 0) {
                        "今天已经生成 $usage 条候选回复。"
                    } else {
                        "今天还没有回复记录，去「试答」生成第一条。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        // 3. 当前模型
        item(key = "model") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    V7BCardTitle("当前模型", modifier = Modifier.weight(1f))
                    V7BPill(text = if (modelReady) "可用" else "缺 Key", highlighted = modelReady)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = modelName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = endpoint,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 4. 回复语气
        item(key = "style") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                V7BCardTitle("回复语气")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = style.instruction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }

        // 5. 候选与发送
        item(key = "candidates") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                V7BCardTitle("候选与发送")
                Spacer(Modifier.height(6.dp))
                V7BInfoRow("候选数量", "${config.reply.candidates} 条")
                V7BSeparator()
                V7BInfoRow("自动发送", if (config.reply.autoSend) "开启" else "关闭")
                V7BSeparator()
                V7BInfoRow("流式输出", if (config.model.stream) "开启" else "关闭")
            }
        }

        // 6. 当前方案
        item(key = "plan") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                V7BCardTitle("当前方案")
                Spacer(Modifier.height(6.dp))
                V7BInfoRow("策略", strategyLabels.joinToString(" · ").ifBlank { "稳妥" })
                V7BSeparator()
                V7BInfoRow("场景范围", scopeLabels)
                V7BSeparator()
                V7BInfoRow("人设", config.reply.persona.ifBlank { "未设置" })
            }
        }

        // 7. 快捷入口
        item(key = "quick") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                V7BCardTitle(
                    text = "快捷入口",
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                )
                quickEntries.forEachIndexed { index, entry ->
                    V7BQuickRow(
                        icon = entry.icon,
                        title = entry.title,
                        desc = entry.desc,
                        onClick = { onNavigate(entry.tab) },
                    )
                    if (index != quickEntries.lastIndex) {
                        V7BSeparator(modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
        }

        // 8. 滚动收放说明（演示提示）
        item(key = "hint") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                V7BCardTitle("底栏随滚动收放")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "向下滚动超过 8dp：底栏收拢为屏幕正中的小胶囊，只保留当前项。\n" +
                        "向上滚动超过 8dp、回到顶部 48dp 内，或轻点胶囊：恢复完整形态。\n" +
                        "每次收起 / 展开等 280ms 动画走完（冷却 320ms）才响应反向切换。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    lineHeight = 22.sp,
                )
            }
        }

        // 9. PWA：添加到主屏幕（详情就地展开，放回文档流）
        item(key = "pwa") {
            V7BCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    V7BAppIcon(size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "添加到主屏幕",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "PWA · ${V7BPwa.SHORT_NAME} · ${V7BPwa.DISPLAY}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    V7BPill(text = "已就绪", highlighted = true)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "图标 512×512 实底无透明、short_name 不超过 12 字符、独立窗口启动、主题色随浅深切换。",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                V7BButton(
                    text = if (showManifest) "收起 manifest" else "查看 manifest",
                    onClick = { showManifest = !showManifest },
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (showManifest) {
                    val lines = V7BPwa.summaryLines(dark)
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.surface)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        lines.forEachIndexed { index, line ->
                            V7BInfoRow(label = line.first, value = line.second)
                            if (index != lines.lastIndex) {
                                V7BSeparator()
                            }
                        }
                    }
                }
            }
        }

        // 10. 版本收尾
        item(key = "version") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "话搭子 $V7B_VERSION",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "v7b · 移动网页风（Mobile Web）",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

/** 快捷入口行：无高亮点击；按下变深、悬停只在有鼠标时生效。 */
@Composable
private fun V7BQuickRow(
    icon: ImageVector,
    title: String,
    desc: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val mousePresent = LocalV7BMousePresent.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        pressed -> scheme.onSurface.copy(alpha = 0.06f)
        mousePresent && hovered -> scheme.onSurface.copy(alpha = 0.04f)
        else -> Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        V7BIconDisc(icon = icon, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = scheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
