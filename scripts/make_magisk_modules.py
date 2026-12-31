#!/usr/bin/env python3
"""把 magisk/ 下的模块模板打包成可刷入的 Magisk 模块 zip。

规则：
- 每个模块目录（magisk/<模块名>/）里的 module.prop、customize.sh、service.sh
  以及可选的 uninstall.sh 平铺放在 zip 根目录，不带顶层目录。
- 输出到 dist/<模块名>.zip，并打印路径与大小。
- 固定时间戳与文件权限，保证同样的源文件打出同样的 zip。

用法：
    python3 scripts/make_magisk_modules.py
"""

from __future__ import annotations

import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MAGISK_DIR = ROOT / "magisk"
DIST_DIR = ROOT / "dist"

MODULES = ("echoreply_keepalive", "echoreply_hide", "echoreply_tablet")
REQUIRED_FILES = ("module.prop", "customize.sh", "service.sh")
OPTIONAL_FILES = ("uninstall.sh",)
EXECUTABLE_FILES = {"customize.sh", "service.sh", "uninstall.sh"}
PROP_REQUIRED_KEYS = ("id", "name", "version", "versionCode", "author", "description")
# zip 内文件时间戳固定，避免每次打包产生无意义的差异
FIXED_DATE_TIME = (2024, 1, 1, 0, 0, 0)


def parse_module_prop(path: Path) -> dict[str, str]:
    """解析 module.prop 为键值对（忽略空行与 # 注释）。"""
    props: dict[str, str] = {}
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        props[key.strip()] = value.strip()
    return props


def check_module_prop(module_name: str, path: Path) -> None:
    """校验 module.prop 的必需字段，且 id 必须与目录名一致。"""
    props = parse_module_prop(path)
    missing = [key for key in PROP_REQUIRED_KEYS if not props.get(key)]
    if missing:
        raise ValueError(f"{path} 缺少必需字段: {', '.join(missing)}")
    if props["id"] != module_name:
        raise ValueError(f"{path} 的 id={props['id']!r} 与目录名 {module_name!r} 不一致")


def module_files(module_name: str) -> list[Path]:
    """返回要打进 zip 的文件列表（固定顺序）。"""
    module_dir = MAGISK_DIR / module_name
    if not module_dir.is_dir():
        raise FileNotFoundError(f"缺少模块目录: {module_dir}")
    files: list[Path] = []
    for name in REQUIRED_FILES:
        path = module_dir / name
        if not path.is_file():
            raise FileNotFoundError(f"{module_name} 缺少必需文件: {path}")
        files.append(path)
    for name in OPTIONAL_FILES:
        path = module_dir / name
        if path.is_file():
            files.append(path)
    check_module_prop(module_name, module_dir / "module.prop")
    return files


def build_zip(module_name: str) -> Path:
    """把一个模块目录打成 dist/<module_name>.zip（文件平铺在 zip 根目录）。"""
    files = module_files(module_name)
    zip_path = DIST_DIR / f"{module_name}.zip"
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for path in files:
            info = zipfile.ZipInfo(path.name, date_time=FIXED_DATE_TIME)
            info.compress_type = zipfile.ZIP_DEFLATED
            mode = 0o755 if path.name in EXECUTABLE_FILES else 0o644
            info.external_attr = (0o100000 | mode) << 16  # 普通文件 + 权限位
            zf.writestr(info, path.read_bytes())
    return zip_path


def main() -> int:
    try:
        DIST_DIR.mkdir(parents=True, exist_ok=True)
        for module_name in MODULES:
            zip_path = build_zip(module_name)
            try:
                shown = zip_path.relative_to(ROOT)
            except ValueError:
                shown = zip_path
            print(f"生成: {shown} ({zip_path.stat().st_size} 字节)")
    except (OSError, ValueError) as exc:
        print(f"[FAIL] {exc}", file=sys.stderr)
        return 1
    print(f"[OK] 共打包 {len(MODULES)} 个 Magisk 模块")
    return 0


if __name__ == "__main__":
    sys.exit(main())
