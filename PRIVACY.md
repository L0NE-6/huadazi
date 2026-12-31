# EchoReply 隐私说明（PRIVACY）

> 适用版本：0.1.0（配置 `schema = 1`）
> 适用范围：EchoReply Android 应用（`dev.echoreply.app`）及其 LSPosed/Xposed 模块

## 摘要

EchoReply 是**本地优先（local-first）**的 BYOK 工具：

- **没有账号系统，没有官方服务器，没有遥测**；仓库中的 `relay/` 是可选的自建转发示例，由用户自行部署；
- 配置、记忆、表达样本、撤回留档与回复历史**只保存在本机**；
- API Key **只保存在本机**，由用户自行填写；
- 聊天内容**只在生成回复时**发送给**用户自己配置的模型接口**；
- 日志默认**不收集、不上传**；日志导出**由用户主动触发**。

---

## 1. 我们收集哪些数据

**EchoReply 不收集任何数据。**

具体而言：

- 不收集账号、手机号、邮箱、设备标识（IMEI / Android ID / OAID / MAC 等）；
- 不收集通讯录、短信、定位、相册；
- 不收集聊天内容用于统计、分析或训练；
- 不集成任何广告 SDK、统计分析 SDK 或第三方崩溃上报 SDK；
- 不存在任何 EchoReply 官方运营的服务器或云端中转接口。

## 2. 数据只存在本机

### 2.1 本地存储清单

| 位置 | 内容 | 用途 |
| --- | --- | --- |
| SharedPreferences `echoreply_prefs`（键 `config_json`） | 配置 JSON（含模型 endpoint、API Key、人设、语气、开关等） | 保存用户设置 |
| 缓存文件 `echoreply-config.json`（App 的 external files 目录，不可用时为 `filesDir`） | 与配置 JSON 一致 | 供宿主/调试兜底读取 |
| `filesDir/echoreply/memory.json` | 长期记忆（`contactId`、文本、时间），≤500 条 | 生成回复时注入上下文 |
| `filesDir/echoreply/style.json` | 用户表达样本（文本 ≤200 字、时间），≤300 条 | “学我说话” few-shot 示例 |
| `filesDir/echoreply/recall.json` | 撤回消息留档（`contactId`、发送者、文本、时间），≤500 条 | 防撤回留档 |
| `filesDir/echoreply/history.json` | 回复历史（`contactId`、对方消息、候选列表、时间），≤200 条 | 查看历史记录 |

以上数据全部位于 App 私有目录（或应用专属外部目录），不会上传到任何服务器。

### 2.2 配置通道

- ContentProvider authority：`dev.echoreply.config`（只读）。
- `query(content://dev.echoreply.config/active)` 返回配置 JSON；`call("state")` 返回 `configured` / `schema` / `app` 三个状态字段。
- `insert` / `update` / `delete` 均为无操作，其他应用无法通过该通道修改配置。
- Provider 为 `exported = true`（宿主需要跨进程读取），但已按调用方包名校验：只允许本应用与 `ConfigKeys.HOST_PACKAGES` 里的 8 个宿主包读取；其他应用 `query` 得到空游标、`call` 得到 `ok=false`。
- 建议：在共享设备或不可信应用较多的设备上，使用**独立且限额**的 API Key，并定期轮换。

## 3. API Key 的存储与使用

- API Key 仅保存在本机 SharedPreferences（当前版本为明文存储），由用户主动填写。
- API Key 只用于向**用户配置的模型接口**发起请求（例如 `Authorization: Bearer <key>`、`x-api-key` 或查询参数，取决于所选协议）。
- API Key **不会**写入日志、不会随配置变更广播发送、不会上传到任何 EchoReply 服务器。
- 建议使用各服务商提供的**限额 Key / 子 Key**，不要使用主账号的高权限密钥。
- 卸载 App 或清除 App 数据会同时删除已保存的 Key。

## 4. 聊天内容与模型接口

- 只有在生成回复时，EchoReply 才会把以下内容发送给**用户自己配置的模型接口**（`model.endpoint`）：
  - 对方刚刚发来的消息；
  - 最近对话（最多 10 条）；
  - 关于对方的记忆（最多 20 条）；
  - 用户表达样本（最多 10 条）；
  - 人设、语气与策略指令。
- P1 的识图（`vision`）与语音转写（`asr`）同样只发送到用户各自配置的接口地址。
- 请求由 App 直接发往用户填写的 endpoint；**不经过任何 EchoReply 服务器**（项目没有服务器）。
- 预设列表中的地址均为公开官方接口或本机地址；使用自定义地址时，数据流向由用户自行选择的服务商决定。
- 模型服务商对数据的处理受其各自隐私政策约束，请阅读所选服务商的条款。

## 5. 网络请求

EchoReply 只发起以下网络请求：

1. 用户点击“测试连接”时，向当前 `model.endpoint` 发送一条最小测试请求；
2. 用户生成回复时，向当前 `model.endpoint` 发送对话与提示词；
3. P1 启用后：向 `vision.endpoint` / `asr.endpoint` 发送图片 / 音频；
4. 用户主动点击“检查更新”时，访问项目公开的 GitHub Releases 接口（不携带任何设备标识或聊天数据）；
5. 可选自建转发：仅当用户自行部署仓库中的 `relay/` 并把 `model.endpoint` 指向它时，请求会先经过用户自己的服务器再转发到上游模型接口；该服务由用户自行运维，与项目官方无关。

除此之外没有其他网络行为：无遥测、无心跳、无统计、无广告、无崩溃上报。

## 6. 日志

- 默认不收集、不上传日志（`privacy.logUpload = false`，且当前版本不实现上传）。
- 模块在宿主内仅通过 `XposedBridge.log` 输出安装失败等诊断信息（由 LSPosed 管理，保存在本机）。
- 日志导出功能（P1）**仅在用户主动触发时**生成，写入本机文件，由用户自行决定是否分享。
- 日志中不会包含 API Key；分享日志前请自行检查是否含聊天内容。

## 7. 权限与作用域

| 权限 / 作用域 | 用途 |
| --- | --- |
| `android.permission.INTERNET` | 访问用户配置的模型接口 |
| LSPosed 作用域（宿主 App） | 由用户手动勾选；用于识别会话、读取消息、填入输入框、发送消息、展示回复卡片 |

EchoReply 不申请通讯录、短信、存储、定位、相机等权限。模块只对用户在 LSPosed 中勾选的作用域宿主生效。

## 8. 数据保留与删除

- 本地数据保留在设备上，直到用户主动删除或卸载 App。
- 删除方式：
  - 系统设置 → 应用 → EchoReply → 存储 → 清除数据；
  - 或卸载 EchoReply（会一并删除 SharedPreferences 与 `filesDir/echoreply/` 下的 JSON 文件）。
- 宿主侧若自行缓存了 `echoreply-config.json`，需由宿主或用户自行清理。

## 9. 第三方服务

EchoReply 不集成第三方分析/广告 SDK。用户选择的模型服务商（如 DeepSeek、通义千问、Kimi、OpenAI、Claude、Gemini 等）为独立第三方，其数据处理遵循各自隐私政策，与 EchoReply 项目无关。

## 10. 变更与联系

- 本说明随版本更新；重大变更会在仓库提交记录与 [README.md](README.md) 中注明。
- 如发现隐私相关问题，请通过项目仓库的 Issue 反馈；**请勿在 Issue 中粘贴 API Key 或真实聊天内容**。
- 相关文档：[SPEC.md](SPEC.md)、[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)、[LICENSE](LICENSE)。
