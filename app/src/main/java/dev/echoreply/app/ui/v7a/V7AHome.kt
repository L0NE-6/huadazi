@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package dev.echoreply.app.ui.v7a

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.echoreply.app.EchoRepo
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets
import kotlinx.coroutines.launch

/** 版本号（与 app/build.gradle.kts 的 versionName 1.6.0 对齐）。 */
private const val V7A_VERSION: String = "1.6.0"

/** 分段控件选项：切换内容时展示选中胶囊「先伸展，再落位」。 */
private val V7ASegments: List<String> = listOf("概览", "最近", "收藏")

/**
 * 一个 iOS 连续性场景：列表行的图标 / 标题 / 副标题 / 说明 / 要点。
 * [id] 同时用来拼共享元素 key（行标题 ↔ 详情大标题、行卡片 ↔ 头图卡片）。
 */
data class V7AScenario(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val summary: String,
    val points: List<String>,
)

/** 搜索匹配：标题 / 副标题 / 英文场景名 / 说明，忽略大小写。 */
fun V7AScenario.matches(query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return title.contains(q, ignoreCase = true) ||
        subtitle.contains(q, ignoreCase = true) ||
        tag.contains(q, ignoreCase = true) ||
        summary.contains(q, ignoreCase = true)
}

/** iOS 的七个典型连续性场景（vibedesign.tips/zh/015-ui-continuity）。 */
val V7AScenarios: List<V7AScenario> = listOf(
    V7AScenario(
        id = "navigation",
        tag = "Navigation",
        title = "导航连续性",
        subtitle = "行标题 → 页面标题 → 返回按钮",
        icon = Icons.Default.Home,
        tint = V7APalette.Blue,
        summary = "点到的行标题不会先消失再重现：它直接放大成详情页的大标题，列表页的标题收成左上角的返回按钮。" +
            "向上滚动 64dp 后，大标题收入顶栏，位置感始终不丢。",
        points = listOf(
            "共享元素：行标题与详情大标题共用同一个 shared key",
            "返回按钮：列表页标题缩成「‹ 总览」，沿原路还原",
            "滚动收入顶栏：滚过 64dp 后，标题在顶栏居中浮现",
        ),
    ),
    V7AScenario(
        id = "card",
        tag = "Card",
        title = "卡片展开",
        subtitle = "卡片展开为正文，图标延展为头图",
        icon = Icons.Default.Star,
        tint = V7APalette.Orange,
        summary = "行卡片直接展开成详情页的头图卡片：图标的圆角方块原地放大，卡片边界从行高过渡到头图高度；" +
            "正文属于新内容，等共享元素移动过半后再淡入。",
        points = listOf(
            "sharedBounds：整行卡片的边界过渡到头图卡片",
            "图标原地放大，圆角与底色延续不跳变",
            "新内容延后 280ms 进场，避免同时变化",
        ),
    ),
    V7AScenario(
        id = "player",
        tag = "Player",
        title = "播放条展开",
        subtitle = "迷你播放条 → 播放页，封面标题各归其位",
        icon = Icons.Default.PlayArrow,
        tint = V7APalette.Pink,
        summary = "点开迷你播放条时，封面原地放大并平滑移到播放页中央，标题与按钮顺势各归其位；" +
            "进度条和歌词属于新内容，稍后淡入。",
        points = listOf(
            "封面：小图直接过渡成大图，不经过淡出淡入",
            "标题与主按钮各自从原坐标移动到新坐标",
            "返回时沿展开轨迹逆向收回",
        ),
    ),
    V7AScenario(
        id = "search",
        tag = "Search",
        title = "搜索上移",
        subtitle = "搜索框移至顶部，匹配项上移、其余淡出",
        icon = Icons.Default.Search,
        tint = V7APalette.Indigo,
        summary = "点搜索框后，它直接移到顶栏；输入时匹配的行向上收拢，不匹配的行淡出并收起高度，视线不用重新定位。",
        points = listOf(
            "搜索框：内容区 → 顶栏，同一个 sharedBounds",
            "匹配项随输入上移，其余行收起高度",
            "大标题同步收起，把空间让给结果",
        ),
    ),
    V7AScenario(
        id = "chart",
        tag = "Chart",
        title = "图表延续",
        subtitle = "数据卡片展开为图表，小柱延续为图表柱",
        icon = Icons.AutoMirrored.Filled.List,
        tint = V7APalette.Green,
        summary = "数据卡片里的小柱形就是图表里的柱形：展开时每根柱子从卡片里的位置直接长到图表中的位置，" +
            "坐标轴与图例稍后出现。",
        points = listOf(
            "小柱 → 图表柱：同一个 shared key 连续变形",
            "坐标轴、图例延后淡入",
            "收起时柱子沿原路缩回卡片",
        ),
    ),
    V7AScenario(
        id = "menu",
        tag = "Menu",
        title = "菜单展开",
        subtitle = "菜单自按钮原位展开，新增项落入首位",
        icon = Icons.Default.Menu,
        tint = V7APalette.Purple,
        summary = "菜单从触发按钮的原位展开，而不是从屏幕边缘弹出；新增项落入首位，其余项依次后移，让用户看清菜单从哪来。",
        points = listOf(
            "锚点：菜单边界从按钮位置开始展开",
            "新增项落入首位，其余项依次让位",
            "关闭时向按钮方向收回",
        ),
    ),
    V7AScenario(
        id = "tabbar",
        tag = "Tab Bar",
        title = "标签栏胶囊",
        subtitle = "选中胶囊先伸展，再落位",
        icon = Icons.Default.Check,
        tint = V7APalette.Teal,
        summary = "切换标签时，选中胶囊的前缘先冲出去，后缘慢半拍跟上——胶囊先被拉长，再收缩落进新的标签位。" +
            "底部标签栏与分段控件都用这套节奏。",
        points = listOf(
            "前缘快 spring，后缘慢 spring：胶囊先伸展再落位",
            "落点带轻微回弹，不产生突兀的停顿",
            "图标与文字颜色同步过渡（animateColorAsState）",
        ),
    ),
)

/**
 * v7a 总览页（iOS「Essays」列表的 EchoReply 版）。
 *
 * 展示的连续性：
 * - **Navigation**：行标题挂 `sharedElement`，详情页大标题用同一个 key；顶栏「总览」挂 `sharedElement`，
 *   详情页返回按钮的「总览」用同一个 key（原标题收为返回按钮文字）。
 * - **Card**：整行挂 `sharedBounds`，详情页头图卡片用同一个 key；图标方块挂 `sharedElement` 原地放大。
 * - **Tab Bar**：底部分段控件用 [V7ASegmented]，选中胶囊先伸展再落位。
 * - **Search**：内容区搜索框 ↔ 顶栏搜索框同一个 `sharedBounds`；输入时匹配行上移、其余行淡出收起。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun V7AHome(
    config: EchoConfig,
    repo: EchoRepo,
    onNavigate: (Int) -> Unit,
    onOpenScenario: (String) -> Unit = {},
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val colors = LocalV7AColors.current
    val ctx = LocalContext.current
    val usageToday = remember(config.updatedAt) {
        runCatching { EchoStore(ctx).usageToday() }.getOrDefault(0)
    }
    val modelReady = config.model.key.isNotBlank() &&
        config.model.endpoint.isNotBlank() &&
        config.model.name.isNotBlank()
    val modelName = config.model.name.ifBlank { "未配置" }
    val styleLabel = remember(config.reply.style) { StylePresets.byId(config.reply.style).label }

    var segment by rememberSaveable { mutableIntStateOf(0) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(searching) {
        if (searching) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // —— 顶栏：居中标题（→ 详情页返回按钮） / 搜索态搜索框 ——
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !searching,
                enter = fadeIn(tween(durationMillis = 180)),
                exit = fadeOut(tween(durationMillis = 120)),
            ) {
                Text(
                    text = "总览",
                    style = V7ATextStyles.Headline,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier.v7aSharedElement(V7AContinuityKeys.NAV_TITLE, animatedVisibilityScope),
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = searching,
                modifier = Modifier.align(Alignment.CenterStart),
                enter = fadeIn(tween(durationMillis = 200)),
                exit = fadeOut(tween(durationMillis = 120)),
            ) {
                V7ASearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "搜索场景",
                    active = true,
                    focusRequester = focusRequester,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 52.dp)
                        .v7aSharedBounds(V7AContinuityKeys.SEARCH_FIELD, this),
                )
            }
            if (searching) {
                Text(
                    text = "取消",
                    style = V7ATextStyles.Body,
                    color = colors.primary,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            searching = false
                            query = ""
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { searching = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "搜索",
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // —— 滚动内容 ——
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = 24.dp),
        ) {
            // 大标题 + 副标题（搜索时收起，把空间让给结果）
            AnimatedVisibility(
                visible = !searching,
                enter = fadeIn(tween(durationMillis = 200)) +
                    expandVertically(tween(durationMillis = 260, easing = V7AMotion.EaseOut)),
                exit = fadeOut(tween(durationMillis = 140)) +
                    shrinkVertically(tween(durationMillis = 240, easing = V7AMotion.EaseOut)),
            ) {
                V7ALargeTitle(
                    title = "话搭子",
                    subtitle = "界面连续性 · iOS 风格 · $V7A_VERSION",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp),
                )
            }

            // 内容区搜索框（未搜索时；点它 → 搜索框移到顶栏）
            AnimatedVisibility(
                visible = !searching,
                enter = fadeIn(tween(durationMillis = 200)),
                exit = fadeOut(tween(durationMillis = 120)),
            ) {
                V7ASearchField(
                    query = "",
                    onQueryChange = {},
                    active = false,
                    onActivate = { searching = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .v7aSharedBounds(V7AContinuityKeys.SEARCH_FIELD, this),
                )
            }

            // 分段控件：选中胶囊先伸展，再落位
            AnimatedVisibility(
                visible = !searching,
                enter = fadeIn(tween(durationMillis = 200)) +
                    expandVertically(tween(durationMillis = 260, easing = V7AMotion.EaseOut)),
                exit = fadeOut(tween(durationMillis = 140)) +
                    shrinkVertically(tween(durationMillis = 240, easing = V7AMotion.EaseOut)),
            ) {
                V7ASegmented(
                    options = V7ASegments,
                    selected = segment,
                    onSelect = { segment = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp),
                )
            }

            Spacer(Modifier.height(4.dp))

            AnimatedContent(
                targetState = if (searching) 0 else segment,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 260, easing = V7AMotion.EaseQuick)) togetherWith
                        fadeOut(tween(durationMillis = 160, easing = V7AMotion.EaseQuick))
                },
                label = "v7a-segment-content",
            ) { seg ->
                when (seg) {
                    0 -> V7AOverviewList(
                        query = if (searching) query else "",
                        onOpen = onOpenScenario,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                    1 -> V7ARecentPanel(
                        usageToday = usageToday,
                        styleLabel = styleLabel,
                        modelName = modelName,
                        modelReady = modelReady,
                        onNavigate = onNavigate,
                    )
                    else -> V7APrinciplesPanel()
                }
            }

            Text(
                text = "话搭子 $V7A_VERSION",
                style = V7ATextStyles.Footnote,
                color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp),
            )
        }
    }
}

/** 概览：7 个场景行（iOS inset grouped 列表）。搜索时匹配行上移、其余行淡出并收起高度。 */
@Composable
private fun V7AOverviewList(
    query: String,
    onOpen: (String) -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    val colors = LocalV7AColors.current
    val matched = V7AScenarios.count { it.matches(query) }
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = if (query.isBlank()) "iOS 的七个连续性场景" else "匹配 $matched 个场景",
            style = V7ATextStyles.Footnote,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
        )
        V7AInsetCard {
            V7AScenarios.forEachIndexed { index, scenario ->
                val visible = scenario.matches(query)
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(durationMillis = 200)) +
                        expandVertically(tween(durationMillis = 260, easing = V7AMotion.EaseOut)),
                    exit = fadeOut(tween(durationMillis = 160)) +
                        shrinkVertically(tween(durationMillis = 240, easing = V7AMotion.EaseOut)),
                ) {
                    V7AListRow(
                        icon = scenario.icon,
                        title = scenario.title,
                        subtitle = scenario.subtitle,
                        tint = scenario.tint,
                        showDivider = index != V7AScenarios.lastIndex,
                        onClick = { onOpen(scenario.id) },
                        modifier = Modifier.v7aSharedBounds(
                            V7AContinuityKeys.card(scenario.id),
                            animatedVisibilityScope,
                        ),
                        titleModifier = Modifier.v7aSharedElement(
                            V7AContinuityKeys.title(scenario.id),
                            animatedVisibilityScope,
                        ),
                        iconModifier = Modifier.v7aSharedElement(
                            V7AContinuityKeys.icon(scenario.id),
                            animatedVisibilityScope,
                        ),
                    )
                }
            }
        }
        if (matched == 0) {
            Text(
                text = "没有匹配的场景，换个关键词试试",
                style = V7ATextStyles.Subhead,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            )
        }
    }
}

/** 最近：今日回复 / 当前语气 / 模型状态 + 快捷入口（跳 tab，展示标签栏胶囊伸展）。 */
@Composable
private fun V7ARecentPanel(
    usageToday: Int,
    styleLabel: String,
    modelName: String,
    modelReady: Boolean,
    onNavigate: (Int) -> Unit,
) {
    val colors = LocalV7AColors.current
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "今天",
            style = V7ATextStyles.Footnote,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
        )
        V7AInsetCard {
            V7AListRow(
                icon = Icons.Default.Refresh,
                title = "今日回复",
                subtitle = "本机生成的回复次数",
                tint = V7APalette.Green,
                trailing = {
                    Text(
                        text = "$usageToday",
                        style = V7ATextStyles.Headline,
                        color = colors.onSurface,
                    )
                },
                showChevron = false,
                showDivider = true,
            )
            V7AListRow(
                icon = Icons.Default.Edit,
                title = "当前语气",
                subtitle = "回复风格预设",
                tint = V7APalette.Orange,
                trailing = {
                    Text(
                        text = styleLabel,
                        style = V7ATextStyles.Subhead,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                    )
                },
                showChevron = false,
                showDivider = true,
            )
            V7AListRow(
                icon = Icons.Default.Star,
                title = "模型",
                subtitle = if (modelReady) "接口已就绪" else "尚未配置 Key",
                tint = V7APalette.Purple,
                trailing = {
                    Text(
                        text = modelName,
                        style = V7ATextStyles.Subhead,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                showChevron = false,
                showDivider = false,
            )
        }
        Text(
            text = "快捷入口",
            style = V7ATextStyles.Footnote,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
        )
        V7AInsetCard {
            V7AListRow(
                icon = Icons.Default.Edit,
                title = "去试答",
                subtitle = "输入一句话，看候选回复",
                tint = V7APalette.Blue,
                onClick = { onNavigate(1) },
                showDivider = true,
            )
            V7AListRow(
                icon = Icons.Default.Settings,
                title = "打开设置",
                subtitle = "语气、范围与钩子",
                tint = V7APalette.Teal,
                onClick = { onNavigate(3) },
                showDivider = false,
            )
        }
    }
}

/** 收藏：三个通用原则 + 节奏参数（不可点的说明卡）。 */
@Composable
private fun V7APrinciplesPanel() {
    val colors = LocalV7AColors.current
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = "三个通用原则",
            style = V7ATextStyles.Footnote,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp),
        )
        V7AInsetCard {
            V7AListRow(
                icon = Icons.Default.Check,
                title = "识别共享元素",
                subtitle = "标题、封面或柱形直接从旧坐标过渡到新坐标",
                tint = V7APalette.Green,
                showChevron = false,
                showDivider = true,
            )
            V7AListRow(
                icon = Icons.Default.Star,
                title = "新内容延后进场",
                subtitle = "共享元素移动过半后，新内容再轻柔淡入",
                tint = V7APalette.Orange,
                showChevron = false,
                showDivider = true,
            )
            V7AListRow(
                icon = Icons.Default.Refresh,
                title = "返回沿原路还原",
                subtitle = "收起、返回或下拉关闭时，沿展开轨迹逆向收回",
                tint = V7APalette.Blue,
                showChevron = false,
                showDivider = false,
            )
        }
        Text(
            text = "节奏",
            style = V7ATextStyles.Footnote,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
        )
        V7AInsetCard {
            V7AListRow(
                icon = Icons.Default.PlayArrow,
                title = "580ms · cubic-bezier(.32,.72,0,1)",
                subtitle = "起步快、收尾长，全程控制在 1 秒以内",
                tint = V7APalette.Indigo,
                showChevron = false,
                showDivider = true,
            )
            V7AListRow(
                icon = Icons.Default.Refresh,
                title = "新内容延迟 280ms 进场",
                subtitle = "共享元素移动过半后，正文再淡入上移",
                tint = V7APalette.Teal,
                showChevron = false,
                showDivider = false,
            )
        }
    }
}

/**
 * 详情页：Navigation + Card 连续性的落点。
 *
 * - 大标题与列表行标题共用 `sharedElement` key；返回时缩回原来的行（沿原路还原）。
 * - 头图卡片与列表行卡片共用 `sharedBounds` key；图标方块共用 `sharedElement` key。
 * - 返回按钮的「总览」与列表页顶栏标题共用 `sharedElement` key（原标题收为返回按钮文字）。
 * - 正文 / 数据卡 / 要点用 [V7ADelayedReveal] 延迟 280ms 进场。
 * - 顶部区域可向下拖动：超过阈值触发返回，沿展开轨迹逆向收回；滚动超过 64dp 后标题收入顶栏。
 */
@Composable
fun V7ADetailScreen(
    scenario: V7AScenario,
    config: EchoConfig,
    onBack: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalV7AColors.current
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val usageToday = remember(config.updatedAt) {
        runCatching { EchoStore(ctx).usageToday() }.getOrDefault(0)
    }
    val modelReady = config.model.key.isNotBlank() &&
        config.model.endpoint.isNotBlank() &&
        config.model.name.isNotBlank()
    val modelName = config.model.name.ifBlank { "未配置" }
    val styleLabel = remember(config.reply.style) { StylePresets.byId(config.reply.style).label }

    val scrollState = rememberScrollState()
    val collapsePx = with(density) { V7AMotion.CollapseDistance.roundToPx() }
    val scrolled by remember { derivedStateOf { scrollState.value > collapsePx } }
    val barTitleAlpha = animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = V7AMotion.EaseQuick),
        label = "v7a-bar-title-alpha",
    )

    // 新内容延后进场：首帧之后置 true，AnimatedVisibility 的 enter 自带 280ms 延迟
    var revealed by remember(scenario.id) { mutableStateOf(false) }
    LaunchedEffect(scenario.id) { revealed = true }

    // 下拉沿原路收回：顶部区域向下拖动 → 超过阈值触发返回（共享元素逆向过渡）
    val dragY = remember(scenario.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val dismissThreshold = with(density) { 96.dp.toPx() }
    val settleSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .graphicsLayer { translationY = dragY.value },
    ) {
        // —— 顶栏（下拉手势区域）：滚动超过 64dp 后，大标题收入顶栏 ——
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 4.dp)
                .pointerInput(scenario.id) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                dragY.snapTo((dragY.value + dragAmount).coerceAtLeast(0f))
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (dragY.value > dismissThreshold) {
                                    onBack()
                                } else {
                                    dragY.animateTo(0f, settleSpec)
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { dragY.animateTo(0f, settleSpec) }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // 滚动超过 64dp：标题收入顶栏（居中浮现）
            Text(
                text = scenario.title,
                style = V7ATextStyles.Headline,
                color = colors.onSurface,
                maxLines = 1,
                modifier = Modifier.graphicsLayer { alpha = barTitleAlpha.value },
            )
            V7ABackButton(
                label = "总览",
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart),
                labelModifier = Modifier.v7aSharedElement(
                    V7AContinuityKeys.NAV_TITLE,
                    animatedVisibilityScope,
                ),
            )
        }

        // —— 滚动内容 ——
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(bottom = 28.dp),
        ) {
            // 大标题：随内容滚动；共享元素 key 与列表行标题一致（Navigation 连续性）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp),
            ) {
                Text(
                    text = scenario.title,
                    style = V7ATextStyles.LargeTitle,
                    color = colors.onSurface,
                    modifier = Modifier.v7aSharedElement(
                        V7AContinuityKeys.title(scenario.id),
                        animatedVisibilityScope,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = scenario.tag + " · " + scenario.subtitle,
                    style = V7ATextStyles.Footnote,
                    color = colors.onSurfaceVariant,
                )
            }

            // 头图卡片：与列表行卡片共用 sharedBounds（共享容器包住圆角、底色与内容）
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .v7aSharedBounds(
                        V7AContinuityKeys.card(scenario.id),
                        animatedVisibilityScope,
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                V7AIconTile(
                    icon = scenario.icon,
                    tint = scenario.tint,
                    size = 44.dp,
                    iconSize = 24.dp,
                    modifier = Modifier.v7aSharedElement(
                        V7AContinuityKeys.icon(scenario.id),
                        animatedVisibilityScope,
                    ),
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scenario.tag.uppercase(),
                        style = V7ATextStyles.Caption,
                        color = scenario.tint,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = scenario.subtitle,
                        style = V7ATextStyles.Subhead,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            // 新内容：等共享元素移动过半后再进场
            V7ADelayedReveal(visible = revealed) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = scenario.summary,
                        style = V7ATextStyles.Body,
                        color = colors.onSurface,
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 2.dp),
                    )

                    Text(
                        text = "今天",
                        style = V7ATextStyles.Footnote,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
                    )
                    V7AInsetCard {
                        V7AListRow(
                            icon = Icons.Default.Refresh,
                            title = "今日回复",
                            subtitle = "本机生成的回复次数",
                            tint = V7APalette.Green,
                            trailing = {
                                Text(
                                    text = "$usageToday",
                                    style = V7ATextStyles.Headline,
                                    color = colors.onSurface,
                                )
                            },
                            showChevron = false,
                            showDivider = true,
                        )
                        V7AListRow(
                            icon = Icons.Default.Edit,
                            title = "当前语气",
                            subtitle = "回复风格预设",
                            tint = V7APalette.Orange,
                            trailing = {
                                Text(
                                    text = styleLabel,
                                    style = V7ATextStyles.Subhead,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            },
                            showChevron = false,
                            showDivider = true,
                        )
                        V7AListRow(
                            icon = Icons.Default.Star,
                            title = "模型",
                            subtitle = if (modelReady) "接口已就绪" else "尚未配置 Key",
                            tint = V7APalette.Purple,
                            trailing = {
                                Text(
                                    text = modelName,
                                    style = V7ATextStyles.Subhead,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            showChevron = false,
                            showDivider = false,
                        )
                    }

                    Text(
                        text = "连续性要点",
                        style = V7ATextStyles.Footnote,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
                    )
                    V7AInsetCard {
                        scenario.points.forEachIndexed { index, point ->
                            V7AListRow(
                                icon = Icons.Default.Check,
                                title = point,
                                subtitle = null,
                                tint = V7APalette.Green,
                                showChevron = false,
                                showDivider = index != scenario.points.lastIndex,
                                titleStyle = V7ATextStyles.Subhead,
                                titleMaxLines = 2,
                            )
                        }
                    }

                    V7AButton(
                        text = "返回总览",
                        onClick = onBack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                    )
                    Text(
                        text = "在顶部向下拖动，也会沿原路收回",
                        style = V7ATextStyles.Footnote,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                    )
                    Text(
                        text = "话搭子 $V7A_VERSION",
                        style = V7ATextStyles.Footnote,
                        color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                    )
                }
            }
        }
    }
}
