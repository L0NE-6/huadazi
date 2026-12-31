# 参与贡献（CONTRIBUTING）

感谢你愿意帮 EchoReply 变得更好。提交 Issue 或 PR 前请先看这几条。

## 基本原则

1. **只提交自己写的代码**：不要从其他闭源 App 反编译、复制、改写任何代码/资源/文案/协议；参考同类产品时只记录“行为规格”，实现必须重写。
2. **跑来源自检**：`python3 scripts/provenance_check.py` 必须输出 `[OK]`；CI 会跑。
3. **不要提交**：`local.properties`、签名文件（`*.keystore` / `*.jks`）、`build/`、`.gradle/`、任何 APK/截图。
4. **License**：贡献即表示同意以 GPL-3.0-or-later 发布（见 `LICENSE`）。

## 开发环境

- JDK 17+（本工程在 JDK 20 下验证）
- Android SDK：platform 36、build-tools 36
- Gradle 9.x（AGP 9.5.3 内置 Kotlin；Android 模块**不要**再加 `org.jetbrains.kotlin.android` 插件）
- 依赖版本见 `gradle/libs.versions.toml`（与 compileSdk 36 兼容：Compose BOM 2025.06.01、core-ktx 1.17.0、activity-compose 1.10.1）

```bash
export ANDROID_HOME=/path/to/android-sdk
gradle :core:config:test :core:prompt:test :app:assembleDebug
python3 scripts/provenance_check.py
```

## 提交规范

- Commit：`feat(scope): ...` / `fix(scope): ...` / `docs: ...` / `test: ...`，一次提交只做一件事。
- PR 描述：改了什么、为什么、怎么验证（命令/截图/日志）。
- 新增功能请补单元测试（纯 JVM 逻辑放 `core:*`，Android 相关放对应模块）。

## 新增宿主适配器

1. 在 `settings.gradle.kts` 里 `include(":hook:<name>")`，复制 `hook/wechat` 的骨架。
2. 实现 `HostAdapter`（`install / chatContext / fillInput / sendMessage / showReplyUi`）。
3. 在 `app` 的 `EchoEntry` 里按 `packageName` 分发。
4. 更新 `ConfigKeys.HOST_PACKAGES` 和 `app/src/main/res/values/arrays.xml` 的 `xposed_scope`。
5. 在 `SPEC.md` 功能清单里补一行，并说明目标 App 版本范围。

## 安全与隐私

- 不收集遥测；聊天内容只发用户自己配置的模型接口。
- 不要默认开启自动发送、自动评论、自动打招呼等主动行为。
- 报告安全问题请走 GitHub Security Advisories，不要公开 Issue。
