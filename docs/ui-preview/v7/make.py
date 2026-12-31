#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""v7a（015 界面连续性 / iOS 风）与 v7b（023 移动端网页 / 底部折叠 Tab）预览稿。"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

BASE = """
*{box-sizing:border-box;margin:0;padding:0;}
html,body{font-family:"Noto Sans CJK SC","Noto Sans SC",sans-serif;-webkit-font-smoothing:antialiased;}
.phone{width:390px;height:844px;position:relative;overflow:hidden;}
"""

# ---------------- v7a：iOS 列表 + 连续性 ----------------
A_CSS = """
body{background:#0b0c0e;}
.a{background:#F2F2F7;color:#000;padding:0 0 0;height:100%;display:flex;flex-direction:column;}
.a .nav{padding:54px 16px 4px;display:flex;align-items:center;justify-content:space-between;}
.a .nav .back{color:#007AFF;font-size:16px;display:flex;align-items:center;gap:2px;}
.a .nav .r{color:#007AFF;font-size:16px;}
.a .big{padding:2px 16px 8px;font-size:34px;font-weight:800;letter-spacing:-.6px;}
.a .seg{margin:4px 16px 10px;display:flex;background:#E3E3E8;border-radius:9px;padding:2px;}
.a .seg div{flex:1;text-align:center;font-size:13px;font-weight:600;padding:6px 0;border-radius:7px;color:#3C3C43;}
.a .seg .on{background:#fff;box-shadow:0 1px 3px rgba(0,0,0,.12),0 0 0 .5px rgba(0,0,0,.04);}
.a .list{margin:0 16px;background:#fff;border-radius:12px;overflow:hidden;box-shadow:0 0 0 .5px rgba(0,0,0,.04);}
.a .row{display:flex;align-items:center;gap:12px;padding:10px 14px;min-height:60px;}
.a .row+.row{box-shadow:inset 0 .5px 0 #C6C6C8;}
.a .tile{width:44px;height:44px;border-radius:10px;display:grid;place-items:center;color:#fff;font-size:18px;flex:none;}
.a .tt{font-size:17px;font-weight:500;}
.a .ts{font-size:13px;color:#8E8E93;margin-top:1px;}
.a .ch{margin-left:auto;color:#C7C7CC;font-size:18px;}
.a .sec{padding:16px 20px 6px;font-size:13px;color:#6C6C70;text-transform:uppercase;letter-spacing:.3px;}
.a .tabbar{margin-top:auto;height:84px;background:rgba(249,249,249,.94);backdrop-filter:blur(20px);border-top:.5px solid #C6C6C8;
  display:flex;align-items:flex-start;justify-content:space-around;padding-top:8px;}
.a .ti{display:flex;flex-direction:column;align-items:center;gap:2px;font-size:10px;color:#8E8E93;position:relative;width:70px;}
.a .ti .ic{font-size:20px;}
.a .ti.on{color:#007AFF;}
.a .ti.on .cap{position:absolute;top:-4px;width:60px;height:30px;border-radius:999px;background:rgba(0,122,255,.12);}
/* 详情页 */
.a .detail{display:none;}
.d .nav{padding:54px 16px 4px;display:flex;align-items:center;gap:6px;color:#007AFF;font-size:16px;}
.d .big{padding:2px 16px 10px;font-size:34px;font-weight:800;letter-spacing:-.6px;line-height:1.12;}
.d .hero{margin:4px 16px 12px;height:150px;border-radius:16px;background:linear-gradient(135deg,#5B8DEF,#8E6CF0 55%,#F07A8E);display:flex;align-items:flex-end;padding:14px;color:#fff;font-weight:700;}
.d .card{margin:0 16px 10px;background:#fff;border-radius:12px;padding:14px 16px;box-shadow:0 0 0 .5px rgba(0,0,0,.04);}
.d .card .k{font-size:13px;color:#8E8E93;}
.d .card .v{font-size:26px;font-weight:800;margin-top:2px;}
.d .p{margin:0 16px;font-size:15px;color:#3C3C43;line-height:1.65;}
.d .note{margin:12px 16px 0;font-size:12px;color:#8E8E93;}
.d .tabbar{margin-top:auto;height:84px;background:rgba(249,249,249,.94);border-top:.5px solid #C6C6C8;display:flex;align-items:flex-start;justify-content:space-around;padding-top:8px;}
"""

A_LIST = """
<div class="a">
  <div class="nav"><div class="back">‹ 总览</div><div class="r">＋</div></div>
  <div class="big">EchoReply</div>
  <div class="seg"><div class="on">概览</div><div>最近</div><div>收藏</div></div>
  <div class="sec">连续性场景</div>
  <div class="list">
    <div class="row"><div class="tile" style="background:#FF9F0A">◧</div><div><div class="tt">Navigation</div><div class="ts">行标题延续为页面标题</div></div><div class="ch">›</div></div>
    <div class="row"><div class="tile" style="background:#30D158">▣</div><div><div class="tt">Card</div><div class="ts">卡片展开为正文，原路收回</div></div><div class="ch">›</div></div>
    <div class="row"><div class="tile" style="background:#0A84FF">▶</div><div><div class="tt">Player</div><div class="ts">迷你播放条展开为播放页</div></div><div class="ch">›</div></div>
    <div class="row"><div class="tile" style="background:#BF5AF2">⌕</div><div><div class="tt">Search</div><div class="ts">搜索框移至顶部，匹配项上移</div></div><div class="ch">›</div></div>
    <div class="row"><div class="tile" style="background:#FF375F">▥</div><div><div class="tt">Chart</div><div class="ts">数据卡片展开为图表</div></div><div class="ch">›</div></div>
    <div class="row"><div class="tile" style="background:#5E5CE6">☰</div><div><div class="tt">Menu</div><div class="ts">菜单自按钮原位展开</div></div><div class="ch">›</div></div>
    <div class="row"><div class="tile" style="background:#64D2FF">▤</div><div><div class="tt">Tab Bar</div><div class="ts">选中胶囊先伸展，再落位</div></div><div class="ch">›</div></div>
  </div>
  <div class="tabbar">
    <div class="ti on"><div class="cap"></div><div class="ic">◈</div>总览</div>
    <div class="ti"><div class="ic">✎</div>试答</div>
    <div class="ti"><div class="ic">◉</div>模型</div>
    <div class="ti"><div class="ic">⚙</div>设置</div>
  </div>
</div>
"""

A_DETAIL = """
<div class="a d" style="display:flex">
  <div class="nav">‹ 总览</div>
  <div class="big">Navigation</div>
  <div class="hero">共享元素 · 行标题 → 页面标题</div>
  <div class="card"><div class="k">今日回复</div><div class="v">12</div></div>
  <div class="p">点到的元素不先消失再重现：行标题原地放大成页面标题，原标题收为返回按钮；滚动时标题收入顶栏，返回时沿原路收回。</div>
  <div class="note">新内容延后进场（≈ 共享元素移动过半后淡入） · 全程 &lt; 1s</div>
  <div class="tabbar">
    <div class="ti on"><div class="cap"></div><div class="ic">◈</div>总览</div>
    <div class="ti"><div class="ic">✎</div>试答</div>
    <div class="ti"><div class="ic">◉</div>模型</div>
    <div class="ti"><div class="ic">⚙</div>设置</div>
  </div>
</div>
"""

# ---------------- v7b：移动端网页 / 滚动折叠 Tab ----------------
B_CSS = """
body{background:#0b0c0e;}
.b{background:#F5F5F7;color:#111;height:100%;position:relative;overflow:hidden;}
.b .hero{padding:54px 20px 18px;background:#F5F5F7;}
.b .hero h1{font-size:30px;font-weight:800;letter-spacing:-.5px;}
.b .hero p{font-size:14px;color:#6E6E73;margin-top:6px;line-height:1.5;}
.b .cards{padding:0 16px 120px;display:flex;flex-direction:column;gap:10px;}
.b .c{background:#fff;border-radius:16px;padding:16px;box-shadow:0 1px 2px rgba(0,0,0,.04);}
.b .c .k{font-size:13px;color:#6E6E73;}
.b .c .v{font-size:24px;font-weight:800;margin-top:2px;}
.b .c .t{font-size:16px;font-weight:700;}
.b .c .s{font-size:13px;color:#6E6E73;margin-top:3px;line-height:1.5;}
/* 完整底栏 */
.b .bar{position:absolute;left:21px;right:21px;bottom:22px;height:62px;border-radius:999px;display:flex;align-items:center;padding:4px;
  background:rgba(255,255,255,.82);backdrop-filter:blur(20px) saturate(170%);-webkit-backdrop-filter:blur(20px) saturate(170%);
  border:.5px solid rgba(0,0,0,.08);box-shadow:0 10px 30px rgba(0,0,0,.14);}
.b .bar .it{flex:1;display:flex;flex-direction:column;align-items:center;gap:1px;font-size:10px;color:#8E8E93;}
.b .bar .it .g{font-size:20px;}
.b .bar .it.on{color:#0A84FF;font-weight:700;}
/* 收起小胶囊（居中，仅当前项） */
.b .cap{position:absolute;left:50%;bottom:22px;transform:translateX(-50%);height:44px;padding:0 14px;border-radius:999px;display:flex;align-items:center;gap:6px;
  background:rgba(255,255,255,.86);backdrop-filter:blur(20px) saturate(170%);-webkit-backdrop-filter:blur(20px) saturate(170%);
  border:.5px solid rgba(0,0,0,.08);box-shadow:0 8px 24px rgba(0,0,0,.16);font-size:13px;font-weight:700;color:#0A84FF;}
.b .cap .g{font-size:20px;}
.b .strip{position:absolute;left:0;right:0;top:0;height:4px;background:#F5F5F7;}
.b .hint{position:absolute;left:0;right:0;bottom:100px;text-align:center;font-size:12px;color:#8E8E93;}
"""

B_FULL = """
<div class="b">
  <div class="strip"></div>
  <div class="hero"><h1>EchoReply</h1><p>移动端网页适配 · 底部 Tab 随滚动收放</p></div>
  <div class="cards">
    <div class="c"><div class="k">今日回复</div><div class="v">12</div></div>
    <div class="c"><div class="t">模型</div><div class="s">deepseek-chat · 接口 / Key 只存本机</div></div>
    <div class="c"><div class="t">语气</div><div class="s">简洁 · 候选 3 条</div></div>
    <div class="c"><div class="t">当前方案</div><div class="s">人设：未设置 · 自动发送：关 · 生效范围：私聊</div></div>
    <div class="c"><div class="t">快捷入口</div><div class="s">去试答 / 配置模型 / 打开设置</div></div>
    <div class="c"><div class="t">添加到主屏幕</div><div class="s">PWA：standalone · theme-color · 图标 192/512</div></div>
  </div>
  <div class="hint">向上滚动（完整态）</div>
  <div class="bar">
    <div class="it on"><div class="g">◈</div>总览</div><div class="it"><div class="g">✎</div>试答</div>
    <div class="it"><div class="g">◉</div>模型</div><div class="it"><div class="g">⚙</div>设置</div>
  </div>
</div>
"""

B_CAP = """
<div class="b">
  <div class="hero" style="padding-top:30px"><h1>EchoReply</h1><p>向下滚动 &gt; 8px → 底栏收成屏幕正中的小胶囊</p></div>
  <div class="cards">
    <div class="c"><div class="t">向下阅读时收起</div><div class="s">底栏收拢为屏幕正中的小胶囊，仅保留当前项（图标 + 名称）。</div></div>
    <div class="c"><div class="t">需要时再展开</div><div class="s">向上滚动超过 8px、回到顶部附近，或轻点胶囊，底栏恢复完整形态。</div></div>
    <div class="c"><div class="t">避免来回抖动</div><div class="s">忽略轻微抖动与程序跳转；每次收/展都等动画完成后，再响应反方向。</div></div>
    <div class="c"><div class="t">无点击高亮</div><div class="s">关闭默认点击高亮，hover 只在鼠标设备生效。</div></div>
    <div class="c"><div class="t">Safari 取色</div><div class="s">顶边同色细条 + 底栏毛玻璃画在内层，不留灰带。</div></div>
    <div class="c"><div class="t">PWA</div><div class="s">manifest · 图标 · standalone · theme-color。</div></div>
  </div>
  <div class="hint">向下滚动（收起态）</div>
  <div class="cap"><span class="g">◈</span>总览</div>
</div>
"""


def main():
    pages = {
        "v7a-list": (A_LIST, A_CSS),
        "v7a-detail": (A_DETAIL, A_CSS),
        "v7b-full": (B_FULL, B_CSS),
        "v7b-collapsed": (B_CAP, B_CSS),
    }
    for k, (html, css) in pages.items():
        with open(os.path.join(HERE, f"{k}.html"), "w", encoding="utf-8") as f:
            f.write(f"<!doctype html><html><head><meta charset='utf-8'><style>{BASE}{css}</style></head><body><div class='phone'>{html}</div></body></html>")
    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(headless=False, args=["--enable-unsafe-swiftshader"])
        for k in pages:
            pg = b.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
            pg.goto("file://" + os.path.join(HERE, k + ".html"))
            pg.wait_for_timeout(400)
            pg.screenshot(path=os.path.join(HERE, k + ".png"))
            pg.close()
            print("shot", k)
        b.close()


if __name__ == "__main__":
    main()
