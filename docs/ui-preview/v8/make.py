#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""v8 合并版预览稿（方案A 简洁 + 方向A 拟物 + 方向B 液态玻璃 + 方向C 动效流式 + v7b 移动端网页）。"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

BASE = """
*{box-sizing:border-box;margin:0;padding:0;}
html,body{font-family:"Noto Sans CJK SC","Noto Sans SC",sans-serif;-webkit-font-smoothing:antialiased;overflow:hidden;}
.phone{width:390px;height:844px;position:relative;overflow:hidden;}
"""

CSS = """
body{background:#0b0c0e;}
.v8{width:390px;height:844px;background:#F5F5F7;color:#111114;position:relative;overflow:hidden;}
.v8 .blob{position:absolute;border-radius:50%;filter:blur(60px);opacity:.5;pointer-events:none;}
.v8 .b1{width:280px;height:280px;left:-90px;top:-60px;background:#A9C7FF;}
.v8 .b2{width:240px;height:240px;right:-80px;top:140px;background:#C9B8FF;}
.v8 .b3{width:260px;height:260px;left:40px;bottom:-60px;background:#9FE3D0;}
.v8 .wrap{position:relative;padding:52px 18px 0;}
.v8 h1{font-size:30px;font-weight:800;letter-spacing:-.4px;}
.v8 .sub{font-size:13px;color:#6B6B72;margin-top:3px;}
.v8 .qa{position:absolute;right:14px;top:50px;display:flex;gap:8px;z-index:3;}
.v8 .qa .b{width:36px;height:36px;border-radius:50%;background:#fff;border:1px solid #E4E4E9;display:grid;place-items:center;color:#6B6B72;font-size:14px;box-shadow:0 1px 2px rgba(0,0,0,.05);}
.v8 .status{margin-top:14px;background:#CDEFD9;border-radius:20px;padding:16px 18px;display:flex;align-items:center;gap:10px;color:#0B3A24;}
.v8 .status .t{font-size:18px;font-weight:800;}
.v8 .status .s{font-size:12.5px;opacity:.85;margin-top:2px;}
.v8 .status .ic{margin-left:auto;font-size:44px;font-weight:800;line-height:1;}
.v8 .numcard{margin-top:10px;background:#fff;border-radius:20px;padding:14px 18px;display:flex;align-items:center;gap:12px;box-shadow:0 1px 2px rgba(0,0,0,.04);}
.v8 .numcard .n{font-size:34px;font-weight:800;font-variant-numeric:tabular-nums;}
.v8 .numcard .l{font-size:12.5px;color:#6B6B72;}
.v8 .label{font-size:12.5px;color:#8A8A90;margin:14px 4px 6px;}
.v8 .row3{display:flex;gap:10px;}
.v8 .card{background:#fff;border-radius:20px;padding:14px;box-shadow:0 1px 2px rgba(0,0,0,.04);}
.v8 .row3 .card{flex:1;}
.v8 .row3 .v{font-size:16px;font-weight:800;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;}
.v8 .row3 .k{font-size:11.5px;color:#6B6B72;margin-top:2px;}
/* 拟物按钮 */
.v8 .btns{display:flex;gap:10px;margin-top:10px;flex-wrap:wrap;}
.k{height:44px;padding:0 18px;border-radius:12px;display:inline-flex;align-items:center;justify-content:center;font-size:14px;font-weight:700;position:relative;}
.k.pri{background:linear-gradient(180deg,#3B82F6,#2563EB);color:#fff;box-shadow:inset 0 1px 0 rgba(255,255,255,.35),inset 0 -1px 0 rgba(0,0,0,.18),0 1px 2px rgba(0,0,0,.12),0 3px 8px -2px rgba(37,99,235,.5);}
.k.sec{background:linear-gradient(180deg,#F8F8F9,#E9E9EB);color:#111114;border:1px solid rgba(0,0,0,.10);
  box-shadow:inset 0 1px 0 rgba(255,255,255,.95),inset 0 -1px 0 rgba(0,0,0,.03),0 1px 2px rgba(0,0,0,.06),0 2px 5px -2px rgba(0,0,0,.12);}
.k.sub{background:transparent;color:#2563EB;}
/* 液态玻璃卡 */
.v8 .glass{margin-top:10px;border-radius:24px;padding:14px 16px;position:relative;overflow:hidden;
  background:linear-gradient(180deg,rgba(255,255,255,.72),rgba(255,255,255,.42));
  border:1px solid rgba(255,255,255,.75);backdrop-filter:blur(18px) saturate(160%);-webkit-backdrop-filter:blur(18px) saturate(160%);
  box-shadow:0 8px 24px -12px rgba(30,40,80,.35),inset 0 1px 0 rgba(255,255,255,.95),inset 0 -1px 0 rgba(255,255,255,.4);}
.v8 .glass .top{display:flex;align-items:center;gap:8px;font-size:12px;color:#3A4A66;}
.v8 .spin{width:14px;height:14px;border-radius:50%;border:2px solid rgba(37,99,235,.25);border-top-color:#2563EB;animation:spin 1s linear infinite;}
@keyframes spin{to{transform:rotate(360deg)}}
.v8 .stream{font-size:14.5px;line-height:1.7;margin-top:8px;color:#172033;}
.v8 .stream .dim{opacity:.3;}
.v8 .caret{display:inline-block;width:2px;height:14px;background:#2563EB;margin-left:2px;vertical-align:-2px;}
.v8 .rows .row{display:flex;align-items:center;min-height:46px;font-size:14.5px;}
.v8 .rows .row+.row{border-top:1px solid #ECECF0;}
.v8 .rows .val{margin-left:auto;color:#6B6B72;font-size:13px;}
/* 底栏：完整态 */
.v8 .bar{position:absolute;left:50%;bottom:16px;transform:translateX(-50%);display:flex;align-items:center;gap:2px;padding:6px;border-radius:999px;
  background:rgba(255,255,255,.78);backdrop-filter:blur(24px) saturate(180%);-webkit-backdrop-filter:blur(24px) saturate(180%);
  border:1px solid rgba(0,0,0,.06);box-shadow:0 10px 30px rgba(0,0,0,.14);}
.v8 .bar .it{height:44px;min-width:44px;display:flex;align-items:center;justify-content:center;border-radius:999px;color:#7A7A82;font-size:17px;white-space:nowrap;}
.v8 .bar .it.on{background:#DCE7FF;color:#1B4FD6;padding:0 14px;gap:6px;font-size:13px;font-weight:700;}
.v8 .bar .it.on span{font-size:17px;}
/* 底栏：收起态（居中胶囊） */
.v8 .cap{position:absolute;left:50%;bottom:16px;transform:translateX(-50%);height:44px;padding:0 14px;border-radius:999px;display:flex;align-items:center;gap:6px;
  background:rgba(255,255,255,.82);backdrop-filter:blur(24px) saturate(180%);-webkit-backdrop-filter:blur(24px) saturate(180%);
  border:1px solid rgba(0,0,0,.06);box-shadow:0 8px 24px rgba(0,0,0,.16);font-size:13px;font-weight:700;color:#1B4FD6;}
.v8 .cap .g{font-size:17px;}
/* 宽屏 */
.wide{width:760px;height:560px;}
.wide .v8{width:760px;height:560px;}
.wide .wrap{padding:24px 100px 0 24px;}
.wide .rail{position:absolute;right:12px;top:50%;transform:translateY(-50%);display:flex;flex-direction:column;gap:6px;padding:8px;border-radius:30px;
  background:rgba(255,255,255,.78);backdrop-filter:blur(24px) saturate(180%);border:1px solid rgba(0,0,0,.06);box-shadow:0 10px 30px rgba(0,0,0,.14);}
.wide .rail .ri{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;color:#7A7A82;font-size:17px;}
.wide .rail .ri.on{background:#DCE7FF;color:#1B4FD6;}
.wide .tip{position:absolute;right:78px;top:50%;transform:translateY(-50%);background:#1E2A25;color:#fff;font-size:12px;padding:6px 10px;border-radius:8px;}
.wide .qav{position:absolute;right:86px;top:calc(50% + 30px);display:flex;flex-direction:column;gap:8px;}
.wide .qav .b{width:36px;height:36px;border-radius:50%;background:#fff;border:1px solid #E4E4E9;display:grid;place-items:center;color:#6B6B72;font-size:14px;}
"""

BODY = """
<div class="v8">
  <div class="blob b1"></div><div class="blob b2"></div><div class="blob b3"></div>
  <div class="qa"><div class="b">＋</div><div class="b">↗</div></div>
  <div class="wrap">
    <h1>EchoReply</h1>
    <div class="sub">本地优先 · BYOK · 开源</div>
    <div class="status"><div><div class="t">已就绪</div><div class="s">今日回复 12 次 · 支持宿主 15 个</div></div><div class="ic">✓</div></div>
    <div class="numcard"><div class="n">12</div><div class="l">今日回复 / 次<br><span style="color:#2563EB">滚动数字</span></div></div>
    <div class="label">概览</div>
    <div class="row3">
      <div class="card"><div class="v">deepseek</div><div class="k">模型</div></div>
      <div class="card"><div class="v">简洁</div><div class="k">语气</div></div>
      <div class="card"><div class="v">3</div><div class="k">候选</div></div>
    </div>
    <div class="label">快捷操作 · 拟物按键</div>
    <div class="btns"><div class="k pri">去试答</div><div class="k sec">配置模型</div><div class="k sub">设置</div></div>
    <div class="label">示例回复 · 液态玻璃 + 流式</div>
    <div class="glass">
      <div class="top"><div class="spin"></div>生成中 · Agent 加载</div>
      <div class="stream">辛苦了，今天先好好休息吧。<span class="dim">明天再慢慢来。</span><span class="caret"></span></div>
    </div>
    <div class="label">当前方案</div>
    <div class="card rows">
      <div class="row">人设<div class="val">未设置</div></div>
      <div class="row">自动发送<div class="val">关</div></div>
      <div class="row">生效范围<div class="val">私聊</div></div>
    </div>
  </div>
  <div class="bar">
    <div class="it on"><span>◈</span>总览</div><div class="it">✎</div><div class="it">◉</div><div class="it">⚙</div>
  </div>
</div>
"""

BODY_CAP = """
<div class="v8">
  <div class="blob b1"></div><div class="blob b2"></div><div class="blob b3"></div>
  <div class="wrap">
    <h1>EchoReply</h1>
    <div class="sub">向下滚动 &gt; 8dp：底栏收成屏幕正中的小胶囊（v7b）</div>
    <div class="status"><div><div class="t">已就绪</div><div class="s">今日回复 12 次 · 支持宿主 15 个</div></div><div class="ic">✓</div></div>
    <div class="label">示例回复 · 液态玻璃 + 流式</div>
    <div class="glass">
      <div class="top"><div class="spin"></div>生成中 · Agent 加载</div>
      <div class="stream">辛苦了，今天先好好休息吧。<span class="dim">明天再慢慢来。</span><span class="caret"></span></div>
    </div>
    <div class="label">检查</div>
    <div class="card rows">
      <div class="row">模型 Key 已配置<div class="val">✓</div></div>
      <div class="row">支持宿主<div class="val">15 个</div></div>
      <div class="row">版本<div class="val">1.6.0</div></div>
    </div>
  </div>
  <div class="cap"><span class="g">◈</span>总览</div>
</div>
"""

BODY_WIDE = """
<div class="v8">
  <div class="blob b1"></div><div class="blob b2"></div><div class="blob b3"></div>
  <div class="wrap">
    <h1>EchoReply</h1>
    <div class="sub">宽屏（≥600dp）：右侧毛玻璃竖轨 + 悬停提示 + 快捷操作（方案 A）</div>
    <div class="status" style="max-width:520px"><div><div class="t">已就绪</div><div class="s">今日回复 12 次 · 支持宿主 15 个</div></div><div class="ic">✓</div></div>
    <div class="row3" style="max-width:520px;margin-top:10px">
      <div class="card"><div class="v">deepseek</div><div class="k">模型</div></div>
      <div class="card"><div class="v">简洁</div><div class="k">语气</div></div>
      <div class="card"><div class="v">3</div><div class="k">候选</div></div>
    </div>
    <div class="btns"><div class="k pri">去试答</div><div class="k sec">配置模型</div><div class="k sub">设置</div></div>
  </div>
  <div class="tip">总览</div>
  <div class="rail"><div class="ri on">◈</div><div class="ri">✎</div><div class="ri">◉</div><div class="ri">⚙</div></div>
  <div class="qav"><div class="b">＋</div><div class="b">↗</div></div>
</div>
"""


def main():
    pages = {
        "v8-home": (f"<div class='phone'>{BODY}</div>", CSS, 390, 844),
        "v8-collapsed": (f"<div class='phone'>{BODY_CAP}</div>", CSS, 390, 844),
        "v8-wide": (f"<div class='phone wide'>{BODY_WIDE}</div>", CSS, 760, 560),
    }
    for k, (body, css, w, h) in pages.items():
        with open(os.path.join(HERE, k + ".html"), "w", encoding="utf-8") as f:
            f.write(f"<!doctype html><html><head><meta charset='utf-8'><style>{BASE}{css}</style></head><body>{body}</body></html>")
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(headless=False, args=["--enable-unsafe-swiftshader"])
        for k, (body, css, w, h) in pages.items():
            pg = b.new_page(viewport={"width": w, "height": h}, device_scale_factor=2)
            pg.goto("file://" + os.path.join(HERE, k + ".html"))
            pg.wait_for_timeout(400)
            pg.screenshot(path=os.path.join(HERE, k + ".png"))
            pg.close()
            print("shot", k)
        b.close()


if __name__ == "__main__":
    main()
