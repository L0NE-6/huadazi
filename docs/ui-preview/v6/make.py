#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""v6 三个方向（A 拟物 / B 液态玻璃景深 / C 动效流式）预览稿 → 截图。"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

BASE = """
*{box-sizing:border-box;margin:0;padding:0;}
html,body{font-family:"Noto Sans CJK SC","Noto Sans SC",sans-serif;-webkit-font-smoothing:antialiased;}
.phone{width:390px;height:844px;position:relative;overflow:hidden;}
"""

# ---------------- A 拟物 ----------------
A_CSS = """
body{background:#0b0c0e;}
.a{width:390px;height:844px;background:#E8E8EA;color:#19191B;padding:20px 18px 0;position:relative;overflow:hidden;}
.a h1{font-size:30px;font-weight:800;letter-spacing:-.4px;}
.a .sub{font-size:13px;color:#6C6C74;margin-top:4px;}
.a .numcard{margin-top:16px;background:linear-gradient(180deg,#F8F8F9,#ECECEE);border:1px solid rgba(0,0,0,.10);border-radius:24px;padding:18px 20px;
  box-shadow:inset 0 1px 0 #fffffff2, 0 2px 5px -2px #0000001f, 0 8px 20px -10px #00000026;}
.a .num{font-size:46px;font-weight:800;letter-spacing:-1px;}
.a .lbl{font-size:12.5px;color:#6C6C74;margin-top:2px;}
.a .btns{display:flex;gap:10px;margin-top:16px;}
.k{flex:1;height:46px;border-radius:12px;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:700;cursor:pointer;position:relative;}
.k.primary{background:linear-gradient(180deg,#f8f8f9,#e9e9eb);border:1px solid #0000001f;
  box-shadow:inset 0 1px 0 #fffffff2, inset 0 -1px 0 #00000006, 0 1px 2px #0000000f, 0 2px 5px -2px #0000001f;}
.k.primary::before{content:"";position:absolute;inset:1px;border-radius:11px;background:linear-gradient(180deg,#ffffffd9,#fff0 45%);pointer-events:none;}
.k.down{transform:translateY(1.5px);background:linear-gradient(180deg,#e6e6e8,#ededee);
  box-shadow:inset 0 1px 2px #0000001f, 0 1px 0 #ffffffe6;}
.k.dark{background:linear-gradient(180deg,#2a2a2c,#1b1b1d);color:#fff;border:1px solid #08080a;
  box-shadow:inset 0 1px 0 #ffffff42, 0 1px 2px #0003, 0 3px 8px -2px #00000047;}
.a .card{margin-top:14px;background:linear-gradient(180deg,#F6F6F7,#EFEFF1);border:1px solid rgba(0,0,0,.08);border-radius:24px;padding:6px 16px;
  box-shadow:inset 0 1px 0 #fffffff2, 0 2px 6px -2px #0000001f;}
.a .row{display:flex;align-items:center;gap:10px;min-height:54px;font-size:15px;}
.a .row+.row{border-top:1px solid rgba(0,0,0,.06);}
.a .row .ic{width:22px;text-align:center;color:#6C6C74;}
.a .row .val{margin-left:auto;font-size:13px;color:#6C6C74;}
.a .bubbles{display:flex;flex-direction:column;gap:8px;margin-top:14px;}
.bub{max-width:78%;padding:10px 14px;border-radius:18px;font-size:13.5px;line-height:1.45;}
.bub.them{align-self:flex-start;background:linear-gradient(180deg,#fff,#f2f3f5);border:1px solid rgba(15,23,42,.14);
  box-shadow:inset 0 2px 0 #fff, inset 0 -2px 0 rgba(15,23,42,.06), 0 2px 4px rgba(15,23,42,.06), 0 8px 18px -8px rgba(15,23,42,.18);}
.bub.me{align-self:flex-end;color:#fff;background:linear-gradient(180deg,#485164,#273042);border:1px solid #12161f;
  box-shadow:inset 0 2px 0 #ffffff2e, inset 0 2px 6px #ffffff14, inset 0 -2px 0 #00000038, 0 2px 4px rgba(15,23,42,.18), 0 10px 22px -8px rgba(15,23,42,.36);}
.a .ring{position:absolute;right:18px;top:64px;width:120px;height:120px;border-radius:50%;
  background:radial-gradient(circle, rgba(255,175,60,0) 40%, rgba(255,175,60,.45) 62%, rgba(255,140,50,0) 72%);
  border:2px solid rgba(255,160,70,.5);filter:blur(.4px);}
.a .nav{position:absolute;left:50%;bottom:18px;transform:translateX(-50%);display:flex;gap:4px;padding:6px;border-radius:999px;
  background:linear-gradient(180deg,#F6F6F7,#E9E9EB);border:1px solid #0000001f;
  box-shadow:inset 0 1px 0 #fffffff2, 0 1px 2px #0000000f, 0 3px 8px -2px #00000026;}
.a .nav .ni{width:48px;height:44px;border-radius:999px;display:grid;place-items:center;color:#7A7A82;font-size:17px;}
.a .nav .ni.on{background:linear-gradient(180deg,#2a2a2c,#1b1b1d);color:#fff;box-shadow:inset 0 1px 0 #ffffff42, 0 2px 6px -2px #00000047;}
"""

A_HTML = """
<div class="a">
  <div class="ring"></div>
  <h1>EchoReply</h1>
  <div class="sub">拟物质感 · 五层材质按键</div>
  <div class="numcard"><div class="num">12</div><div class="lbl">今日回复 / 次</div></div>
  <div class="btns">
    <div class="k primary">去试答</div>
    <div class="k down">按下</div>
    <div class="k dark">配置</div>
  </div>
  <div class="bubbles">
    <div class="bub them">今天好累啊，不想上班了……</div>
    <div class="bub me">辛苦了，今天先好好休息吧。</div>
  </div>
  <div class="card">
    <div class="row"><div class="ic">◉</div><div>模型</div><div class="val">deepseek-chat</div></div>
    <div class="row"><div class="ic">✎</div><div>语气</div><div class="val">简洁</div></div>
    <div class="row"><div class="ic">⚙</div><div>设置</div><div class="val">›</div></div>
  </div>
  <div class="nav"><div class="ni on">◈</div><div class="ni">✎</div><div class="ni">◉</div><div class="ni">⚙</div></div>
</div>
"""

# ---------------- B 液态玻璃 / 景深 ----------------
B_CSS = """
body{background:#0b0c0e;}
.b{width:390px;height:844px;position:relative;overflow:hidden;color:#EAF2FF;
  background:radial-gradient(120% 80% at 15% 10%, #17325e 0%, #0a1024 45%, #05070F 100%);}
.b .blob{position:absolute;border-radius:50%;filter:blur(46px);opacity:.75;}
.b .b1{width:300px;height:300px;left:-80px;top:-40px;background:#1c6dff;}
.b .b2{width:260px;height:260px;right:-70px;top:180px;background:#7a4dff;}
.b .b3{width:280px;height:280px;left:40px;bottom:-80px;background:#0fa7b8;}
.b .wrap{position:relative;padding:20px 18px 0;}
.b h1{font-size:30px;font-weight:800;letter-spacing:-.4px;}
.b .sub{font-size:13px;color:#9FB2D4;margin-top:4px;}
.b .pill{display:inline-flex;align-items:center;gap:6px;margin-top:10px;padding:6px 12px;border-radius:999px;font-size:12px;
  background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.22);backdrop-filter:blur(12px);}
.b .dot{width:7px;height:7px;border-radius:50%;background:#5CE1FF;box-shadow:0 0 10px #5CE1FF;}
.b .ringwrap{position:relative;width:190px;height:190px;margin:14px auto 0;display:grid;place-items:center;}
.b .ring{position:absolute;inset:0;border-radius:50%;padding:10px;
  background:conic-gradient(from 200deg,#5CE1FF,#A78BFF,#FF6EB4,#5CE1FF);
  -webkit-mask:linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);-webkit-mask-composite:xor;mask-composite:exclude;filter:blur(.3px);}
.b .ring2{position:absolute;inset:10px;border-radius:50%;border:1px solid rgba(255,255,255,.18);}
.b .ringnum{font-size:52px;font-weight:800;letter-spacing:-1.5px;text-shadow:0 0 24px rgba(92,225,255,.45);}
.b .ringlbl{font-size:12px;color:#9FB2D4;margin-top:-4px;}
.b .glass{margin-top:14px;border-radius:28px;padding:16px;position:relative;
  background:linear-gradient(180deg,rgba(255,255,255,.16),rgba(255,255,255,.06));
  border:1px solid rgba(255,255,255,.24);backdrop-filter:blur(16px) saturate(180%);-webkit-backdrop-filter:blur(16px) saturate(180%);
  box-shadow:0 6px 24px rgba(0,0,0,.32), inset 0 1px 0 rgba(255,255,255,.55), inset 0 -1px 0 rgba(255,255,255,.12);}
.b .g3{display:grid;grid-template-columns:1fr 1fr 1fr;gap:10px;margin-top:14px;}
.b .g3 .glass{margin-top:0;padding:14px;border-radius:24px;}
.b .gv{font-size:18px;font-weight:800;}
.b .gl{font-size:11.5px;color:#A9BCDD;margin-top:2px;}
.b .row{display:flex;align-items:center;gap:10px;min-height:44px;font-size:14px;}
.b .row+.row{border-top:1px solid rgba(255,255,255,.12);}
.b .row .val{margin-left:auto;color:#A9BCDD;font-size:13px;}
.b .btns{display:flex;gap:10px;margin-top:14px;}
.b .btn{flex:1;height:46px;border-radius:999px;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:700;}
.b .btn.pri{background:linear-gradient(135deg,#5CE1FF,#A78BFF);color:#06121F;box-shadow:0 8px 24px -8px rgba(92,225,255,.7), inset 0 1px 0 rgba(255,255,255,.6);}
.b .btn.sec{background:rgba(255,255,255,.10);border:1px solid rgba(255,255,255,.26);backdrop-filter:blur(12px);color:#EAF2FF;}
.b .nav{position:absolute;left:50%;bottom:18px;transform:translateX(-50%);display:flex;align-items:center;gap:2px;padding:6px;border-radius:999px;
  background:rgba(255,255,255,.12);border:1px solid rgba(255,255,255,.26);backdrop-filter:blur(18px) saturate(170%);-webkit-backdrop-filter:blur(18px) saturate(170%);
  box-shadow:0 8px 26px rgba(0,0,0,.4), inset 0 1px 0 rgba(255,255,255,.5);}
.b .nav .ni{height:44px;min-width:44px;padding:0 12px;border-radius:999px;display:flex;align-items:center;gap:6px;font-size:12.5px;color:#C6D5EE;white-space:nowrap;}
.b .nav .ni.on{background:rgba(92,225,255,.22);color:#fff;font-weight:700;box-shadow:inset 0 0 0 1px rgba(92,225,255,.5);}
.b .nav .ni span{font-size:16px;}
"""

B_HTML = """
<div class="b">
  <div class="blob b1"></div><div class="blob b2"></div><div class="blob b3"></div>
  <div class="wrap">
    <h1>EchoReply</h1>
    <div class="sub">液态玻璃 · 景深与折射</div>
    <div class="pill"><span class="dot"></span>已就绪 · 今日 12 次</div>
    <div class="ringwrap">
      <div class="ring"></div><div class="ring2"></div>
      <div style="text-align:center"><div class="ringnum">12</div><div class="ringlbl">今日回复</div></div>
    </div>
    <div class="g3">
      <div class="glass"><div class="gv">deepseek</div><div class="gl">模型</div></div>
      <div class="glass"><div class="gv">简洁</div><div class="gl">语气</div></div>
      <div class="glass"><div class="gv">3</div><div class="gl">候选</div></div>
    </div>
    <div class="glass">
      <div class="row"><div>人设</div><div class="val">未设置</div></div>
      <div class="row"><div>自动发送</div><div class="val">关</div></div>
      <div class="row"><div>生效范围</div><div class="val">私聊</div></div>
    </div>
    <div class="btns"><div class="btn pri">去试答</div><div class="btn sec">配置模型</div></div>
  </div>
  <div class="nav"><div class="ni on"><span>◈</span>总览</div><div class="ni"><span>✎</span></div><div class="ni"><span>◉</span></div><div class="ni"><span>⚙</span></div></div>
</div>
"""

# ---------------- C 动效 / 流式 ----------------
C_CSS = """
body{background:#0b0c0e;}
.c{width:390px;height:844px;background:#0F1115;color:#E8ECF4;padding:20px 18px 0;position:relative;overflow:hidden;}
.c h1{font-size:30px;font-weight:800;letter-spacing:-.4px;}
.c .sub{font-size:13px;color:#8B93A7;margin-top:4px;}
.c .tag{display:inline-block;margin-left:8px;padding:2px 8px;border-radius:999px;font-size:11px;color:#35D0BA;border:1px solid rgba(53,208,186,.4);background:rgba(53,208,186,.08);vertical-align:middle;}
.c .card{margin-top:14px;background:#161A21;border:1px solid #232A35;border-radius:18px;padding:16px;}
.c .big{font-size:44px;font-weight:800;letter-spacing:-1px;font-variant-numeric:tabular-nums;}
.c .lbl{font-size:12.5px;color:#8B93A7;margin-top:2px;}
.c .loader{display:flex;align-items:center;gap:10px;margin-top:12px;font-size:12.5px;color:#9B8CFF;}
.c .spin{width:18px;height:18px;border-radius:50%;border:2px solid rgba(155,140,255,.25);border-top-color:#9B8CFF;animation:spin 1s linear infinite;}
@keyframes spin{to{transform:rotate(360deg)}}
.c .stream{font-size:14.5px;line-height:1.7;color:#DCE3F0;min-height:52px;}
.c .caret{display:inline-block;width:2px;height:15px;background:#35D0BA;margin-left:2px;vertical-align:-2px;animation:blink 1s steps(1) infinite;}
@keyframes blink{50%{opacity:0}}
.c .stream .dim{opacity:.35;}
.c .row{display:flex;align-items:center;gap:12px;margin-top:10px;padding:14px 16px;border-radius:18px;background:#161A21;border:1px solid #232A35;}
.c .row .ic{width:34px;height:34px;border-radius:12px;display:grid;place-items:center;background:rgba(53,208,186,.12);color:#35D0BA;font-size:15px;}
.c .row .t{font-size:14.5px;font-weight:600;}
.c .row .s{font-size:12px;color:#8B93A7;margin-top:1px;}
.c .row .ch{margin-left:auto;color:#5B6478;}
.c .btn{margin-top:14px;height:48px;border-radius:14px;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:14.5px;
  background:linear-gradient(135deg,#35D0BA,#9B8CFF);color:#06121A;box-shadow:0 10px 26px -10px rgba(53,208,186,.6);}
.c .nav{position:absolute;left:0;right:0;bottom:0;height:70px;background:#12151B;border-top:1px solid #232A35;display:flex;align-items:center;justify-content:space-around;padding-bottom:6px;}
.c .ni{display:flex;flex-direction:column;align-items:center;gap:3px;font-size:11px;color:#8B93A7;}
.c .ni .p{width:48px;height:28px;border-radius:999px;display:grid;place-items:center;font-size:15px;}
.c .ni.on{color:#35D0BA;font-weight:700;}
.c .ni.on .p{background:rgba(53,208,186,.16);}
"""

C_HTML = """
<div class="c">
  <h1>EchoReply<span class="tag">v1.6.0</span></h1>
  <div class="sub">动效与流式 · AI 回复逐字出现</div>
  <div class="card">
    <div class="big">12</div><div class="lbl">今日回复 / 次</div>
    <div class="loader"><div class="spin"></div>生成中 · Agent 加载态</div>
  </div>
  <div class="card" style="margin-top:12px">
    <div class="stream">辛苦了，今天先好好休息吧。<span class="dim">明天再慢慢来。</span><span class="caret"></span></div>
  </div>
  <div class="row"><div class="ic">✎</div><div><div class="t">去试答</div><div class="s">流式生成 · 弹性入场</div></div><div class="ch">›</div></div>
  <div class="row"><div class="ic">◉</div><div><div class="t">配置模型</div><div class="s">接口 / Key / 模型名</div></div><div class="ch">›</div></div>
  <div class="row"><div class="ic">⚙</div><div><div class="t">打开设置</div><div class="s">回复风格 · 互动 · 数据</div></div><div class="ch">›</div></div>
  <div class="btn">去试答</div>
  <div class="nav">
    <div class="ni on"><div class="p">◈</div>总览</div><div class="ni"><div class="p">✎</div>试答</div>
    <div class="ni"><div class="p">◉</div>模型</div><div class="ni"><div class="p">⚙</div>设置</div>
  </div>
</div>
"""


def main():
    pages = {"a": (A_HTML, A_CSS), "b": (B_HTML, B_CSS), "c": (C_HTML, C_CSS)}
    for k, (html, css) in pages.items():
        with open(os.path.join(HERE, f"v6{k}.html"), "w", encoding="utf-8") as f:
            f.write(f"<!doctype html><html><head><meta charset='utf-8'><style>{BASE}{css}</style></head><body>{html}</body></html>")
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(headless=False, args=["--enable-unsafe-swiftshader"])
        for k in pages:
            pg = b.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
            pg.goto("file://" + os.path.join(HERE, f"v6{k}.html"))
            pg.wait_for_timeout(500)
            pg.screenshot(path=os.path.join(HERE, f"v6{k}.png"))
            pg.close()
            print("shot", k)
        b.close()


if __name__ == "__main__":
    main()
