#!/system/bin/sh
# EchoReply 平板伪装：脚本级属性伪造。
# 注意：部分应用会通过 Build 字段以外的系统 API（PackageManager、Configuration、DisplayMetrics 等）
# 判断设备形态，且 zygote 可能已缓存 Build 字段，因此本模块不保证对所有检测生效，
# 实际效果取决于机型与系统版本；必要时重启后生效。
# 兼容 Android 自带 sh（mksh），不使用 bash 语法。

MODDIR=${0%/*}

# 等待开机完成（最多 120 秒）
waited=0
while [ "$(getprop sys.boot_completed)" != "1" ] && [ "$waited" -lt 120 ]; do
  sleep 1
  waited=$((waited + 1))
done
sleep 5

resetprop ro.build.characteristics tablet
resetprop ro.product.model "EchoPad"
resetprop ro.product.brand "Echo"
resetprop ro.product.manufacturer "Echo"
resetprop ro.sf.lcd_density 320
