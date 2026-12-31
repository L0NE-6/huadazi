#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成 EchoReply UI v2「纸墨 / EchoPaper」的 HTML 预览稿并截图（playwright）。

输出（docs/ui-preview/）：
  01-home.png  02-playground.png  03-model.png  04-settings.png  00-overview.png
运行：python3 docs/ui-preview/make_mockups.py
"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

CSS = """
:root{
  --paper:#F3EEE1; --paperHigh:#FEFBF3; --ink:#1E2A25; --inkSoft:#55655D; --line:#D8CEB8;
  --vermilion:#C4492E; --vermilionTint:#F5DCD2; --jade:#2E5A52; --jadeTint:#D9E7E1;
  --gold:#A9812D; --muted:#7A8277; --white:#fff;
}
*{box-sizing:border-box;margin:0;padding:0;}
html,body{width:390px;height:844px;overflow:hidden;background:var(--paper);
  font-family:"Noto Sans CJK SC","Noto Sans SC",sans-serif;color:var(--ink);}
.page{position:relative;width:390px;height:844px;background:var(--paper);padding:22px 20px 0;}
.eyebrow{font-family:"DejaVu Sans Mono",monospace;font-size:11px;letter-spacing:1.8px;color:var(--muted);}
.h1{font-family:"Noto Serif CJK SC",serif;font-weight:700;font-size:30px;line-height:1.22;margin-top:8px;}
.sub{font-size:12.5px;color:var(--inkSoft);margin-top:6px;}
.card{background:var(--paperHigh);border:1px solid var(--line);border-radius:22px;padding:16px;}
.row{display:flex;gap:10px;}
.col{display:flex;flex-direction:column;}
.grow{flex:1;min-width:0;}
.num{font-family:"Noto Serif CJK SC",serif;font-weight:700;font-size:30px;}
.label{font-size:12.5px;color:var(--muted);margin-top:2px;}
.small{font-size:12.5px;color:var(--inkSoft);}
.pill{display:inline-block;border:1px solid var(--line);border-radius:999px;padding:6px 12px;font-size:13px;color:var(--ink);}
.pill.sel{background:var(--vermilion);border-color:var(--vermilion);color:#fff;}
.btn{display:flex;align-items:center;justify-content:center;border-radius:16px;background:var(--vermilion);color:#fff;
  font-size:15px;font-weight:600;height:52px;}
.btn.out{background:transparent;color:var(--ink);border:1px solid var(--line);height:42px;font-size:13px;font-weight:500;}
.dock{position:absolute;left:20px;right:20px;bottom:14px;height:58px;background:var(--ink);border-radius:30px;
  display:flex;align-items:center;}
.dock .it{flex:1;text-align:center;color:rgba(255,255,255,.55);font-size:12px;line-height:1.5;}
.dock .it .g{font-size:15px;display:block;}
.dock .it.on{color:#fff;}
.dock .it.on .dot{width:4px;height:4px;border-radius:50%;background:var(--vermilion);margin:3px auto 0;}
.stat3{display:flex;gap:10px;margin-top:12px;}
.stat3 .card{flex:1;padding:12px;}
.stat3 .num{font-size:22px;}
.divider{height:1px;background:var(--line);margin:12px 0;}
.sec{border:1px solid var(--line);border-radius:22px;background:var(--paperHigh);padding:15px 16px;margin-top:10px;
  display:flex;align-items:center;justify-content:space-between;}
.sec .t{font-size:15px;font-weight:600;}
.sec .c{font-size:11.5px;color:var(--muted);margin-top:2px;}
.sec .plus{color:var(--muted);font-size:18px;}
.sw{width:40px;height:22px;border-radius:999px;background:var(--line);position:relative;flex:none;}
.sw.on{background:var(--vermilion);}
.sw:after{content:"";position:absolute;top:2px;left:2px;width:18px;height:18px;border-radius:50%;background:#fff;}
.sw.on:after{left:20px;}
.swrow{display:flex;align-items:center;justify-content:space-between;padding:7px 0;font-size:14px;}
.field{border:1px solid var(--line);border-radius:14px;background:var(--paperHigh);padding:10px 12px;font-size:14px;color:var(--ink);}
.field .fl{font-size:11px;color:var(--muted);margin-bottom:2px;}
.mono{font-family:"DejaVu Sans Mono",monospace;}
"""


def wrap(body, extra_style=""):
    return f"""<!doctype html><html><head><meta charset="utf-8"><style>{CSS}{extra_style}</style></head>
<body><div class="page">{body}</div></body></html>"""


DOCK = """<div class="dock">
  <div class="it {h}"><span class="g">◈</span>总览{hd}</div>
  <div class="it {p}"><span class="g">✎</span>试答{pd}</div>
  <div class="it {m}"><span class="g">◉</span>模型{md}</div>
  <div class="it {s}"><span class="g">⚙</span>设置{sd}</div>
</div>"""


def dock(h=False, p=False, m=False, s=False):
    return DOCK.format(
        h="on" if h else "", p="on" if p else "", m="on" if m else "", s="on" if s else "",
        hd='<div class="dot"></div>' if h else "", pd='<div class="dot"></div>' if p else "",
        md='<div class="dot"></div>' if m else "", sd='<div class="dot"></div>' if s else "",
    )


HOME = f"""<div class="eyebrow">ECHOREPLY · 回声</div>
<div class="h1">把想说的话，<br>先在这里回一遍。</div>
<div class="sub">本地优先 · BYOK · 开源</div>
<div style="margin-top:16px" class="card">
  <div class="row" style="align-items:flex-end">
    <div class="grow"><div class="num">12</div><div class="label">今日回复 / 次</div></div>
    <div class="small">已配置模型<br><b>deepseek-chat</b></div>
  </div>
</div>
<div class="stat3">
  <div class="card"><div class="num">deepseek</div><div class="label">模型</div></div>
  <div class="card"><div class="num">简洁</div><div class="label">语气</div></div>
  <div class="card"><div class="num">3</div><div class="label">候选</div></div>
</div>
<div class="card" style="margin-top:10px">
  <div style="font-size:14px;font-weight:600;margin-bottom:4px">当前方案</div>
  <div class="small">人设：未设置　·　自动发送：关　·　生效范围：私聊</div>
</div>
<div class="row" style="margin-top:12px">
  <div class="btn out grow">去试答 →</div><div class="btn out grow">配置模型 →</div><div class="btn out grow">打开设置 →</div>
</div>
<div class="card" style="margin-top:12px">
  <div style="font-size:14px;font-weight:600">检查清单</div>
  <div class="small" style="line-height:1.9">✓ 模型 Key 已配置<br>✓ 支持宿主 15 个<br>✓ 版本 1.4.0</div>
</div>
{dock(h=True)}
"""

PLAY = f"""<div class="eyebrow">TRY IT · 试一句</div>
<div class="h1">对方说了什么？</div>
<div class="sub">用你配置的模型，先试一句。</div>
<div class="card" style="margin-top:14px">
  <div class="fl" style="font-size:11px;color:var(--muted)">对方说</div>
  <div style="font-size:16px;margin-top:4px">今天好累啊，不想上班了……</div>
</div>
<div class="btn" style="margin-top:12px">生成 3 条回复　→</div>
<div class="card" style="margin-top:14px;display:flex;gap:14px">
  <div class="num" style="color:var(--vermilion);font-size:26px">01</div>
  <div class="grow">
    <span class="pill sel">稳妥</span>
    <div style="font-size:15px;margin-top:6px">辛苦了，今天先好好休息吧。</div>
    <div class="small" style="color:var(--vermilion);margin-top:6px">复制</div>
  </div>
</div>
<div class="card" style="margin-top:10px;display:flex;gap:14px">
  <div class="num" style="color:var(--vermilion);font-size:26px">02</div>
  <div class="grow">
    <span class="pill sel" style="background:var(--jade);border-color:var(--jade)">接住</span>
    <div style="font-size:15px;margin-top:6px">听起来今天真的不太顺？</div>
    <div class="small" style="color:var(--vermilion);margin-top:6px">复制</div>
  </div>
</div>
<div class="card" style="margin-top:10px;display:flex;gap:14px">
  <div class="num" style="color:var(--vermilion);font-size:26px">03</div>
  <div class="grow">
    <span class="pill sel" style="background:var(--gold);border-color:var(--gold)">推进</span>
    <div style="font-size:15px;margin-top:6px">那晚上想吃点什么放松一下？</div>
    <div class="small" style="color:var(--vermilion);margin-top:6px">复制</div>
  </div>
</div>
<div class="small" style="margin-top:10px;text-align:center">只在本机调用你配置的模型接口 · 不经过任何第三方服务器</div>
{dock(p=True)}
"""

MODEL = f"""<div class="eyebrow">MODEL · 模型</div>
<div class="h1">模型与接口</div>
<div class="sub">BYOK：Key 只存本机，不上传。</div>
<div style="margin-top:12px;display:flex;gap:8px;overflow:hidden;white-space:nowrap">
  <span class="pill sel">DeepSeek</span><span class="pill">通义千问</span><span class="pill">Kimi</span><span class="pill">OpenAI</span><span class="pill">Claude</span>
</div>
<div class="card" style="margin-top:12px">
  <div class="field"><div class="fl">接口地址</div>https://api.deepseek.com/v1/chat/completions</div>
  <div class="field" style="margin-top:8px"><div class="fl">API Key</div><span class="mono">••••••••••••••••</span></div>
  <div class="field" style="margin-top:8px"><div class="fl">模型名</div>deepseek-chat</div>
  <div style="margin-top:10px" class="small">温度 0.70</div>
  <div style="height:4px;border-radius:2px;background:var(--line);margin-top:6px"><div style="width:47%;height:4px;border-radius:2px;background:var(--vermilion)"></div></div>
  <div class="row" style="margin-top:12px"><div class="btn grow">保存</div><div class="btn out grow">测试连接</div></div>
</div>
<div class="sec"><div><div class="t">视觉识别（识图）</div><div class="c">图片 → VisionService · 默认关</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">语音识别（ASR）</div><div class="c">语音 → 转文字 · 默认关</div></div><div class="plus">＋</div></div>
{dock(m=True)}
"""

SETTINGS = f"""<div class="eyebrow">SETTINGS · 设置</div>
<div class="h1">设置</div>
<div class="sub">所有开关即时写入本机配置。</div>
<div class="card" style="margin-top:12px">
  <div style="display:flex;justify-content:space-between"><b style="font-size:15px">回复风格</b><span class="plus" style="color:var(--muted)">－</span></div>
  <div style="margin-top:10px;display:flex;gap:6px;flex-wrap:wrap">
    <span class="pill sel">简洁</span><span class="pill">温和</span><span class="pill">轻松幽默</span><span class="pill">得体正式</span><span class="pill">暧昧撩人</span><span class="pill">干脆直接</span>
  </div>
  <div class="field" style="margin-top:10px"><div class="fl">人设（可选）</div><span style="color:var(--muted)">未设置</span></div>
  <div class="small" style="margin-top:8px">候选条数：3</div>
  <div class="swrow">自动发送（直接替你发）<span class="sw"></span></div>
  <div class="swrow">私聊生效<span class="sw on"></span></div>
  <div class="swrow">群聊生效<span class="sw"></span></div>
  <div class="swrow">公众号 / 服务通知生效<span class="sw"></span></div>
  <div class="btn" style="margin-top:6px">保存设置</div>
</div>
<div class="sec"><div><div class="t">互动与防护</div><div class="c">防撤回 · 自动互动 · 安全打卡</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">朋友圈工具</div><div class="c">朋友圈自动化与过滤</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">数据与工具</div><div class="c">用量 · 配置 · 日志 · 云备份 · 更新</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">电话处理</div><div class="c">来电自动处理</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">保活与权限</div><div class="c">系统权限快捷入口</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">远程协助</div><div class="c">屏幕共享 · 无障碍</div></div><div class="plus">＋</div></div>
<div class="sec"><div><div class="t">平台版本 · 微信版本 · 答题库 · 关于</div><div class="c">共 4 个分组，点开查看</div></div><div class="plus">＋</div></div>
{dock(s=True)}
"""


def main():
    pages = {"01-home": HOME, "02-playground": PLAY, "03-model": MODEL, "04-settings": SETTINGS}
    for name, body in pages.items():
        with open(os.path.join(HERE, name + ".html"), "w", encoding="utf-8") as f:
            f.write(wrap(body))

    try:
        from playwright.sync_api import sync_playwright
    except Exception as e:
        print("no playwright:", e)
        return

    with sync_playwright() as p:
        browser = p.chromium.launch()
        page = browser.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
        for name in pages:
            page.goto("file://" + os.path.join(HERE, name + ".html"))
            page.screenshot(path=os.path.join(HERE, name + ".png"))
            print("shot", name)
        browser.close()


if __name__ == "__main__":
    main()
