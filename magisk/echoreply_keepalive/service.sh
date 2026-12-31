#!/system/bin/sh
# EchoReply 开机自动授权：等系统启动完成后，为宿主应用与 EchoReply 自身配置省电白名单、
# 后台运行权限，并把 EchoReply 的通知监听与无障碍服务写入系统安全设置。
# 所有操作均尽力而为，单条失败不影响其余步骤；日志写入同目录 service.log。
# 兼容 Android 自带 sh（mksh），不使用 bash 语法。

MODDIR=${0%/*}
LOG="$MODDIR/service.log"

log() {
  echo "$(date '+%Y-%m-%d %H:%M:%S') $*" >> "$LOG" 2>/dev/null
}

# 等待开机完成（最多 120 秒），再留 15 秒给系统服务就绪
waited=0
while [ "$(getprop sys.boot_completed)" != "1" ] && [ "$waited" -lt 120 ]; do
  sleep 1
  waited=$((waited + 1))
done
sleep 15

HOST_PKGS="com.tencent.mm com.tencent.mobileqq com.tencent.wework com.immomo.momo com.ss.android.ugc.aweme com.ss.android.ugc.aweme.lite cn.soulapp.android com.xingin.xhs com.p1.mobile.putong"
SELF_PKG="dev.echoreply.app"
ALL_PKGS="$HOST_PKGS $SELF_PKG"

for pkg in $ALL_PKGS; do
  # 省电白名单
  cmd deviceidle whitelist "+$pkg" >/dev/null 2>&1
  # 允许后台运行
  appops set "$pkg" RUN_IN_BACKGROUND allow >/dev/null 2>&1
  appops set "$pkg" RUN_ANY_IN_BACKGROUND allow >/dev/null 2>&1
  # 忽略电池优化权限（部分机型 / 版本会失败，忽略）
  pm grant "$pkg" android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS >/dev/null 2>&1
done
log "battery whitelist / appops applied for: $ALL_PKGS"

# 向 secure 设置里的冒号分隔列表追加一项（已存在则跳过）
append_secure_list() {
  key="$1"
  value="$2"
  cur="$(settings get secure "$key" 2>/dev/null)"
  case "$cur" in
    ""|null) cur="" ;;
  esac
  case ":$cur:" in
    *":$value:"*)
      log "$key already contains $value"
      return 0
      ;;
  esac
  if [ -z "$cur" ]; then
    new="$value"
  else
    new="$cur:$value"
  fi
  settings put secure "$key" "$new" >/dev/null 2>&1
  log "$key += $value"
}

# 通知监听：追加 EchoReply 包名（若已存在则跳过）
append_secure_list enabled_notification_listeners "$SELF_PKG"
# 无障碍服务：追加 EchoReply 的远程协助服务（若已存在则跳过）
append_secure_list enabled_accessibility_services "$SELF_PKG/$SELF_PKG.assist.AssistAccessibilityService"
# 无障碍总开关；关闭时上面登记的服务不会被系统拉起
settings put secure accessibility_enabled 1 >/dev/null 2>&1
log "secure settings updated"
