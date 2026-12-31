#!/usr/bin/env node
/**
 * relay 自测：起一个 mock 上游 + 本服务，验证 非流式 / 流式 / 鉴权 / 每日限额 / 备份 / 远程协助 / 聊天记录同步 / 日志。
 * 运行：node test.mjs
 */
import http from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { spawn } from 'node:child_process';
import assert from 'node:assert/strict';
import { fileURLToPath } from 'node:url';

function listen(server) {
  return new Promise((resolve) => server.listen(0, '127.0.0.1', () => resolve(server.address().port)));
}

// 1) mock 上游
const upstream = http.createServer(async (req, res) => {
  const chunks = [];
  for await (const c of req) chunks.push(c);
  const payload = JSON.parse(Buffer.concat(chunks).toString('utf8'));
  if (payload.stream) {
    res.writeHead(200, { 'content-type': 'text/event-stream' });
    res.write('data: {"choices":[{"delta":{"content":"你"}}]}\n\n');
    res.write('data: {"choices":[{"delta":{"content":"好"}}]}\n\n');
    res.write('data: [DONE]\n\n');
    res.end();
  } else {
    res.writeHead(200, { 'content-type': 'application/json' });
    res.end(JSON.stringify({ choices: [{ message: { role: 'assistant', content: '可用' } }] }));
  }
});
const upstreamPort = await listen(upstream);

// 2) 启动 relay 子进程（备份 / 日志目录用临时目录，避免污染仓库）
const relayPort = 18000 + Math.floor(Math.random() * 1000);
const tmpRoot = fs.mkdtempSync(path.join(os.tmpdir(), 'echoreply-relay-test-'));
const backupDir = path.join(tmpRoot, 'backups');
const logDir = path.join(tmpRoot, 'logs');
const assistDir = path.join(tmpRoot, 'assist');
const historyDir = path.join(tmpRoot, 'history');
const child = spawn(process.execPath, [fileURLToPath(new URL('./server.mjs', import.meta.url))], {
  env: {
    ...process.env,
    PORT: String(relayPort),
    UPSTREAM_URL: `http://127.0.0.1:${upstreamPort}/v1/chat/completions`,
    UPSTREAM_KEY: 'test-upstream-key',
    RELAY_KEYS: 'k1',
    DAILY_LIMIT: '2',
    QUOTA_FILE: `/tmp/echoreply-relay-test-${process.pid}.json`,
    BACKUP_DIR: backupDir,
    LOG_DIR: logDir,
    ASSIST_DIR: assistDir,
    HISTORY_DIR: historyDir,
  },
  stdio: 'ignore',
});

const base = `http://127.0.0.1:${relayPort}`;
async function waitReady() {
  for (let i = 0; i < 50; i++) {
    try {
      const r = await fetch(base + '/healthz');
      if (r.ok) return;
    } catch { /* retry */ }
    await new Promise((r) => setTimeout(r, 100));
  }
  throw new Error('relay did not start');
}

try {
  await waitReady();

  const health = await (await fetch(base + '/healthz')).json();
  assert.equal(health.ok, true);
  assert.equal(health.keys, 1);
  assert.equal(health.dailyLimit, 2);

  // 鉴权失败
  const unauth = await fetch(base + '/v1/chat/completions', {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer wrong' },
    body: JSON.stringify({ model: 'm', messages: [] }),
  });
  assert.equal(unauth.status, 401);

  // 非流式
  const r1 = await fetch(base + '/v1/chat/completions', {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer k1' },
    body: JSON.stringify({ model: 'm', messages: [{ role: 'user', content: 'hi' }] }),
  });
  assert.equal(r1.status, 200);
  const j1 = await r1.json();
  assert.equal(j1.choices[0].message.content, '可用');

  // 流式
  const r2 = await fetch(base + '/v1/chat/completions', {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer k1' },
    body: JSON.stringify({ model: 'm', messages: [{ role: 'user', content: 'hi' }], stream: true }),
  });
  assert.equal(r2.status, 200);
  const text = await r2.text();
  assert.ok(text.includes('"content":"你"'));
  assert.ok(text.includes('[DONE]'));

  // 第 3 次触发每日限额
  const r3 = await fetch(base + '/v1/chat/completions', {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer k1' },
    body: JSON.stringify({ model: 'm', messages: [] }),
  });
  assert.equal(r3.status, 429);

  // 备份：PUT → GET 取回一致
  const backupPayload = JSON.stringify({ schema: 1, model: { name: 'demo' }, note: '备份测试' });
  const putRes = await fetch(base + '/backup/echoreply', {
    method: 'PUT',
    headers: { 'content-type': 'application/json' },
    body: backupPayload,
  });
  assert.equal(putRes.status, 200);
  assert.deepEqual(await putRes.json(), { ok: true });
  const getRes = await fetch(base + '/backup/echoreply');
  assert.equal(getRes.status, 200);
  assert.ok((getRes.headers.get('content-type') || '').includes('application/json'));
  assert.equal(await getRes.text(), backupPayload);
  assert.ok(fs.existsSync(path.join(backupDir, 'echoreply.json')));

  // 不存在的备份 → 404
  const missRes = await fetch(base + '/backup/not-exist');
  assert.equal(missRes.status, 404);

  // 非法 id → 400
  const badPut = await fetch(base + '/backup/bad.id', { method: 'PUT', body: '{}' });
  assert.equal(badPut.status, 400);
  const badGet = await fetch(base + '/backup/bad.id');
  assert.equal(badGet.status, 400);
  const tooLong = await fetch(base + '/backup/' + 'a'.repeat(65), { method: 'PUT', body: '{}' });
  assert.equal(tooLong.status, 400);

  // 远程协助：frame PUT → GET 字节一致（无帧时 404）
  const frameMiss = await fetch(base + '/assist/frame');
  assert.equal(frameMiss.status, 404);
  const jpegBytes = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0x00, 0x10, 0x4a, 0x46, 0x49, 0x46, 0x00, 0x01, 0xff, 0xd9]);
  const framePut = await fetch(base + '/assist/frame', { method: 'PUT', body: jpegBytes });
  assert.equal(framePut.status, 200);
  assert.deepEqual(await framePut.json(), { ok: true });
  const frameGet = await fetch(base + '/assist/frame');
  assert.equal(frameGet.status, 200);
  assert.ok((frameGet.headers.get('content-type') || '').includes('image/jpeg'));
  assert.deepEqual(Buffer.from(await frameGet.arrayBuffer()), jpegBytes);
  assert.ok(fs.existsSync(path.join(assistDir, 'frame.jpg')));
  // 覆盖写入
  const jpegBytes2 = Buffer.from([0xff, 0xd8, 0xff, 0xe0, 0x01, 0x02, 0x03, 0xff, 0xd9]);
  const framePut2 = await fetch(base + '/assist/frame', { method: 'PUT', body: jpegBytes2 });
  assert.equal(framePut2.status, 200);
  assert.deepEqual(Buffer.from(await (await fetch(base + '/assist/frame')).arrayBuffer()), jpegBytes2);

  // 远程协助：cmd POST → GET 顺序 / 游标
  const cmdEmpty = await (await fetch(base + '/assist/cmd?since=0')).json();
  assert.deepEqual(cmdEmpty, { items: [], next: 0 });
  for (const cmd of [{ cmd: 'back' }, { cmd: 'tap', x: 0.5, y: 0.25 }, { cmd: 'text', text: 'hi' }]) {
    const r = await fetch(base + '/assist/cmd', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify(cmd),
    });
    assert.equal(r.status, 200);
    assert.deepEqual(await r.json(), { ok: true });
  }
  const cmdAll = await (await fetch(base + '/assist/cmd?since=0')).json();
  assert.equal(cmdAll.next, 3);
  assert.equal(cmdAll.items.length, 3);
  assert.deepEqual(cmdAll.items[0], { index: 0, cmd: 'back' });
  assert.deepEqual(cmdAll.items[1], { index: 1, cmd: 'tap', x: 0.5, y: 0.25 });
  assert.deepEqual(cmdAll.items[2], { index: 2, cmd: 'text', text: 'hi' });
  const cmdTail = await (await fetch(base + '/assist/cmd?since=2')).json();
  assert.equal(cmdTail.next, 3);
  assert.deepEqual(cmdTail.items, [{ index: 2, cmd: 'text', text: 'hi' }]);
  const cmdNone = await (await fetch(base + '/assist/cmd?since=3')).json();
  assert.deepEqual(cmdNone, { items: [], next: 3 });
  const cmdBadSince = await (await fetch(base + '/assist/cmd?since=abc')).json();
  assert.equal(cmdBadSince.items.length, 3);
  assert.equal(cmdBadSince.next, 3);
  assert.equal(fs.readFileSync(path.join(assistDir, 'cmds.jsonl'), 'utf8').trim().split('\n').length, 3);
  const badCmd = await fetch(base + '/assist/cmd', {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: '{bad',
  });
  assert.equal(badCmd.status, 400);
  const arrayCmd = await fetch(base + '/assist/cmd', {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: '[1,2]',
  });
  assert.equal(arrayCmd.status, 400);

  // 聊天记录云同步：history PUT → GET 取回一致
  const historyPayload = JSON.stringify({ talker: 'demo', replyHistory: [], recallRecords: [{ text: '撤回测试' }] });
  const historyPut = await fetch(base + '/history/demo_1', {
    method: 'PUT',
    headers: { 'content-type': 'application/json' },
    body: historyPayload,
  });
  assert.equal(historyPut.status, 200);
  assert.deepEqual(await historyPut.json(), { ok: true });
  const historyGet = await fetch(base + '/history/demo_1');
  assert.equal(historyGet.status, 200);
  assert.ok((historyGet.headers.get('content-type') || '').includes('application/json'));
  assert.equal(await historyGet.text(), historyPayload);
  assert.ok(fs.existsSync(path.join(historyDir, 'demo_1.json')));
  const historyMiss = await fetch(base + '/history/not-exist');
  assert.equal(historyMiss.status, 404);
  const historyBadPut = await fetch(base + '/history/bad.id', { method: 'PUT', body: '{}' });
  assert.equal(historyBadPut.status, 400);
  const historyBadGet = await fetch(base + '/history/bad.id');
  assert.equal(historyBadGet.status, 400);
  const historyTooLong = await fetch(base + '/history/' + 'a'.repeat(65), { method: 'PUT', body: '{}' });
  assert.equal(historyTooLong.status, 400);

  // 日志上传：POST → 200 且落盘到 relay-YYYY-MM-DD.log
  const logBody = '[2026-01-01 00:00:00] test log line';
  const logRes = await fetch(base + '/log', {
    method: 'POST',
    headers: { 'content-type': 'text/plain; charset=utf-8' },
    body: logBody,
  });
  assert.equal(logRes.status, 200);
  assert.deepEqual(await logRes.json(), { ok: true });
  const logFiles = fs.readdirSync(logDir).filter((f) => /^relay-\d{4}-\d{2}-\d{2}\.log$/.test(f));
  assert.equal(logFiles.length, 1);
  assert.ok(fs.readFileSync(path.join(logDir, logFiles[0]), 'utf8').includes(logBody));

  console.log('[relay test] OK: healthz / auth / non-stream / stream / daily-limit / backup / assist / history / log');
} finally {
  child.kill('SIGTERM');
  upstream.close();
  try { fs.rmSync(tmpRoot, { recursive: true, force: true }); } catch { /* ignore */ }
}
