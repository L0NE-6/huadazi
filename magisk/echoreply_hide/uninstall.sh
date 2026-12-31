#!/system/bin/sh
# EchoReply 隐藏辅助：卸载清理。
# 本模块不写入系统分区，也不持久化修改属性；这里只清理模块自己的日志文件。
# 不把宿主重新加回 DenyList：重新加入会阻止 Zygisk 注入，可能让配套模块失效。

MODDIR=${0%/*}
rm -f "$MODDIR/service.log" 2>/dev/null
