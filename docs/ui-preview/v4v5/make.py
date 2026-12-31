#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""UI v4（简洁版）与 v5（设计系统版）预览稿 → 截图。
运行：xvfb-run -a python3 docs/ui-preview/v4v5/make.py
"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

# ---------- 公共 ----------
BASE = """
*{box-sizing:border-box;margin:0;padding:0;}
html,body{font-family:"Noto Sans CJK SC","Noto Sans SC",sans-serif;-webkit-font-smoothing:antialiased;}
.phone{position:relative;overflow:hidden;}
.phone::after{content:"";position:absolute;inset:0;border-radius:44px;pointer-events:none;}
"""

# ============ 方案 A：v4 简洁版（LSPosed / KernelSU 风） ============
V4_CSS = """
body{background:#0b0c0e;}
.phone{width:390px;height:844px;background:#F5F5F7;color:#111114;}
.v4{padding:18px 18px 0;}
.v4 h1{font-size:31px;font-weight:800;letter-spacing:-0.5px;line-height:1.15;}
.v4 .sub{font-size:13px;color:#6B6B72;margin-top:4px;}
.status{margin-top:16px;background:#B7EBCF;border-radius:20px;padding:18px 20px;display:flex;align-items:center;gap:12px;}
.status .t{font-size:20px;font-weight:700;color:#0B3A24;}
.status .s{font-size:13px;color:#1D5A3B;margin-top:2px;}
.status .ic{margin-left:auto;font-size:56px;line-height:1;color:#15803D;font-weight:700;}
.label{font-size:13px;color:#8A8A90;margin:18px 4px 8px;}
.card{background:#fff;border-radius:20px;padding:4px 16px;box-shadow:0 1px 2px rgba(0,0,0,.04);}
.row{display:flex;align-items:center;gap:12px;min-height:56px;}
.row+.row{border-top:1px solid #ECECF0;}
.row .ic{width:22px;text-align:center;color:#6B6B72;font-size:16px;}
.row .tt{font-size:16px;font-weight:500;}
.row .ts{font-size:13px;color:#6B6B72;margin-top:1px;}
.row .val{margin-left:auto;font-size:13px;color:#6B6B72;}
.row .ch{margin-left:auto;color:#B0B0B8;font-size:18px;}
.row .sw{width:46px;height:27px;border-radius:999px;background:#D9D9DF;position:relative;margin-left:auto;}
.row .sw.on{background:#2F7BFF;}
.row .sw::after{content:"";position:absolute;top:2.5px;left:2.5px;width:22px;height:22px;border-radius:50%;background:#fff;box-shadow:0 1px 2px rgba(0,0,0,.2);}
.row .sw.on::after{left:21.5px;}
/* 底部毛玻璃胶囊 */
.dock{position:absolute;left:50%;bottom:18px;transform:translateX(-50%);display:flex;align-items:center;gap:2px;padding:6px;border-radius:999px;
  background:rgba(255,255,255,.72);backdrop-filter:blur(22px) saturate(180%);-webkit-backdrop-filter:blur(22px) saturate(180%);
  border:1px solid rgba(0,0,0,.06);box-shadow:0 10px 30px rgba(0,0,0,.12);}
.dock .it{display:flex;align-items:center;justify-content:center;height:44px;min-width:44px;border-radius:999px;color:#7A7A82;font-size:18px;}
.dock .it.on{background:#DDE7FF;color:#1B4FD6;padding:0 16px;gap:6px;font-size:13px;font-weight:600;white-space:nowrap;min-width:auto;}
.dock .it.on span{font-size:18px;}
.qa{position:absolute;right:14px;top:16px;display:flex;gap:8px;}
.qa .b{width:38px;height:38px;border-radius:50%;background:#fff;border:1px solid #E4E4E9;display:grid;place-items:center;color:#6B6B72;font-size:15px;}
"""

V4_HOME = """
<div class="v4">
  <div class="qa"><div class="b">＋</div><div class="b">↗</div></div>
  <h1>EchoReply</h1>
  <div class="sub">本地优先 · BYOK · 开源</div>
  <div class="status">
    <div><div class="t">已就绪</div><div class="s">今日回复 12 次 · 支持宿主 15 个</div></div>
    <div class="ic">✓</div>
  </div>
  <div class="label">快捷入口</div>
  <div class="card">
    <div class="row"><div class="ic">✎</div><div><div class="tt">去试答</div><div class="ts">用当前模型试一句</div></div><div class="ch">›</div></div>
    <div class="row"><div class="ic">◉</div><div><div class="tt">配置模型</div><div class="ts">接口 / Key / 模型名</div></div><div class="ch">›</div></div>
    <div class="row"><div class="ic">⚙</div><div><div class="tt">打开设置</div><div class="ts">回复风格 · 互动 · 数据</div></div><div class="ch">›</div></div>
  </div>
  <div class="label">当前方案</div>
  <div class="card">
    <div class="row"><div class="tt">人设</div><div class="val">未设置</div></div>
    <div class="row"><div class="tt">自动发送</div><div class="val">关</div></div>
    <div class="row"><div class="tt">生效范围</div><div class="val">私聊</div></div>
  </div>
  <div class="label">检查</div>
  <div class="card">
    <div class="row"><div class="tt">模型 Key 已配置</div><div class="val">✓</div></div>
    <div class="row"><div class="tt">支持宿主</div><div class="val">15 个</div></div>
    <div class="row"><div class="tt">版本</div><div class="val">1.6.0</div></div>
  </div>
</div>
<div class="dock">
  <div class="it on"><span>◈</span>总览</div>
  <div class="it">✎</div>
  <div class="it">◉</div>
  <div class="it">⚙</div>
</div>
"""

V4_SETTINGS = """
<div class="v4">
  <h1>设置</h1>
  <div class="sub">所有开关即时写入本机配置。</div>
  <div class="label">回复风格</div>
  <div class="card">
    <div class="row"><div><div class="tt">语气</div><div class="ts">简洁 · 温和 · 轻松幽默 …</div></div><div class="val">简洁</div></div>
    <div class="row"><div><div class="tt">人设</div><div class="ts">可选，影响口吻</div></div><div class="val">未设置</div></div>
    <div class="row"><div class="tt">自动发送</div><div class="sw"></div></div>
    <div class="row"><div class="tt">私聊生效</div><div class="sw on"></div></div>
    <div class="row"><div class="tt">群聊生效</div><div class="sw"></div></div>
  </div>
  <div class="label">互动与防护</div>
  <div class="card">
    <div class="row"><div class="tt">防撤回</div><div class="sw on"></div></div>
    <div class="row"><div class="tt">撤回留档</div><div class="sw on"></div></div>
    <div class="row"><div class="tt">自动打招呼</div><div class="sw"></div></div>
    <div class="row"><div class="tt">BYD 安全打卡</div><div class="sw"></div></div>
  </div>
  <div class="label">数据与工具</div>
  <div class="card">
    <div class="row"><div class="tt">导出配置</div><div class="ch">›</div></div>
    <div class="row"><div class="tt">云备份</div><div class="ch">›</div></div>
    <div class="row"><div class="tt">检查更新</div><div class="ch">›</div></div>
  </div>
</div>
<div class="dock">
  <div class="it">◈</div>
  <div class="it">✎</div>
  <div class="it">◉</div>
  <div class="it on"><span>⚙</span>设置</div>
</div>
"""

# 宽屏：右侧竖轨 + 快捷操作（平板/电脑）
V4_WIDE = """
<div class="v4" style="padding-right:110px;">
  <div class="qa" style="right:96px"><div class="b">＋</div><div class="b">↗</div></div>
  <h1>EchoReply</h1>
  <div class="sub">宽屏布局：右侧竖轨 + 快捷操作，主区域留给内容。</div>
  <div class="status"><div><div class="t">已就绪</div><div class="s">今日回复 12 次 · 支持宿主 15 个</div></div><div class="ic">✓</div></div>
  <div class="label">快捷入口</div>
  <div class="card">
    <div class="row"><div class="ic">✎</div><div><div class="tt">去试答</div></div><div class="ch">›</div></div>
    <div class="row"><div class="ic">◉</div><div><div class="tt">配置模型</div></div><div class="ch">›</div></div>
    <div class="row"><div class="ic">⚙</div><div><div class="tt">打开设置</div></div><div class="ch">›</div></div>
  </div>
</div>
<div class="rail">
  <div class="ri on">◈</div><div class="ri">✎</div><div class="ri">◉</div><div class="ri">⚙</div>
</div>
<div class="railqa"><div class="b">＋</div><div class="b">↗</div></div>
"""

V4_WIDE_CSS = """
.rail{position:absolute;right:14px;top:50%;transform:translateY(-50%);display:flex;flex-direction:column;gap:6px;padding:8px;border-radius:30px;
  background:rgba(255,255,255,.72);backdrop-filter:blur(22px) saturate(180%);-webkit-backdrop-filter:blur(22px) saturate(180%);
  border:1px solid rgba(0,0,0,.06);box-shadow:0 10px 30px rgba(0,0,0,.12);}
.rail .ri{width:46px;height:46px;border-radius:50%;display:grid;place-items:center;color:#7A7A82;font-size:18px;}
.rail .ri.on{background:#DDE7FF;color:#1B4FD6;}
.railqa{position:absolute;right:84px;top:50%;transform:translateY(-50%);display:flex;flex-direction:column;gap:8px;}
.railqa .b{width:38px;height:38px;border-radius:50%;background:#fff;border:1px solid #E4E4E9;display:grid;place-items:center;color:#6B6B72;font-size:15px;}
"""

# ============ 方案 B：v5 设计系统版（Atlassian 令牌 + Fluent 按钮 + Carbon 表格 + Ant 栅格） ============
V5_CSS = """
body{background:#0b0c0e;}
.phone{width:390px;height:844px;background:#FFFFFF;color:#172B4D;display:flex;flex-direction:column;}
.ds{flex:1;padding:18px 16px 0;overflow:hidden;}
.ds h1{font-size:28px;font-weight:800;color:#172B4D;}
.ds .sub{font-size:13px;color:#44546F;margin-top:4px;}
.banner{margin-top:14px;border-radius:8px;padding:12px 14px;display:flex;gap:10px;align-items:center;border:1px solid;}
.banner.success{background:#DCFFF1;border-color:#22A06B;color:#1B6B47;}
.banner.warn{background:#FFF7D6;border-color:#A54800;color:#7A3400;}
.banner .bt{font-size:15px;font-weight:700;}
.banner .bs{font-size:12.5px;opacity:.9;}
.banner .bi{margin-left:auto;font-size:22px;}
.stitle{font-size:13px;color:#44546F;margin:18px 0 8px;}
.grid{display:grid;grid-template-columns:1fr 1fr;gap:10px;}
.grid4{display:grid;grid-template-columns:repeat(4,1fr);gap:10px;}
.gcard{background:#fff;border:1px solid #DCDFE4;border-radius:8px;padding:12px;}
.gcard .v{font-size:21px;font-weight:800;color:#172B4D;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;}
.gcard .l{font-size:12px;color:#6B778C;margin-top:2px;}
.btns{display:flex;gap:8px;flex-wrap:wrap;align-items:center;}
.btn{height:38px;padding:0 14px;border-radius:8px;font-size:13.5px;font-weight:600;display:inline-flex;align-items:center;justify-content:center;}
.btn.primary{background:#0C66E4;color:#fff;}
.btn.secondary{border:1px solid #C1C7D0;color:#172B4D;background:#fff;}
.btn.subtle{color:#0C66E4;background:transparent;}
.card2{background:#fff;border:1px solid #DCDFE4;border-radius:8px;padding:12px 14px;}
.rec{display:flex;flex-direction:column;gap:4px;padding:8px 0;}
.rec+.rec{border-top:1px solid #DCDFE4;}
.rec .rt{font-size:14px;color:#172B4D;}
.rec .rm{font-size:12px;color:#6B778C;}
/* 底部导航（M3 NavigationBar） */
.nav{height:74px;border-top:1px solid #DCDFE4;background:#fff;display:flex;align-items:center;justify-content:space-around;padding-bottom:6px;}
.nav .ni{display:flex;flex-direction:column;align-items:center;gap:3px;font-size:11px;color:#44546F;}
.nav .ni .pill{width:52px;height:30px;border-radius:999px;display:grid;place-items:center;font-size:16px;}
.nav .ni.on{color:#0C66E4;font-weight:700;}
.nav .ni.on .pill{background:#E9F2FF;}
/* 表格 + 批量操作栏 */
.actionbar{display:flex;align-items:center;gap:8px;background:#E9F2FF;border:1px solid #0C66E4;border-radius:8px;padding:8px 10px;margin-top:12px;}
.actionbar .cnt{font-size:13px;font-weight:700;color:#172B4D;margin-right:auto;}
.actionbar .btn{height:32px;padding:0 10px;font-size:12.5px;}
.table{background:#fff;border:1px solid #DCDFE4;border-radius:8px;margin-top:12px;overflow:hidden;}
.tr{display:flex;align-items:center;gap:10px;padding:10px 12px;font-size:12px;color:#6B778C;}
.tr+.tr{border-top:1px solid #DCDFE4;}
.tr.h{font-weight:600;color:#44546F;background:#F7F8F9;}
.cb{width:16px;height:16px;border-radius:4px;border:1.5px solid #C1C7D0;flex:none;}
.cb.on{background:#0C66E4;border-color:#0C66E4;color:#fff;font-size:11px;display:grid;place-items:center;}
.tr .k{width:34px;font-weight:600;}
.tr .k.rep{color:#0C66E4;}
.tr .k.rec{color:#A54800;}
.tr .body{flex:1;min-width:0;font-size:13px;color:#172B4D;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;}
.tr .tm{width:64px;text-align:right;font-size:11.5px;color:#6B778C;}
"""

V5_HOME = """
<div class="ds">
  <h1>总览</h1>
  <div class="sub">EchoReply · 设计系统版</div>
  <div class="banner success"><div><div class="bt">已就绪</div><div class="bs">今日回复 12 次 · 支持宿主 15 个</div></div><div class="bi">✓</div></div>
  <div class="stitle">概览</div>
  <div class="grid">
    <div class="gcard"><div class="v">12</div><div class="l">今日回复</div></div>
    <div class="gcard"><div class="v">deepseek</div><div class="l">模型</div></div>
    <div class="gcard"><div class="v">简洁</div><div class="l">语气</div></div>
    <div class="gcard"><div class="v">3</div><div class="l">候选</div></div>
  </div>
  <div class="stitle">快捷操作</div>
  <div class="btns">
    <div class="btn primary">去试答</div>
    <div class="btn secondary">配置模型</div>
    <div class="btn subtle">记录</div>
    <div class="btn subtle">设置</div>
  </div>
  <div class="stitle">最近记录</div>
  <div class="card2">
    <div class="rec"><div class="rt">今天好累啊，不想上班了……</div><div class="rm">张三 · 12-30 21:04</div></div>
    <div class="rec"><div class="rt">周末一起吃饭吗？</div><div class="rm">李四 · 12-30 20:41</div></div>
  </div>
</div>
<div class="nav">
  <div class="ni on"><div class="pill">◈</div>总览</div>
  <div class="ni"><div class="pill">✎</div>试答</div>
  <div class="ni"><div class="pill">☰</div>记录</div>
  <div class="ni"><div class="pill">◉</div>模型</div>
  <div class="ni"><div class="pill">⚙</div>设置</div>
</div>
"""

V5_HISTORY = """
<div class="ds">
  <h1>记录</h1>
  <div class="sub">回复与撤回留档（本地）</div>
  <div class="actionbar">
    <div class="cnt">已选 2 项</div>
    <div class="btn primary">复制</div>
    <div class="btn secondary">导出</div>
    <div class="btn subtle">取消</div>
  </div>
  <div class="table">
    <div class="tr h"><div class="cb"></div><div class="k">类型</div><div class="body">内容</div><div class="tm">时间</div></div>
    <div class="tr"><div class="cb on">✓</div><div class="k rep">回复</div><div class="body">今天好累啊，不想上班了……</div><div class="tm">21:04</div></div>
    <div class="tr"><div class="cb on">✓</div><div class="k rec">撤回</div><div class="body">张三：算了当我没说</div><div class="tm">20:52</div></div>
    <div class="tr"><div class="cb"></div><div class="k rep">回复</div><div class="body">周末一起吃饭吗？</div><div class="tm">20:41</div></div>
    <div class="tr"><div class="cb"></div><div class="k rep">回复</div><div class="body">在吗</div><div class="tm">19:30</div></div>
    <div class="tr"><div class="cb"></div><div class="k rec">撤回</div><div class="body">李四：发错了</div><div class="tm">18:12</div></div>
  </div>
  <div class="stitle">错误提示（Atlassian 令牌 · 深浅色均可读）</div>
  <div class="banner warn"><div><div class="bt">模型未配置</div><div class="bs">请到「模型」页填写接口与 Key</div></div><div class="bi">!</div></div>
</div>
<div class="nav">
  <div class="ni"><div class="pill">◈</div>总览</div>
  <div class="ni"><div class="pill">✎</div>试答</div>
  <div class="ni on"><div class="pill">☰</div>记录</div>
  <div class="ni"><div class="pill">◉</div>模型</div>
  <div class="ni"><div class="pill">⚙</div>设置</div>
</div>
"""

# v5 宽屏：左侧 NavigationRail + 4 列栅格
V5_WIDE = """
<div class="dsrow">
  <div class="railv">
    <div class="rv on">◈</div><div class="rv">✎</div><div class="rv">☰</div><div class="rv">◉</div><div class="rv">⚙</div>
  </div>
  <div class="dswide">
    <h1>总览</h1>
    <div class="sub">宽屏（≥840dp）：左侧导航轨 + 内容限宽 960dp + 24 栅格 4 列。</div>
    <div class="banner success"><div><div class="bt">已就绪</div><div class="bs">今日回复 12 次 · 支持宿主 15 个</div></div><div class="bi">✓</div></div>
    <div class="stitle">概览</div>
    <div class="grid4">
      <div class="gcard"><div class="v">12</div><div class="l">今日回复</div></div>
      <div class="gcard"><div class="v">deepseek</div><div class="l">模型</div></div>
      <div class="gcard"><div class="v">简洁</div><div class="l">语气</div></div>
      <div class="gcard"><div class="v">3</div><div class="l">候选</div></div>
    </div>
    <div class="stitle">快捷操作</div>
    <div class="btns"><div class="btn primary">去试答</div><div class="btn secondary">配置模型</div><div class="btn subtle">记录</div><div class="btn subtle">设置</div></div>
  </div>
</div>
"""

V5_WIDE_CSS = """
.dsrow{display:flex;height:100%;}
.railv{width:76px;border-right:1px solid #DCDFE4;background:#fff;display:flex;flex-direction:column;align-items:center;gap:8px;padding:14px 0;}
.railv .rv{width:48px;height:48px;border-radius:999px;display:grid;place-items:center;color:#44546F;font-size:18px;}
.railv .rv.on{background:#E9F2FF;color:#0C66E4;}
.dswide{flex:1;padding:18px 22px;overflow:hidden;}
"""


def page(body, css, w, h, bg="#fff"):
    return f"""<!doctype html><html><head><meta charset="utf-8"><style>{BASE}{css}
.phone{{width:{w}px;height:{h}px;}}</style></head>
<body style="background:{bg};margin:0"><div class="phone">{body}</div></body></html>"""


def main():
    pages = {
        "v4-home": (page(V4_HOME, V4_CSS, 390, 844, "#0b0c0e"), 390, 844),
        "v4-settings": (page(V4_SETTINGS, V4_CSS, 390, 844, "#0b0c0e"), 390, 844),
        "v4-wide": (page(V4_WIDE, V4_CSS + V4_WIDE_CSS, 760, 560, "#0b0c0e"), 760, 560),
        "v5-home": (page(V5_HOME, V5_CSS, 390, 844, "#0b0c0e"), 390, 844),
        "v5-history": (page(V5_HISTORY, V5_CSS, 390, 844, "#0b0c0e"), 390, 844),
        "v5-wide": (page(V5_WIDE, V5_CSS + V5_WIDE_CSS, 760, 560, "#0b0c0e"), 760, 560),
    }
    for name, (html, w, h) in pages.items():
        with open(os.path.join(HERE, name + ".html"), "w", encoding="utf-8") as f:
            f.write(html)

    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        b = p.chromium.launch(headless=False, args=["--enable-unsafe-swiftshader"])
        for name, (html, w, h) in pages.items():
            pg = b.new_page(viewport={"width": w, "height": h}, device_scale_factor=2)
            pg.goto("file://" + os.path.join(HERE, name + ".html"))
            pg.wait_for_timeout(400)
            pg.screenshot(path=os.path.join(HERE, name + ".png"))
            pg.close()
            print("shot", name)
        b.close()


if __name__ == "__main__":
    main()
