#!/system/bin/sh
# EchoReply 隐藏辅助：把宿主应用移出 Magisk DenyList（DenyList 内的应用不会被 Zygisk 注入，
# 移出后宿主才能加载配套的 Xposed 模块），并把 ro.debuggable / ro.secure 修正为正式系统取值。
#
# 说明：深度隐藏（对目标应用隐藏 root / Zygisk / 模块痕迹）需要配合 Shamiko、HMA 等方案，
# 本模块只处理 DenyList 与两个只读属性，无法单独保证通过所有环境检测。
# 兼容 Android 自带 sh（mksh），不使用 bash 语法。

MODDIR=${0%/*}

# 等待开机完成（最多 120 秒）
waited=0
while [ "$(getprop sys.boot_completed)" != "1" ] && [ "$waited" -lt 120 ]; do
  sleep 1
  waited=$((waited + 1))
done
sleep 5

HOST_PKGS="com.tencent.mm com.tencent.mobileqq com.tencent.wework com.immomo.momo com.ss.android.ugc.aweme com.ss.android.ugc.aweme.lite cn.soulapp.android com.xingin.xhs com.p1.mobile.putong"

MAGISK_BIN="magisk"
if [ -x /data/adb/magisk/magisk ]; then
  MAGISK_BIN="/data/adb/magisk/magisk"
fi

for pkg in $HOST_PKGS; do
  # 把宿主从 DenyList 移出（本就不在列表里时会失败，忽略）
  "$MAGISK_BIN" --denylist rm "$pkg" >/dev/null 2>&1
done

# 只读属性：存在才改，不存在则跳过
if [ -n "$(getprop ro.debuggable)" ]; then
  resetprop ro.debuggable 0
fi
if [ -n "$(getprop ro.secure)" ]; then
  resetprop ro.secure 1
fi
