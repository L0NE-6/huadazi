package dev.echoreply.app.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.echoreply.app.CloudSync
import dev.echoreply.app.EchoLog
import dev.echoreply.app.EchoRepo
import dev.echoreply.app.QuizBank
import dev.echoreply.app.UpdateChecker
import dev.echoreply.app.VersionManager
import dev.echoreply.app.assist.ScreenShareService
import dev.echoreply.core.config.ConfigKeys
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.data.EchoStore
import dev.echoreply.core.prompt.StylePresets

@Composable
fun SettingsScreen(config: EchoConfig, repo: EchoRepo) {
    val ctx = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var style by remember(config.reply.style) { mutableStateOf(config.reply.style) }
    var persona by remember(config.reply.persona) { mutableStateOf(config.reply.persona) }
    var candidates by remember(config.reply.candidates) { mutableFloatStateOf(config.reply.candidates.toFloat()) }
    var autoSend by remember(config.reply.autoSend) { mutableStateOf(config.reply.autoSend) }
    var privateChat by remember(config.reply.scope.privateChat) { mutableStateOf(config.reply.scope.privateChat) }
    var groupChat by remember(config.reply.scope.groupChat) { mutableStateOf(config.reply.scope.groupChat) }
    var official by remember(config.reply.scope.official) { mutableStateOf(config.reply.scope.official) }
    var antiRecall by remember(config.hooks.antiRecall) { mutableStateOf(config.hooks.antiRecall) }
    var recallArchive by remember(config.hooks.recallArchive) { mutableStateOf(config.hooks.recallArchive) }
    var autoGreet by remember(config.hooks.autoGreet) { mutableStateOf(config.hooks.autoGreet) }
    var greetText by remember(config.hooks.greetText) { mutableStateOf(config.hooks.greetText) }
    var groupQa by remember(config.hooks.groupQa) { mutableStateOf(config.hooks.groupQa) }
    var quizEnabled by remember(config.hooks.quizEnabled) { mutableStateOf(config.hooks.quizEnabled) }
    var autoAnswerCall by remember(config.hooks.autoAnswerCall) { mutableStateOf(config.hooks.autoAnswerCall) }
    var autoHangupCall by remember(config.hooks.autoHangupCall) { mutableStateOf(config.hooks.autoHangupCall) }
    var momentsAuto by remember(config.hooks.moments.autoRefresh) { mutableStateOf(config.hooks.moments.autoRefresh) }
    var momentsAds by remember(config.hooks.moments.hideAds) { mutableStateOf(config.hooks.moments.hideAds) }
    var momentsVisitor by remember(config.hooks.moments.hideVisitor) { mutableStateOf(config.hooks.moments.hideVisitor) }
    var momentsComment by remember(config.hooks.moments.autoComment) { mutableStateOf(config.hooks.moments.autoComment) }
    var momentsEnter by remember(config.hooks.moments.autoEnter) { mutableStateOf(config.hooks.moments.autoEnter) }
    var momentsNoVideo by remember(config.hooks.moments.disableVideoAutoplay) {
        mutableStateOf(config.hooks.moments.disableVideoAutoplay)
    }
    var keywordFilterText by remember(config.hooks.moments.keywordFilter) {
        mutableStateOf(config.hooks.moments.keywordFilter.joinToString(", "))
    }
    var monitorContactsText by remember(config.hooks.moments.monitorContacts) {
        mutableStateOf(config.hooks.moments.monitorContacts.joinToString(", "))
    }
    var saved by remember { mutableStateOf(false) }

    val prefs = remember { ctx.getSharedPreferences(ConfigKeys.PREFS, Context.MODE_PRIVATE) }
    var backupUrl by remember { mutableStateOf(prefs.getString(KEY_BACKUP_URL, "").orEmpty()) }
    var assistUrl by remember { mutableStateOf(prefs.getString(KEY_ASSIST_URL, "").orEmpty()) }
    var historySyncUrl by remember(config.hooks.historySyncUrl) {
        mutableStateOf(config.hooks.historySyncUrl)
    }
    var logUploadUrl by remember { mutableStateOf(prefs.getString("log_upload_url", "").orEmpty()) }
    var updateRepo by remember { mutableStateOf(prefs.getString("update_repo", "echoreply/echoreply").orEmpty()) }
    var apkDirectUrl by remember { mutableStateOf(prefs.getString("apk_direct_url", "").orEmpty()) }
    val screenShareLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val intent = Intent(ctx, ScreenShareService::class.java)
                .putExtra(ScreenShareService.EXTRA_RESULT_CODE, result.resultCode)
                .putExtra(ScreenShareService.EXTRA_RESULT_DATA, data)
            runCatching { ctx.startForegroundService(intent) }
                .onFailure { toast(ctx, "启动屏幕共享失败：" + (it.message ?: it.javaClass.simpleName)) }
        } else {
            toast(ctx, "已取消屏幕共享授权")
        }
    }

    val usageToday = remember(config.updatedAt) { EchoStore(ctx).usageToday() }
    var showExport by remember { mutableStateOf(false) }
    var exportText by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var updateMsg by remember { mutableStateOf("") }
    var quizResult by remember { mutableStateOf("") }

    val platformPackages = remember { (ConfigKeys.HOST_PACKAGES + DOUYIN_LITE_PACKAGE).distinct() }
    val platformVersions = remember(platformPackages) {
        platformPackages.associateWith { installedVersion(ctx, it) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
    ) {
        EchoPageHeader(
            eyebrow = "SETTINGS",
            title = "设置",
            subtitle = "所有开关即时写入本机配置。",
        )

        // ---------------- 回复风格 ----------------
        SettingsGroupLabel("回复风格")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("语气 · 人设 · 候选条数 · 生效范围")
            Spacer(Modifier.height(10.dp))
            Text("语气", style = EchoType.small, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                for (s in StylePresets.all) {
                    EchoPill(
                        text = s.label,
                        selected = s.id == style,
                        onClick = { style = s.id },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            EchoTextField(
                value = persona,
                onValueChange = { persona = it },
                label = "人设（可选）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "候选条数",
                    style = EchoType.body,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text("${candidates.toInt()}", style = EchoType.headline, color = scheme.primary)
            }
            Slider(
                value = candidates,
                onValueChange = { candidates = it },
                valueRange = 1f..4f,
                steps = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            EchoDivider()
            EchoSwitchRow(
                title = "自动发送（直接替你发）",
                checked = autoSend,
                onChange = { autoSend = it },
            )
            EchoDivider()
            EchoSwitchRow(title = "私聊生效", checked = privateChat, onChange = { privateChat = it })
            EchoDivider()
            EchoSwitchRow(title = "群聊生效", checked = groupChat, onChange = { groupChat = it })
            EchoDivider()
            EchoSwitchRow(
                title = "公众号 / 服务通知生效",
                checked = official,
                onChange = { official = it },
            )
            Spacer(Modifier.height(12.dp))
            EchoSmallButton(
                text = "保存设置",
                onClick = {
                    repo.update {
                        it.copy(
                            reply = it.reply.copy(
                                style = style,
                                persona = persona,
                                candidates = candidates.toInt(),
                                autoSend = autoSend,
                                scope = it.reply.scope.copy(
                                    privateChat = privateChat,
                                    groupChat = groupChat,
                                    official = official,
                                ),
                            ),
                            hooks = it.hooks.copy(
                                antiRecall = antiRecall,
                                recallArchive = recallArchive,
                                autoGreet = autoGreet,
                                greetText = greetText.trim(),
                                groupQa = groupQa,
                                autoAnswerCall = autoAnswerCall,
                                autoHangupCall = autoHangupCall,
                                historySyncUrl = historySyncUrl.trim(),
                                quizEnabled = quizEnabled,
                                moments = it.hooks.moments.copy(
                                    autoRefresh = momentsAuto,
                                    hideAds = momentsAds,
                                    hideVisitor = momentsVisitor,
                                    autoComment = momentsComment,
                                    autoEnter = momentsEnter,
                                    disableVideoAutoplay = momentsNoVideo,
                                    keywordFilter = parseCsv(keywordFilterText),
                                    monitorContacts = parseCsv(monitorContactsText),
                                ),
                            ),
                        )
                    }
                    saved = true
                },
                modifier = Modifier.fillMaxWidth(),
                primary = true,
            )
            if (saved) {
                Spacer(Modifier.height(6.dp))
                Text("已保存", style = EchoType.small, color = scheme.primary)
            }
        }

        // ---------------- 互动与防护 ----------------
        SettingsGroupLabel("互动与防护")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("防撤回 · 自动互动 · 安全打卡")
            Spacer(Modifier.height(4.dp))
            EchoSwitchRow(title = "防撤回", checked = antiRecall, onChange = { antiRecall = it })
            EchoDivider()
            EchoSwitchRow(title = "撤回消息留档", checked = recallArchive, onChange = { recallArchive = it })
            EchoDivider()
            EchoSwitchRow(title = "自动打招呼", checked = autoGreet, onChange = { autoGreet = it })
            EchoTextField(
                value = greetText,
                onValueChange = { greetText = it },
                label = "打招呼语",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                supportingText = "仅对陌生人生效",
            )
            EchoDivider()
            EchoSwitchRow(title = "群答疑", checked = groupQa, onChange = { groupQa = it })
            EchoDivider()
            EchoSwitchRow(
                title = "BYD 安全打卡",
                subtitle = "开启后自动完成 BYD 安全打卡",
                checked = quizEnabled,
                onChange = { quizEnabled = it },
            )
        }

        // ---------------- 朋友圈工具 ----------------
        SettingsGroupLabel("朋友圈工具")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("朋友圈自动化与过滤")
            Spacer(Modifier.height(4.dp))
            EchoSwitchRow(title = "自动刷新", checked = momentsAuto, onChange = { momentsAuto = it })
            EchoDivider()
            EchoSwitchRow(title = "去广告", checked = momentsAds, onChange = { momentsAds = it })
            EchoDivider()
            EchoSwitchRow(title = "隐藏访客", checked = momentsVisitor, onChange = { momentsVisitor = it })
            EchoDivider()
            EchoSwitchRow(title = "自动评论", checked = momentsComment, onChange = { momentsComment = it })
            EchoDivider()
            EchoSwitchRow(title = "自动进入", checked = momentsEnter, onChange = { momentsEnter = it })
            EchoDivider()
            EchoSwitchRow(title = "禁止视频自动播放", checked = momentsNoVideo, onChange = { momentsNoVideo = it })
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = keywordFilterText,
                onValueChange = { keywordFilterText = it },
                label = "关键词过滤（逗号分隔）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = monitorContactsText,
                onValueChange = { monitorContactsText = it },
                label = "监控联系人（逗号分隔）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }

        // ---------------- 电话处理 ----------------
        SettingsGroupLabel("电话处理")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("来电自动处理")
            Spacer(Modifier.height(4.dp))
            Text(
                "需要授予电话权限；仅 Android 9+ 支持挂断。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
            EchoSwitchRow(title = "自动接听来电", checked = autoAnswerCall, onChange = { autoAnswerCall = it })
            EchoDivider()
            EchoSwitchRow(title = "自动挂断", checked = autoHangupCall, onChange = { autoHangupCall = it })
        }

        // ---------------- 数据与工具 ----------------
        SettingsGroupLabel("数据与工具")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("用量 · 配置 · 日志 · 云备份 · 更新")
            Spacer(Modifier.height(10.dp))
            EchoStat(value = usageToday.toString(), label = "今日用量（次）")
            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth()) {
                EchoSmallButton(
                    text = "导出配置",
                    onClick = {
                        exportText = repo.exportJson()
                        showExport = true
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                EchoSmallButton(
                    text = "导入配置",
                    onClick = {
                        importText = ""
                        showImport = true
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))

            Row(Modifier.fillMaxWidth()) {
                EchoSmallButton(
                    text = "复制日志",
                    onClick = {
                        val text = EchoLog.read(ctx)
                        if (text.isBlank()) {
                            toast(ctx, "暂无日志")
                        } else {
                            copyToClipboard(ctx, "echoreply-log", text)
                            toast(ctx, "日志已复制")
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                EchoSmallButton(
                    text = "清空日志",
                    onClick = {
                        EchoLog.clear(ctx)
                        toast(ctx, "日志已清空")
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))

            EchoSmallButton(
                text = "上传日志",
                onClick = {
                    EchoLog.upload(ctx) { msg -> toast(ctx, msg) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            EchoDivider()
            Spacer(Modifier.height(12.dp))

            Text("云备份", style = EchoType.title, color = scheme.onSurface)
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = backupUrl,
                onValueChange = {
                    backupUrl = it
                    prefs.edit().putString(KEY_BACKUP_URL, it).apply()
                },
                label = "备份服务器地址（可选）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = "http://<host>:8787",
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                EchoSmallButton(
                    text = "备份到云端",
                    onClick = {
                        CloudSync.backup(ctx, backupUrl) { msg -> toast(ctx, msg) }
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                EchoSmallButton(
                    text = "从云端恢复",
                    onClick = {
                        CloudSync.restore(ctx, backupUrl) { msg -> toast(ctx, msg) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = historySyncUrl,
                onValueChange = { historySyncUrl = it },
                label = "聊天记录同步地址",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = "http://<host>:8787",
                supportingText = "保存后宿主每 60 秒最多上传一次最近 50 条回复与撤回记录（需点「保存设置」）",
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = logUploadUrl,
                onValueChange = {
                    logUploadUrl = it
                    prefs.edit().putString("log_upload_url", it).apply()
                },
                label = "日志上传地址",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = "http://<host>:8787/log",
            )
            Spacer(Modifier.height(12.dp))
            EchoDivider()
            Spacer(Modifier.height(12.dp))

            Text("更新", style = EchoType.title, color = scheme.onSurface)
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = updateRepo,
                onValueChange = {
                    updateRepo = it
                    prefs.edit().putString("update_repo", it).apply()
                },
                label = "更新仓库（owner/repo）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = "echoreply/echoreply",
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = apkDirectUrl,
                onValueChange = {
                    apkDirectUrl = it
                    prefs.edit().putString("apk_direct_url", it).apply()
                },
                label = "APK 直链",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = "https://<host>/update.apk",
            )
            Spacer(Modifier.height(8.dp))
            EchoSmallButton(
                text = "从直链安装",
                onClick = {
                    VersionManager.install(ctx, apkDirectUrl) { toast(ctx, it) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            EchoSmallButton(
                text = "检查更新",
                onClick = {
                    UpdateChecker.check(ctx) { msg ->
                        updateMsg = msg
                        toast(ctx, msg)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (updateMsg.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(updateMsg, style = EchoType.small, color = scheme.onSurfaceVariant)
            }
        }

        // ---------------- 保活与权限 ----------------
        SettingsGroupLabel("保活与权限")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("系统权限快捷入口")
            Spacer(Modifier.height(4.dp))
            SettingsLinkRow("忽略电池优化") {
                openSettings(
                    ctx,
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + ctx.packageName),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            EchoDivider()
            SettingsLinkRow("应用详情") {
                openSettings(
                    ctx,
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + ctx.packageName),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            EchoDivider()
            SettingsLinkRow("通知使用权") {
                openSettings(
                    ctx,
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            EchoDivider()
            SettingsLinkRow("无障碍设置") {
                openSettings(
                    ctx,
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }

        // ---------------- 远程协助 ----------------
        SettingsGroupLabel("远程协助")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("屏幕共享 · 无障碍")
            Spacer(Modifier.height(6.dp))
            Text(
                "填写自建 relay 地址后：开启屏幕共享会每 1.5 秒上传一帧到 /assist/frame；" +
                    "无障碍服务每 2 秒拉取一次 /assist/cmd（back / home / tap / text）。" +
                    "需要系统录屏授权与无障碍权限，可随时在系统设置中关闭。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            EchoTextField(
                value = assistUrl,
                onValueChange = {
                    assistUrl = it
                    prefs.edit().putString(KEY_ASSIST_URL, it).apply()
                },
                label = "协助服务器地址（可选）",
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = "http://<host>:8787",
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                EchoSmallButton(
                    text = "开启屏幕共享",
                    onClick = {
                        runCatching {
                            val manager = ctx.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                            screenShareLauncher.launch(manager.createScreenCaptureIntent())
                        }.onFailure {
                            toast(ctx, "无法发起屏幕共享：" + (it.message ?: it.javaClass.simpleName))
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                EchoSmallButton(
                    text = "无障碍设置",
                    onClick = {
                        openSettings(
                            ctx,
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ---------------- 平台版本 ----------------
        SettingsGroupLabel("平台版本")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("9 个宿主安装情况")
            Spacer(Modifier.height(4.dp))
            platformPackages.forEachIndexed { index, pkg ->
                val label = HOST_NAMES[pkg] ?: pkg
                val version = platformVersions[pkg]
                if (index > 0) EchoDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (version == null) {
                                toast(ctx, "未安装")
                            } else {
                                openSettings(
                                    ctx,
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:$pkg"),
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(label, style = EchoType.body, color = scheme.onSurface)
                        Text(
                            if (version != null) "已安装版本 $version" else "未安装",
                            style = EchoType.small,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Text("›", style = EchoType.title, color = scheme.onSurfaceVariant)
                }
            }
        }

        // ---------------- 微信版本 ----------------
        SettingsGroupLabel("微信版本")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("历史版本链接")
            Spacer(Modifier.height(6.dp))
            Text(
                "自行下载官方包后手动安装；不内置安装包。「下载并安装」会下载该链接内容并尝试调起系统安装" +
                    "（需允许安装未知应用，root 设备可自动回退 pm install）。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            for (link in VersionManager.wechatVersions) {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EchoSmallButton(
                        text = link.label,
                        onClick = { VersionManager.openUrl(ctx, link.url) },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    EchoSmallButton(
                        text = "下载并安装",
                        onClick = {
                            VersionManager.install(ctx, link.url) { msg -> toast(ctx, msg) }
                        },
                    )
                }
            }
        }

        // ---------------- 答题库 ----------------
        SettingsGroupLabel("答题库")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("本地题库匹配测试")
            Spacer(Modifier.height(6.dp))
            Text(
                "本地题库（assets/quiz_bank.json），点击按钮用示例问题测试匹配。",
                style = EchoType.small,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            EchoSmallButton(
                text = "测试答题匹配",
                onClick = {
                    val ans = QuizBank.answer(ctx, "发生火灾时应该先做什么？") ?: "未匹配到题目"
                    quizResult = ans
                    toast(ctx, ans)
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (quizResult.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(quizResult, style = EchoType.small, color = scheme.onSurfaceVariant)
            }
        }

        // ---------------- 关于 ----------------
        SettingsGroupLabel("关于")
        EchoCard(modifier = Modifier.fillMaxWidth()) {
            SettingsCaption("版本与开源信息")
            Spacer(Modifier.height(10.dp))
            Text("关于 话搭子", style = EchoType.title, color = scheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text("版本 1.6.0 · MD3 简洁版", style = EchoType.body, color = scheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text("本地优先 · BYOK 免费 · 开源 GPL-3.0", style = EchoType.small, color = scheme.onSurfaceVariant)
            Text("配置通道：content://dev.echoreply.config/active", style = EchoType.small, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showExport) {
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("导出配置") },
            text = {
                Column {
                    Text(
                        "复制下面的 JSON 妥善保存（含 API Key，请勿外传）。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = exportText,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 10,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    copyToClipboard(ctx, "echoreply-config", exportText)
                    toast(ctx, "已复制")
                }) { Text("复制") }
            },
            dismissButton = {
                TextButton(onClick = { showExport = false }) { Text("关闭") }
            },
        )
    }

    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("导入配置") },
            text = {
                Column {
                    Text("粘贴之前导出的配置 JSON：", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 8,
                        placeholder = { Text("{\"schema\":1,...}") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (repo.importJson(importText)) {
                        toast(ctx, "已导入")
                        showImport = false
                        importText = ""
                    } else {
                        toast(ctx, "JSON 无效")
                    }
                }) { Text("导入") }
            },
            dismissButton = {
                TextButton(onClick = { showImport = false }) { Text("取消") }
            },
        )
    }
}

/** 分组标签：小号灰字，贴在白色卡片上方（LSPosed 设置页风格）。 */
@Composable
private fun SettingsGroupLabel(title: String) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = title,
        style = EchoType.small,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
    )
}

/** 卡片内第一行说明（沿用原分组 caption）。 */
@Composable
private fun SettingsCaption(text: String) {
    Text(
        text = text,
        style = EchoType.small,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** 列表行：标题 + 右侧箭头，整行可点。 */
@Composable
private fun SettingsLinkRow(title: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = EchoType.body,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(text = "›", style = EchoType.title, color = scheme.onSurfaceVariant)
    }
}

/** 逗号（半角 / 全角）分隔 → 去空白的字符串列表。 */
private fun parseCsv(text: String): List<String> =
    text.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }

/** 已安装则返回 versionName（缺失时给占位），未安装返回 null。 */
private fun installedVersion(ctx: Context, pkg: String): String? = runCatching {
    ctx.packageManager.getPackageInfo(pkg, 0).versionName ?: "未知版本"
}.getOrNull()

private const val DOUYIN_LITE_PACKAGE = "com.ss.android.ugc.aweme.lite"
private const val KEY_BACKUP_URL = "backup_url"
private const val KEY_ASSIST_URL = "assist_url"

/** 9 个宿主包名 → 中文显示名（ConfigKeys.HOST_PACKAGES 8 个 + 抖音极速版）。 */
private val HOST_NAMES = mapOf(
    "com.tencent.mm" to "微信",
    "com.tencent.mobileqq" to "QQ",
    "com.tencent.wework" to "企业微信",
    "com.immomo.momo" to "陌陌",
    "com.ss.android.ugc.aweme" to "抖音",
    "com.ss.android.ugc.aweme.lite" to "抖音极速版",
    "cn.soulapp.android" to "Soul",
    "com.xingin.xhs" to "小红书",
    "com.p1.mobile.putong" to "探探",
)

private fun toast(ctx: Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

private fun copyToClipboard(ctx: Context, label: String, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun openSettings(ctx: Context, intent: Intent) {
    runCatching { ctx.startActivity(intent) }
        .onFailure { toast(ctx, "无法打开：" + (it.message ?: it.javaClass.simpleName)) }
}
