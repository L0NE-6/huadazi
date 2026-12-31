#!/system/bin/sh
# EchoReply 隐藏辅助：安装时解压模块文件并设置脚本权限。
SKIPUNZIP=0

ui_print "- EchoReply 隐藏辅助：安装中"
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755
