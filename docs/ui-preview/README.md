# UI v2 预览图（纸墨 / EchoPaper）

由 `make_mockups.py` 生成：HTML 稿（`*.html`）→ playwright 截图（`*.png`），内容与 Compose 实现对齐
（`app/src/main/java/dev/echoreply/app/ui/` 的 EchoTheme / EchoComponents / HomeScreen / PlaygroundScreen /
ModelScreen / SettingsScreen，以及 `MainActivity` 的底部 dock）。

| 文件 | 页面 |
|---|---|
| `00-overview.png` | 四屏拼图 + 设计令牌色条 |
| `01-home.png` | 总览（HomeScreen） |
| `02-playground.png` | 试答（PlaygroundScreen） |
| `03-model.png` | 模型（ModelScreen） |
| `04-settings.png` | 设置（SettingsScreen，折叠分组） |

重新生成：`python3 docs/ui-preview/make_mockups.py`（需要 playwright + chromium）。
