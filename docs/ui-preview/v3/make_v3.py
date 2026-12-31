#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成 EchoReply UI v3（MD3 + 液态玻璃）预览稿并截图。

输出：home.png / playground.png / model.png / settings.png / overview.png
运行：xvfb-run -a python3 docs/ui-preview/v3/make_v3.py
"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

CSS = """
:root{color-scheme:dark;}
*{box-sizing:border-box;margin:0;padding:0;}
html,body{width:390px;height:844px;overflow:hidden;background:#000;}
body{font-family:"Noto Sans CJK SC","Noto Sans SC",sans-serif;color:var(--md-on-surface);}
#glass-canvas{position:fixed;inset:0;width:390px;height:844px;z-index:0;}
.page{position:relative;z-index:1;width:390px;height:844px;padding:18px 16px 0;overflow:hidden;}
.eyebrow{font-family:"DejaVu Sans Mono",monospace;font-size:11px;letter-spacing:1.2px;color:var(--md-primary);}
.h1{font-size:26px;font-weight:700;line-height:1.25;margin-top:6px;}
.sub{font-size:12px;color:var(--md-on-surface-variant);margin-top:4px;}
.card{position:relative;border-radius:24px;border:1px solid rgba(255,255,255,.16);padding:16px;background:transparent;}
.card>*{position:relative;z-index:1;}
.row{display:flex;gap:10px;}
.col{display:flex;flex-direction:column;}
.grow{flex:1;min-width:0;}
.num{font-size:32px;font-weight:700;line-height:1.1;}
.label{font-size:12px;color:var(--md-on-surface-variant);margin-top:2px;}
.small{font-size:12px;color:var(--md-on-surface-variant);}
.pill{display:inline-flex;align-items:center;border-radius:999px;padding:6px 12px;font-size:12px;}
.pill.sel{background:var(--md-primary);color:var(--md-on-primary);}
.pill.out{border:1px solid var(--md-outline-variant);color:var(--md-on-surface-variant);}
.btn{display:flex;align-items:center;justify-content:center;border-radius:14px;height:40px;font-size:13px;font-weight:600;}
.btn.pri{background:var(--md-primary);color:var(--md-on-primary);}
.btn.out{border:1px solid var(--md-outline-variant);color:var(--md-on-surface);}
.sw{width:44px;height:24px;border-radius:999px;background:var(--md-surface-container-highest);border:2px solid var(--md-outline);position:relative;flex:none;}
.sw.on{background:var(--md-primary);border-color:var(--md-primary);}
.sw:after{content:"";position:absolute;top:2px;left:2px;width:16px;height:16px;border-radius:50%;background:var(--md-outline);}
.sw.on:after{left:20px;background:var(--md-on-primary);}
.swrow{display:flex;align-items:center;justify-content:space-between;padding:7px 0;font-size:14px;}
.field{border:1px solid var(--md-outline);border-radius:12px;padding:9px 12px;font-size:13.5px;}
.field .fl{font-size:11px;color:var(--md-on-surface-variant);margin-bottom:2px;}
.sec{display:flex;align-items:center;justify-content:space-between;border-radius:24px;border:1px solid rgba(255,255,255,.16);padding:14px 16px;margin-top:10px;}
.sec .t{font-size:15px;font-weight:600;}
.sec .c{font-size:11.5px;color:var(--md-on-surface-variant);margin-top:2px;}
.sec .plus{color:var(--md-on-surface-variant);font-size:18px;}
.dock{position:absolute;left:16px;right:16px;bottom:14px;z-index:2;border-radius:28px;border:1px solid rgba(255,255,255,.18);display:flex;padding:6px;}
.dock .it{flex:1;display:flex;flex-direction:column;align-items:center;gap:2px;padding:8px 0;border-radius:22px;font-size:11px;color:var(--md-on-surface-variant);}
.dock .it .g{font-size:17px;}
.dock .it.on{background:var(--md-secondary-container);color:var(--md-on-secondary-container);}
.chips{display:flex;gap:6px;flex-wrap:wrap;margin-top:10px;}
.slider{height:4px;border-radius:2px;background:var(--md-surface-container-highest);margin:8px 0 4px;}
.slider i{display:block;height:4px;border-radius:2px;background:var(--md-primary);}
.avatar{width:36px;height:36px;border-radius:12px;background:var(--md-primary-container);color:var(--md-on-primary-container);display:grid;place-items:center;font-weight:700;font-size:14px;}
"""

SCENE_INIT = """
<script src="md3.js"></script>
<script src="glass.js"></script>
<script>
  // 动态取色：Android 12+ 壁纸取色 → 这里用种子色模拟（竹青 #2E7D6B），深色主题
  const scheme = MD3.generateScheme('%SEED%', { dark: %DARK%, variant: 'tonal' });
  MD3.applyScheme(scheme);
  if (window.Glass) Glass.syncTheme();
  // 与 App 的 EchoBackdrop 对齐：surface + 淡色团（深色 0.16 / 浅色 0.10）
  (function(){
    const dark = %DARK%;
    const k = dark ? 0.16 : 0.10;
    const rgb = (h) => { h = h.replace('#',''); return [parseInt(h.slice(0,2),16), parseInt(h.slice(2,4),16), parseInt(h.slice(4,6),16)]; };
    const mix = (a, b, t) => a.map((v,i) => Math.round(v + (b[i]-v)*t));
    const unit = (c) => c.map(v => v/255);
    const bg = rgb(scheme.surface);
    Glass.state.scene.bg = unit(bg);
    Glass.state.scene.c1 = unit(mix(bg, rgb(scheme.primary), k));
    Glass.state.scene.c2 = unit(mix(bg, rgb(scheme.tertiary), k));
    Glass.state.scene.c3 = unit(mix(bg, rgb(scheme.secondary), k));
    document.documentElement.style.setProperty('--scene-bg', scheme.surface);
    document.documentElement.style.setProperty('--scene-c1', scheme.primary);
    document.documentElement.style.setProperty('--scene-c2', scheme.tertiary);
    document.documentElement.style.setProperty('--scene-c3', scheme.secondary);
  })();
</script>
"""


def wrap(body, seed="#2E7D6B", dark="true"):
    init = SCENE_INIT.replace("%SEED%", seed).replace("%DARK%", dark)
    return f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8">
<style>{CSS}</style></head>
<body><canvas id="glass-canvas"></canvas><div class="page">{body}</div>
{init}</body></html>"""


def dock(active):
    items = [("◈", "总览"), ("✎", "试答"), ("◉", "模型"), ("⚙", "设置")]
    out = []
    for i, (g, t) in enumerate(items):
        cls = "it on" if i == active else "it"
        out.append(f'<div class="{cls}"><span class="g">{g}</span>{t}</div>')
    return '<div class="dock" data-glass data-frost="0.15" data-refract-h="30" data-refract-a="14" data-disp="0.55" data-depth="0.45" data-radius="28">' + "".join(out) + "</div>"


HOME = f"""
<div class="eyebrow">ECHOREPLY · 回声</div>
<div class="h1">把想说的话，<br>先在这里回一遍。</div>
<div class="sub">本地优先 · BYOK · 开源</div>
<div class="card" style="margin-top:14px" data-glass data-frost="0.4" data-refract-h="22" data-refract-a="8" data-disp="0.25" data-depth="0.3" data-radius="24">
  <div class="row" style="align-items:flex-end">
    <div class="grow"><div class="num">12</div><div class="label">今日回复 / 次</div></div>
    <div class="small" style="text-align:right">已配置模型<br><b style="color:var(--md-on-surface)">deepseek-chat</b></div>
  </div>
</div>
<div class="row" style="margin-top:10px">
  <div class="card grow" data-glass data-frost="0.4" data-radius="24"><div class="num" style="font-size:18px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">deepseek</div><div class="label">模型</div></div>
  <div class="card grow" data-glass data-frost="0.4" data-radius="24"><div class="num" style="font-size:18px">简洁</div><div class="label">语气</div></div>
  <div class="card grow" data-glass data-frost="0.4" data-radius="24"><div class="num" style="font-size:18px">3</div><div class="label">候选</div></div>
</div>
<div class="card" style="margin-top:10px" data-glass data-frost="0.4" data-radius="24">
  <div style="font-size:14px;font-weight:600">当前方案</div>
  <div class="small" style="line-height:1.9;margin-top:2px">人设：未设置<br>自动发送：关<br>生效范围：私聊</div>
</div>
<div class="row" style="margin-top:10px">
  <div class="btn out grow">去试答 →</div><div class="btn out grow">配置模型 →</div><div class="btn out grow">打开设置 →</div>
</div>
<div class="card" style="margin-top:10px" data-glass data-frost="0.4" data-radius="24">
  <div style="font-size:14px;font-weight:600">检查清单</div>
  <div class="small" style="line-height:1.9;margin-top:2px">✓ 模型 Key 已配置<br>✓ 支持宿主 15 个<br>✓ 版本 1.5.0</div>
</div>
{dock(0)}
"""

PLAY = f"""
<div class="eyebrow">TRY IT · 试一句</div>
<div class="h1">对方说了什么？</div>
<div class="sub">用你配置的模型，先试一句。</div>
<div class="card" style="margin-top:14px" data-glass data-frost="0.4" data-radius="24">
  <div class="fl" style="font-size:11px;color:var(--md-on-surface-variant)">对方说</div>
  <div style="font-size:15px;margin-top:4px">今天好累啊，不想上班了……</div>
</div>
<div class="btn pri" style="margin-top:12px;height:48px;font-size:14px">生成 3 条回复 →</div>
<div class="card" style="margin-top:12px;display:flex;gap:12px" data-glass data-frost="0.4" data-radius="24">
  <div class="num" style="color:var(--md-primary);font-size:24px">01</div>
  <div class="grow"><span class="pill sel">稳妥</span><div style="font-size:14px;margin-top:6px">辛苦了，今天先好好休息吧。</div><div class="small" style="color:var(--md-primary);margin-top:6px">复制</div></div>
</div>
<div class="card" style="margin-top:10px;display:flex;gap:12px" data-glass data-frost="0.4" data-radius="24">
  <div class="num" style="color:var(--md-primary);font-size:24px">02</div>
  <div class="grow"><span class="pill sel" style="background:var(--md-tertiary);color:var(--md-on-tertiary)">接住</span><div style="font-size:14px;margin-top:6px">听起来今天真的不太顺？</div><div class="small" style="color:var(--md-primary);margin-top:6px">复制</div></div>
</div>
<div class="card" style="margin-top:10px;display:flex;gap:12px" data-glass data-frost="0.4" data-radius="24">
  <div class="num" style="color:var(--md-primary);font-size:24px">03</div>
  <div class="grow"><span class="pill sel" style="background:var(--md-secondary);color:var(--md-on-secondary)">推进</span><div style="font-size:14px;margin-top:6px">那晚上想吃点什么放松一下？</div><div class="small" style="color:var(--md-primary);margin-top:6px">复制</div></div>
</div>
<div class="small" style="margin-top:10px;text-align:center">只在本机调用你配置的模型接口 · 不经过任何第三方服务器</div>
{dock(1)}
"""

MODEL = f"""
<div class="eyebrow">MODEL · 模型</div>
<div class="h1">模型与接口</div>
<div class="sub">BYOK：Key 只存本机，不上传。</div>
<div class="chips"><span class="pill sel">DeepSeek</span><span class="pill out">通义千问</span><span class="pill out">Kimi</span><span class="pill out">OpenAI</span><span class="pill out">Claude</span></div>
<div class="card" style="margin-top:12px" data-glass data-frost="0.4" data-radius="24">
  <div class="field"><div class="fl">接口地址</div>https://api.deepseek.com/v1/chat/completions</div>
  <div class="field" style="margin-top:8px"><div class="fl">API Key</div>••••••••••••••••</div>
  <div class="field" style="margin-top:8px"><div class="fl">模型名</div>deepseek-chat</div>
  <div class="small" style="margin-top:10px">温度 0.70</div>
  <div class="slider"><i style="width:47%"></i></div>
  <div class="row" style="margin-top:12px"><div class="btn pri grow">保存</div><div class="btn out grow">测试连接</div></div>
</div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">视觉识别（识图）</div><div class="c">图片 → VisionService · 默认关</div></div><div class="plus">＋</div></div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">语音识别（ASR）</div><div class="c">语音 → 转文字 · 默认关</div></div><div class="plus">＋</div></div>
{dock(2)}
"""

SETTINGS = f"""
<div class="eyebrow">SETTINGS · 设置</div>
<div class="h1">设置</div>
<div class="sub">所有开关即时写入本机配置。</div>
<div class="card" style="margin-top:12px" data-glass data-frost="0.4" data-radius="24">
  <div style="display:flex;justify-content:space-between;align-items:center"><b style="font-size:15px">回复风格</b><span style="color:var(--md-on-surface-variant)">－</span></div>
  <div class="small" style="margin-top:2px">语气 · 人设 · 候选条数 · 生效范围</div>
  <div class="chips"><span class="pill sel">简洁</span><span class="pill out">温和</span><span class="pill out">轻松幽默</span><span class="pill out">得体正式</span><span class="pill out">暧昧撩人</span><span class="pill out">干脆直接</span></div>
  <div class="field" style="margin-top:10px"><div class="fl">人设（可选）</div><span style="color:var(--md-on-surface-variant)">未设置</span></div>
  <div class="small" style="margin-top:8px">候选条数：3</div>
  <div class="swrow">自动发送（直接替你发）<span class="sw"></span></div>
  <div class="swrow">私聊生效<span class="sw on"></span></div>
  <div class="swrow">群聊生效<span class="sw"></span></div>
  <div class="swrow">公众号 / 服务通知生效<span class="sw"></span></div>
  <div class="btn pri" style="margin-top:6px">保存设置</div>
</div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">互动与防护</div><div class="c">防撤回 · 自动互动 · 安全打卡</div></div><div class="plus">＋</div></div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">朋友圈工具</div><div class="c">朋友圈自动化与过滤</div></div><div class="plus">＋</div></div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">数据与工具</div><div class="c">用量 · 配置 · 日志 · 云备份 · 更新</div></div><div class="plus">＋</div></div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">电话处理</div><div class="c">来电自动处理</div></div><div class="plus">＋</div></div>
<div class="sec" data-glass data-frost="0.4" data-radius="24"><div><div class="t">保活与权限 · 远程协助 · 平台版本 · 微信版本 · 答题库 · 关于</div><div class="c">共 6 个分组，点开查看</div></div><div class="plus">＋</div></div>
{dock(3)}
"""

PAGES = {"home": HOME, "playground": PLAY, "model": MODEL, "settings": SETTINGS}


def main():
    for name, body in PAGES.items():
        with open(os.path.join(HERE, name + ".html"), "w", encoding="utf-8") as f:
            f.write(wrap(body))
    # 浅色版本（同一套种子色）
    with open(os.path.join(HERE, "home-light.html"), "w", encoding="utf-8") as f:
        f.write(wrap(HOME, dark="false"))

    from playwright.sync_api import sync_playwright
    with sync_playwright() as p:
        browser = p.chromium.launch(
            headless=False,
            args=["--use-gl=angle", "--use-angle=swiftshader", "--enable-unsafe-swiftshader", "--ignore-gpu-blocklist"],
        )
        page = browser.new_page(viewport={"width": 390, "height": 844}, device_scale_factor=2)
        for name in list(PAGES) + ["home-light"]:
            page.goto("file://" + os.path.join(HERE, name + ".html"))
            page.wait_for_timeout(1500)
            page.screenshot(path=os.path.join(HERE, name + ".png"))
            print("shot", name)
        browser.close()


if __name__ == "__main__":
    main()
