#!/system/bin/sh
# EchoReply 开机自动授权：卸载时尽力清理 whitelist / appops 以及安全设置里由本模块追加的条目。
# 不改动系统分区文件；单条失败忽略。

MODDIR=${0%/*}
HOST_PKGS="com.tencent.mm com.tencent.mobileqq com.tencent.wework com.immomo.momo com.ss.android.ugc.aweme com.ss.android.ugc.aweme.lite cn.soulapp.android com.xingin.xhs com.p1.mobile.putong"
SELF_PKG="dev.echoreply.app"
ALL_PKGS="$HOST_PKGS $SELF_PKG"

for pkg in $ALL_PKGS; do
  cmd deviceidle whitelist "-$pkg" >/dev/null 2>&1
  appops set "$pkg" RUN_IN_BACKGROUND default >/dev/null 2>&1
  appops set "$pkg" RUN_ANY_IN_BACKGROUND default >/dev/null 2>&1
done

# 从 secure 设置的冒号分隔列表中移除指定条目
remove_secure_list() {
  key="$1"
  value="$2"
  cur="$(settings get secure "$key" 2>/dev/null)"
  case "$cur" in
    ""|null) return 0 ;;
  esac
  new=""
  old_ifs="$IFS"
  IFS=":"
  for item in $cur; do
    if [ -z "$item" ] || [ "$item" = "$value" ]; then
      continue
    fi
    if [ -z "$new" ]; then
      new="$item"
    else
      new="$new:$item"
    fi
  done
  IFS="$old_ifs"
  if [ -z "$new" ]; then
    settings delete secure "$key" >/dev/null 2>&1
  else
    settings put secure "$key" "$new" >/dev/null 2>&1
  fi
}

remove_secure_list enabled_notification_listeners "$SELF_PKG"
remove_secure_list enabled_accessibility_services "$SELF_PKG/$SELF_PKG.assist.AssistAccessibilityService"
