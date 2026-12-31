# EchoReply Relay（可选自建转发）

一个零依赖的 Node 服务：把 App 的模型接口指向它，它替你补上真正的上游 Key，并可给每个客户端 Key 加每日次数上限。
不填 `RELAY_KEYS` 时等同开放代理（仅建议本机/内网使用）。

## 启动

```bash
cd relay
cp .env.example .env   # 按需修改
set -a && . ./.env && set +a
node server.mjs        # 或 npm start
```

环境变量：

| 变量 | 说明 |
|---|---|
| `PORT` | 监听端口，默认 8787 |
| `UPSTREAM_URL` | 上游 `/chat/completions` 地址（OpenAI 兼容） |
| `UPSTREAM_KEY` | 上游 API Key（只存在服务端） |
| `RELAY_KEYS` | 允许的客户端 Key，逗号分隔；留空不校验 |
| `DAILY_LIMIT` | 每个客户端 Key 每天最多请求数；0 不限 |
| `QUOTA_FILE` | 计数文件，默认 `./quota.json` |
| `BACKUP_DIR` | 配置备份落盘目录，默认 `./backups` |
| `LOG_DIR` | 日志上传落盘目录，默认 `./logs` |
| `ASSIST_DIR` | 远程协助帧与指令落盘目录，默认 `./assist` |
| `HISTORY_DIR` | 聊天记录云同步落盘目录，默认 `./history` |

## 接口

- `GET /healthz` → `{ "ok": true, "upstream": "...", "keys": 1, "dailyLimit": 200 }`
- `POST /v1/chat/completions`（兼容 `/chat/completions`）
  - 请求头：`Authorization: Bearer <RELAY_KEY>`
  - 请求体：标准 OpenAI Chat Completions JSON（支持 `stream: true` 透传 SSE）
  - 401：Key 不在 `RELAY_KEYS`；429：当日次数用完；502：上游不可达
- `PUT /backup/{id}` — 配置备份
  - 请求体：App 导出的配置 JSON（原样落盘到 `<BACKUP_DIR>/<id>.json`）
  - `id` 仅允许 `[A-Za-z0-9_-]{1,64}`，否则返回 400
  - 成功返回 `{ "ok": true }`
- `GET /backup/{id}` — 取回配置备份
  - 存在时返回 `content-type: application/json` 的文件内容；不存在返回 404；非法 `id` 返回 400
- `POST /log` — 日志上传
  - 请求体（`text/plain`）追加到 `<LOG_DIR>/relay-YYYY-MM-DD.log`
  - 返回 `{ "ok": true }`
- `PUT /assist/frame` — 远程协助屏幕帧上传
  - 请求体：JPEG 字节，覆盖写入 `<ASSIST_DIR>/frame.jpg`，返回 `{ "ok": true }`
- `GET /assist/frame` — 取最新屏幕帧
  - 存在时返回 `content-type: image/jpeg` 的原始字节；尚未上传过返回 404
- `POST /assist/cmd` — 下发远程协助指令
  - 请求体：JSON 对象（如 `{"cmd":"back"}`、`{"cmd":"tap","x":0.5,"y":0.5}`、`{"cmd":"text","text":"hi"}`），追加到 `<ASSIST_DIR>/cmds.jsonl`，返回 `{ "ok": true }`
  - JSON 非法或不是对象返回 400
- `GET /assist/cmd?since=<n>` — 游标拉取指令
  - 从第 `n` 条（0 起）开始返回 `{ "items": [{ "index": 0, ...cmd }], "next": <n> }`；没有新指令时 `items` 为空数组、`next` 保持当前游标
- `PUT /history/{id}` — 聊天记录云同步上传
  - 请求体：宿主上传的 JSON（原样落盘到 `<HISTORY_DIR>/<id>.json`）
  - `id` 仅允许 `[A-Za-z0-9_-]{1,64}`，否则返回 400
  - 成功返回 `{ "ok": true }`
- `GET /history/{id}` — 取回聊天记录同步文件
  - 存在时返回 `content-type: application/json` 的文件内容；不存在返回 404；非法 `id` 返回 400

## App 里怎么填

- 服务商：`自定义 / 本地代理`
- 接口地址：`http://<你的服务器>:8787/v1/chat/completions`
- API Key：`RELAY_KEYS` 里的某一个（或任意非空字符串，如果没设 `RELAY_KEYS`）
- 模型名：与上游一致
- 云备份：设置页「备份服务器地址（可选）」填 `http://<你的服务器>:8787`（对应 `PUT/GET /backup/echoreply`）
- 聊天记录同步：设置页「聊天记录同步地址」填 `http://<你的服务器>:8787`（宿主侧 `PUT /history/<会话id>`）
- 远程协助：设置页「协助服务器地址」填 `http://<你的服务器>:8787`（App 上传 `/assist/frame`，无障碍服务拉取 `/assist/cmd`）
- 日志上传：部署后把 App 内 `EchoLog.UPLOAD_URL` 改为 `http://<你的服务器>:8787/log`

## 测试

```bash
node test.mjs
```
