#!/usr/bin/env python3
"""EchoReply 来源自检（provenance check）。

扫描仓库中的文本文件，确认没有出现需要避免的第三方指纹词（包名、标识、路径、名称等）。
脚本会跳过自身、构建/缓存目录与二进制文件。

用法：
    python3 scripts/provenance_check.py [仓库根目录]

退出码：
    0  未命中任何禁用词（打印 [OK]）
    1  命中禁用词（逐条打印 [FAIL]）
    2  参数或路径错误
"""

from __future__ import annotations

import os
import sys
from pathlib import Path

# 禁用词（必须原样保留；匹配时忽略大小写，以覆盖大小写变体）
BANNED_TERMS = (
    "io.github.panjiaben.lingxi",
    "com.example.lspwechathelper",
    "com.hongguocoin",
    "lspwechathelper",
    "lingxi_ui",
    "lingxi_board",
    "lingxi-auth",
    "lingxi-assist",
    "lingxi_hide",
    "lingxi_keepalive",
    "vx-tablet",
    "124.222.12.31",
    "/api/lx/",
    "/api/me",
    "/api/reg",
    "/api/buy/",
    "/admin/code",
    "灵犀",
    "Lingxi",
)

# 跳过的目录名（任意层级）
SKIP_DIRS = {".git", "build", ".gradle", ".kotlin", "node_modules"}

# 跳过的二进制扩展名
BINARY_EXTS = {".png", ".jpg", ".webp", ".so", ".jar", ".keystore", ".dex", ".apk", ".zip"}

# 脚本自身必须跳过，否则会自己命中自己
SELF_PATH = Path(__file__).resolve()


def is_binary(data: bytes) -> bool:
    """粗略判断二进制内容：前 8KB 含 NUL 字节。"""
    return b"\x00" in data[:8192]


def iter_files(root: Path):
    """遍历仓库内待扫描的文本文件，跳过目录、二进制扩展名与脚本自身。"""
    for dirpath, dirnames, filenames in os.walk(root):
        dirnames[:] = sorted(d for d in dirnames if d not in SKIP_DIRS)
        for name in sorted(filenames):
            path = Path(dirpath) / name
            try:
                if path.resolve() == SELF_PATH:
                    continue
            except OSError:
                continue
            if path.suffix.lower() in BINARY_EXTS:
                continue
            yield path


def scan(root: Path):
    """返回 (已扫描文件数, 命中列表)。命中项为 (相对路径, 行号, 词, 行内容)。"""
    scanned = 0
    hits = []
    for path in iter_files(root):
        try:
            data = path.read_bytes()
        except OSError:
            continue
        if is_binary(data):
            continue
        scanned += 1
        text = data.decode("utf-8", errors="replace")
        try:
            rel = path.relative_to(root).as_posix()
        except ValueError:
            rel = str(path)
        for lineno, line in enumerate(text.splitlines(), 1):
            line_lower = line.lower()
            matched = [t for t in BANNED_TERMS if t.lower() in line_lower]
            if not matched:
                continue
            # 同一行只保留最长的命中词，避免短词被长词包含时重复报错
            matched.sort(key=len, reverse=True)
            roots: list[str] = []
            for term in matched:
                if not any(term.lower() in kept.lower() for kept in roots):
                    roots.append(term)
            for term in roots:
                hits.append((rel, lineno, term, line.strip()))
    return scanned, hits


def main(argv: list[str]) -> int:
    if len(argv) > 2:
        print("用法: python3 scripts/provenance_check.py [仓库根目录]", file=sys.stderr)
        return 2
    root = Path(argv[1]).resolve() if len(argv) == 2 else SELF_PATH.parent.parent
    if not root.is_dir():
        print(f"[FAIL] 仓库根目录不存在: {root}", file=sys.stderr)
        return 2

    scanned, hits = scan(root)
    if hits:
        for rel, lineno, term, line in hits:
            snippet = line if len(line) <= 160 else line[:157] + "..."
            print(f"[FAIL] {rel}:{lineno}: 命中禁用词 {term!r} | {snippet}")
        print(f"[FAIL] 共 {len(hits)} 处命中，来源自检未通过（已扫描 {scanned} 个文本文件）")
        return 1

    print(f"[OK] 来源自检通过：已扫描 {scanned} 个文本文件，未发现禁用词")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
