#!/usr/bin/env node
/**
 * EchoReply 可选自建转发（OpenAI 兼容）。
 *
 * 作用：把 App 里的模型地址指向本服务，由本服务补上真正的上游 Key；
 *       可选给每个客户端 Key 加每日次数上限。
 *
 * 环境变量：
 *   PORT           监听端口（默认 8787）
 *   UPSTREAM_URL   上游 /chat/completions 地址
 *   UPSTREAM_KEY   上游 API Key
 *   RELAY_KEYS     允许的客户端 Key，逗号分隔；留空 = 不校验
 *   DAILY_LIMIT    每个客户端 Key 每天最多请求数；0 = 不限
 *   QUOTA_FILE     计数文件（默认 ./quota.json）
 *   BACKUP_DIR     配置备份落盘目录（默认 ./backups）
 *   LOG_DIR        日志上传落盘目录（默认 ./logs）
 *   ASSIST_DIR     远程协助帧与指令落盘目录（默认 ./assist）
 *   HISTORY_DIR    聊天记录云同步落盘目录（默认 ./history）
 */
import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';

const PORT = Number(process.env.PORT || 8787);
const UPSTREAM_URL = process.env.UPSTREAM_URL || 'https://api.openai.com/v1/chat/completions';
const UPSTREAM_KEY = process.env.UPSTREAM_KEY || '';
const RELAY_KEYS = (process.env.RELAY_KEYS || '').split(',').map((s) => s.trim()).filter(Boolean);
const DAILY_LIMIT = Number(process.env.DAILY_LIMIT || 0);
const QUOTA_FILE = process.env.QUOTA_FILE || path.join(process.cwd(), 'quota.json');
const BACKUP_DIR = process.env.BACKUP_DIR || path.join(process.cwd(), 'backups');
const LOG_DIR = process.env.LOG_DIR || path.join(process.cwd(), 'logs');
const ASSIST_DIR = process.env.ASSIST_DIR || path.join(process.cwd(), 'assist');
const HISTORY_DIR = process.env.HISTORY_DIR || path.join(process.cwd(), 'history');
const BACKUP_ID_RE = /^[A-Za-z0-9_-]{1,64}$/;
const HISTORY_ID_RE = /^[A-Za-z0-9_-]{1,64}$/;

function loadQuota() {
  try { return JSON.parse(fs.readFileSync(QUOTA_FILE, 'utf8')); } catch { return {}; }
}
function saveQuota(q) {
  try { fs.writeFileSync(QUOTA_FILE, JSON.stringify(q)); } catch { /* ignore */ }
}
const quota = loadQuota();
const today = () => new Date().toISOString().slice(0, 10);

function checkAuth(req) {
  if (RELAY_KEYS.length === 0) return { ok: true, key: 'open' };
  const auth = req.headers['authorization'] || '';
  const token = auth.startsWith('Bearer ') ? auth.slice(7).trim() : '';
  if (!token || !RELAY_KEYS.includes(token)) return { ok: false, key: '' };
  return { ok: true, key: token };
}

function quotaLeft(key) {
  if (DAILY_LIMIT <= 0) return Infinity;
  const day = today();
  const used = (quota[day] && quota[day][key]) || 0;
  return Math.max(0, DAILY_LIMIT - used);
}

function incQuota(key) {
  if (DAILY_LIMIT <= 0) return;
  const day = today();
  quota[day] = quota[day] || {};
  quota[day][key] = (quota[day][key] || 0) + 1;
  for (const k of Object.keys(quota)) if (k !== day) delete quota[k];
  saveQuota(quota);
}

function json(res, status, obj) {
  res.writeHead(status, { 'content-type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(obj));
}

async function readBodyBuffer(req) {
  const chunks = [];
  for await (const c of req) chunks.push(c);
  return Buffer.concat(chunks);
}

async function readBody(req) {
  return (await readBodyBuffer(req)).toString('utf8');
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);

  if (req.method === 'GET' && url.pathname === '/healthz') {
    return json(res, 200, {
      ok: true,
      upstream: UPSTREAM_URL,
      keys: RELAY_KEYS.length,
      dailyLimit: DAILY_LIMIT,
    });
  }

  // 配置备份：PUT 保存 / GET 取回（id 仅允许 [A-Za-z0-9_-]{1,64}）
  if (url.pathname.startsWith('/backup/')) {
    const id = url.pathname.slice('/backup/'.length);
    if (!BACKUP_ID_RE.test(id)) return json(res, 400, { error: { message: 'invalid backup id' } });
    const file = path.join(BACKUP_DIR, `${id}.json`);

    if (req.method === 'PUT') {
      const body = await readBody(req);
      try {
        fs.mkdirSync(BACKUP_DIR, { recursive: true });
        fs.writeFileSync(file, body);
      } catch (e) {
        return json(res, 500, { error: { message: 'backup write failed: ' + (e && e.message ? e.message : e) } });
      }
      return json(res, 200, { ok: true });
    }

    if (req.method === 'GET') {
      let text;
      try {
        text = fs.readFileSync(file, 'utf8');
      } catch {
        return json(res, 404, { error: { message: 'backup not found' } });
      }
      res.writeHead(200, { 'content-type': 'application/json; charset=utf-8' });
      return res.end(text);
    }

    return json(res, 405, { error: { message: 'method not allowed' } });
  }

  // 聊天记录云同步：PUT 保存 / GET 取回（id 仅允许 [A-Za-z0-9_-]{1,64}）
  if (url.pathname.startsWith('/history/')) {
    const id = url.pathname.slice('/history/'.length);
    if (!HISTORY_ID_RE.test(id)) return json(res, 400, { error: { message: 'invalid history id' } });
    const file = path.join(HISTORY_DIR, `${id}.json`);

    if (req.method === 'PUT') {
      const body = await readBody(req);
      try {
        fs.mkdirSync(HISTORY_DIR, { recursive: true });
        fs.writeFileSync(file, body);
      } catch (e) {
        return json(res, 500, { error: { message: 'history write failed: ' + (e && e.message ? e.message : e) } });
      }
      return json(res, 200, { ok: true });
    }

    if (req.method === 'GET') {
      let text;
      try {
        text = fs.readFileSync(file, 'utf8');
      } catch {
        return json(res, 404, { error: { message: 'history not found' } });
      }
      res.writeHead(200, { 'content-type': 'application/json; charset=utf-8' });
      return res.end(text);
    }

    return json(res, 405, { error: { message: 'method not allowed' } });
  }

  // 远程协助：屏幕帧上传（PUT 覆盖）/ 拉取最新帧（GET）
  if (url.pathname === '/assist/frame') {
    const frameFile = path.join(ASSIST_DIR, 'frame.jpg');

    if (req.method === 'PUT') {
      const body = await readBodyBuffer(req);
      try {
        fs.mkdirSync(ASSIST_DIR, { recursive: true });
        fs.writeFileSync(frameFile, body);
      } catch (e) {
        return json(res, 500, { error: { message: 'frame write failed: ' + (e && e.message ? e.message : e) } });
      }
      return json(res, 200, { ok: true });
    }

    if (req.method === 'GET') {
      let data;
      try {
        data = fs.readFileSync(frameFile);
      } catch {
        return json(res, 404, { error: { message: 'frame not found' } });
      }
      res.writeHead(200, {
        'content-type': 'image/jpeg',
        'content-length': data.length,
        'cache-control': 'no-store',
      });
      return res.end(data);
    }

    return json(res, 405, { error: { message: 'method not allowed' } });
  }

  // 远程协助：指令追加（POST JSON → cmds.jsonl）/ 游标拉取（GET ?since=n）
  if (url.pathname === '/assist/cmd') {
    const cmdFile = path.join(ASSIST_DIR, 'cmds.jsonl');

    if (req.method === 'POST') {
      let cmd;
      try {
        cmd = JSON.parse(await readBody(req));
      } catch {
        return json(res, 400, { error: { message: 'invalid json body' } });
      }
      if (cmd === null || typeof cmd !== 'object' || Array.isArray(cmd)) {
        return json(res, 400, { error: { message: 'cmd must be a json object' } });
      }
      try {
        fs.mkdirSync(ASSIST_DIR, { recursive: true });
        fs.appendFileSync(cmdFile, JSON.stringify(cmd) + '\n');
      } catch (e) {
        return json(res, 500, { error: { message: 'cmd write failed: ' + (e && e.message ? e.message : e) } });
      }
      return json(res, 200, { ok: true });
    }

    if (req.method === 'GET') {
      const rawSince = Number.parseInt(url.searchParams.get('since') || '0', 10);
      const since = Number.isFinite(rawSince) && rawSince > 0 ? rawSince : 0;
      const cmds = [];
      try {
        const text = fs.readFileSync(cmdFile, 'utf8');
        for (const line of text.split('\n')) {
          const trimmed = line.trim();
          if (!trimmed) continue;
          try {
            const parsed = JSON.parse(trimmed);
            if (parsed !== null && typeof parsed === 'object' && !Array.isArray(parsed)) cmds.push(parsed);
          } catch { /* 跳过损坏行 */ }
        }
      } catch { /* 尚无指令文件 */ }
      const start = Math.min(since, cmds.length);
      const items = cmds.slice(start).map((cmd, i) => ({ index: start + i, ...cmd }));
      return json(res, 200, { items, next: start + items.length });
    }

    return json(res, 405, { error: { message: 'method not allowed' } });
  }

  // 日志上传：追加到 LOG_DIR/relay-YYYY-MM-DD.log
  if (req.method === 'POST' && url.pathname === '/log') {
    const body = await readBody(req);
    try {
      fs.mkdirSync(LOG_DIR, { recursive: true });
      const file = path.join(LOG_DIR, `relay-${today()}.log`);
      const entry = body.length === 0 || body.endsWith('\n') ? body : body + '\n';
      fs.appendFileSync(file, entry);
    } catch (e) {
      return json(res, 500, { error: { message: 'log write failed: ' + (e && e.message ? e.message : e) } });
    }
    return json(res, 200, { ok: true });
  }

  if (req.method === 'POST' && (url.pathname === '/v1/chat/completions' || url.pathname === '/chat/completions')) {
    const auth = checkAuth(req);
    if (!auth.ok) return json(res, 401, { error: { message: 'invalid relay key' } });
    if (quotaLeft(auth.key) <= 0) return json(res, 429, { error: { message: 'daily quota exceeded' } });

    let payload;
    try {
      payload = JSON.parse(await readBody(req));
    } catch {
      return json(res, 400, { error: { message: 'invalid json body' } });
    }

    const stream = payload.stream === true;
    incQuota(auth.key);

    try {
      const upstream = await fetch(UPSTREAM_URL, {
        method: 'POST',
        headers: {
          'content-type': 'application/json',
          authorization: `Bearer ${UPSTREAM_KEY}`,
        },
        body: JSON.stringify(payload),
      });

      if (!upstream.ok) {
        const text = await upstream.text();
        res.writeHead(upstream.status, {
          'content-type': upstream.headers.get('content-type') || 'application/json',
        });
        return res.end(text);
      }

      if (stream) {
        res.writeHead(200, {
          'content-type': 'text/event-stream; charset=utf-8',
          'cache-control': 'no-cache',
          connection: 'keep-alive',
        });
        const reader = upstream.body.getReader();
        while (true) {
          const { done, value } = await reader.read();
          if (done) break;
          res.write(Buffer.from(value));
        }
        return res.end();
      }

      const text = await upstream.text();
      res.writeHead(200, { 'content-type': 'application/json; charset=utf-8' });
      return res.end(text);
    } catch (e) {
      return json(res, 502, { error: { message: 'upstream error: ' + (e && e.message ? e.message : e) } });
    }
  }

  json(res, 404, { error: { message: 'not found' } });
});

server.listen(PORT, () => {
  console.log(`[echoreply-relay] http://0.0.0.0:${PORT} upstream=${UPSTREAM_URL} keys=${RELAY_KEYS.length} dailyLimit=${DAILY_LIMIT}`);
});
