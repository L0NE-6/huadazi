# -*- coding: utf-8 -*-
import os

HERE = os.path.dirname(os.path.abspath(__file__))

def bubble_path(x, y, w, h, r=12, tail='bl', t=9):
    """rounded bubble + tail as single path (approx)."""
    # simple: rect + triangle via separate elements instead
    return None

def svg(bg, fg, body_extra='', defs=''):
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="108" height="108" viewBox="0 0 108 108">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="108" y2="108" gradientUnits="userSpaceOnUse">
      {bg}
    </linearGradient>
    {defs}
  </defs>
  <rect width="108" height="108" fill="url(#bg)"/>
  {body_extra}
</svg>'''

def bub(x, y, w, h, r, fill, tail='bl', tw=10, th=10, op=1.0, stroke=None, sw=0):
    s = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" fill-opacity="{op}"'
    if stroke: s += f' stroke="{stroke}" stroke-width="{sw}"'
    s += '/>'
    if tail == 'bl':
        s += f'<path d="M{x+tw+2},{y+h-1} L{x+tw},{y+h+th} L{x+tw+th+2},{y+h-1} Z" fill="{fill}" fill-opacity="{op}"/>'
    elif tail == 'br':
        s += f'<path d="M{x+w-tw-th-2},{y+h-1} L{x+w-tw},{y+h+th} L{x+w-tw-2},{y+h-1} Z" fill="{fill}" fill-opacity="{op}"/>'
    elif tail == 'bl2':
        s += f'<path d="M{x+tw},{y+h-1} L{x+tw-6},{y+h+th} L{x+tw+th},{y+h-1} Z" fill="{fill}" fill-opacity="{op}"/>'
    return s

def dots(cx, cy, gap, r, fill, n=3, op=1.0):
    out = ''
    x0 = cx - gap*(n-1)/2
    for i in range(n):
        out += f'<circle cx="{x0+i*gap}" cy="{cy}" r="{r}" fill="{fill}" fill-opacity="{op}"/>'
    return out

G_TEAL = '<stop offset="0" stop-color="#101B3C"/><stop offset=".52" stop-color="#123A66"/><stop offset="1" stop-color="#0E6B68"/>'
G_INDIGO = '<stop offset="0" stop-color="#1B1B4B"/><stop offset=".55" stop-color="#3B2FA0"/><stop offset="1" stop-color="#6D4FE0"/>'
G_BLUE = '<stop offset="0" stop-color="#0F172A"/><stop offset=".55" stop-color="#1D4ED8"/><stop offset="1" stop-color="#2563EB"/>'
G_GREEN = '<stop offset="0" stop-color="#0E2A2A"/><stop offset=".55" stop-color="#0F5F5A"/><stop offset="1" stop-color="#10B981"/>'
G_VIOLET = '<stop offset="0" stop-color="#111827"/><stop offset=".5" stop-color="#4C1D95"/><stop offset="1" stop-color="#7C3AED"/>'
G_SKY = '<stop offset="0" stop-color="#0B1F3A"/><stop offset=".55" stop-color="#075985"/><stop offset="1" stop-color="#0EA5E9"/>'
G_DARK = '<stop offset="0" stop-color="#1A1A2E"/><stop offset=".55" stop-color="#16213E"/><stop offset="1" stop-color="#0F3460"/>'
G_PURPLE = '<stop offset="0" stop-color="#2A1B3D"/><stop offset=".55" stop-color="#5B2A86"/><stop offset="1" stop-color="#7B2FF7"/>'
G_ROSE = '<stop offset="0" stop-color="#3B1F2B"/><stop offset=".55" stop-color="#9F1239"/><stop offset="1" stop-color="#E11D48"/>'
G_INK = '<stop offset="0" stop-color="#0B0C0E"/><stop offset="1" stop-color="#1B1F24"/>'

items = {}

# 1 双气泡（白 + 青）——「搭子」一对气泡
items['01'] = ('双气泡 · 青', '一大一小两个气泡错位叠放，像两个人对聊；白 + 青。', svg(G_TEAL, None,
    bub(22, 28, 42, 30, 11, '#FFFFFF', tail='bl', tw=9, th=9) + dots(43, 43, 9, 2.8, '#2563EB') +
    bub(52, 50, 36, 26, 10, '#5CE1FF', tail='br', tw=8, th=8) + dots(70, 63, 8, 2.6, '#0B2A4A', n=2)))

# 2 双气泡 · 靛紫（暖黄点缀）
items['02'] = ('双气泡 · 靛紫', '靛紫渐变底，白气泡 + 琥珀气泡，暖冷撞色。', svg(G_INDIGO, None,
    bub(20, 30, 44, 30, 11, '#FFFFFF', tail='bl', tw=9, th=9) + dots(42, 45, 9, 2.8, '#5B3FD6') +
    bub(50, 50, 38, 26, 10, '#FFC857', tail='br', tw=8, th=8) + dots(69, 63, 8, 2.6, '#3A2600', n=2)))

# 3 搭扣（两个圆角环相扣）
items['03'] = ('搭扣 · 相扣', '两个圆角方环互扣，直译「搭子」= 搭在一起。', svg(G_BLUE, None,
    '<rect x="24" y="34" width="40" height="40" rx="13" fill="none" stroke="#FFFFFF" stroke-width="8"/>'
    '<rect x="44" y="34" width="40" height="40" rx="13" fill="none" stroke="#7DD3FC" stroke-width="8"/>' +
    '<circle cx="44" cy="54" r="4" fill="#FFFFFF"/>'))

# 4 笑脸气泡
items['04'] = ('笑脸 · 气泡', '一个带笑脸的气泡，亲切、有表情。', svg(G_GREEN, None,
    bub(22, 28, 64, 44, 16, '#FFFFFF', tail='bl', tw=12, th=12) +
    '<circle cx="42" cy="46" r="4" fill="#0B3B36"/><circle cx="66" cy="46" r="4" fill="#0B3B36"/>'
    '<path d="M42,58 Q54,68 66,58" stroke="#0B3B36" stroke-width="4.5" stroke-linecap="round" fill="none"/>'))

# 5 对话环（两气泡成环）
items['05'] = ('对话环', '两个气泡首尾相衔成环 —— 你来我往的「搭话」。', svg(G_VIOLET, None,
    bub(20, 26, 36, 26, 11, '#FFFFFF', tail='br', tw=7, th=7) + dots(38, 39, 8, 2.5, '#5B21B6', n=2) +
    bub(50, 56, 36, 26, 11, '#C4B5FD', tail='bl', tw=7, th=7) + dots(68, 69, 8, 2.5, '#3B1D7A', n=2) +
    '<path d="M46,52 C52,46 58,44 64,46" stroke="#FFFFFF" stroke-width="3.5" stroke-linecap="round" fill="none" opacity=".9"/>'
    '<path d="M58,60 C52,66 46,68 40,66" stroke="#FFFFFF" stroke-width="3.5" stroke-linecap="round" fill="none" opacity=".9"/>'))

# 6 秒回（气泡 + 闪电）
items['06'] = ('秒回 · 闪电', '白气泡里一道闪电，主打「秒回」。', svg(G_SKY, None,
    bub(22, 28, 60, 44, 16, '#FFFFFF', tail='bl', tw=11, th=11) +
    '<path d="M58,36 L44,56 L54,56 L48,68 L66,48 L55,48 Z" fill="#F59E0B"/>' +
    dots(36, 40, 0, 0, '#000', n=0)))

# 7 叠层气泡（群聊感）
items['07'] = ('叠层 · 群聊', '三层气泡错位叠放，像一群「搭子」在聊。', svg(G_DARK, None,
    bub(28, 22, 44, 28, 10, '#FFFFFF', op=0.25, tail='bl', tw=8, th=8) +
    bub(22, 38, 46, 30, 11, '#FFFFFF', op=0.55, tail='bl', tw=9, th=9) +
    bub(28, 56, 52, 30, 12, '#FFFFFF', tail='bl', tw=10, th=10) + dots(54, 71, 10, 3, '#0F3460')))

# 8 气泡 + 引号
items['08'] = ('引号 · 气泡', '气泡里一对引号 —— 「替你把话说出来」。', svg(G_PURPLE, None,
    bub(20, 28, 68, 46, 16, '#FFFFFF', tail='bl', tw=12, th=12) +
    '<path d="M36,42 l-6,11 h8 v-11 z M54,42 l-6,11 h8 v-11 z" fill="#7B2FF7"/>'
    '<rect x="30" y="56" width="20" height="5" rx="2.5" fill="#C4B5FD"/><rect x="56" y="56" width="18" height="5" rx="2.5" fill="#C4B5FD"/>'))

# 9 气泡 + 心（搭子情）
items['09'] = ('气泡 + 心', '白气泡角上挂一颗小心，搭子之间的默契。', svg(G_ROSE, None,
    bub(22, 28, 58, 42, 15, '#FFFFFF', tail='bl', tw=11, th=11) + dots(51, 49, 11, 3.2, '#9F1239') +
    '<path d="M74,26 c-4,-6 -14,-3 -14,4 c0,6 8,10 14,15 c6,-5 14,-9 14,-15 c0,-7 -10,-10 -14,-4 z" fill="#FF8FA3"/>'))

# 10 极简字标（搭 + 两个点）
items['10'] = ('字标 · 搭', '纯底色 + 白色「搭」字，字既是名也是标志；两个点像聊天气泡。', svg(G_INK, None,
    '<circle cx="30" cy="24" r="7" fill="#5CE1FF"/><circle cx="80" cy="24" r="7" fill="#5CE1FF" fill-opacity=".45"/>' +
    '<text x="54" y="78" text-anchor="middle" font-family="Noto Sans CJK SC, Noto Sans SC, sans-serif" font-size="52" font-weight="900" fill="#FFFFFF">搭</text>'))

for k,(name,desc,code) in items.items():
    open(os.path.join(HERE, f"icon{k}.svg"), "w", encoding="utf-8").write(code)

# grid preview
cards = ''
for k,(name,desc,code) in items.items():
    cards += f'''<div class="card">
      <div class="row"><div class="c"><img src="icon{k}.svg"></div><div class="s"><img src="icon{k}.svg"></div><div class="t"><img src="icon{k}.svg"></div></div>
      <div class="no">{k}</div><div class="name">{name}</div><div class="desc">{desc}</div>
    </div>'''
html = f'''<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box;margin:0;padding:0;}}
body{{width:1500px;background:#0b0c0e;font-family:"Noto Sans CJK SC",sans-serif;color:#e8eaed;padding:26px 30px 10px;}}
h1{{font-size:25px;font-weight:800;}}
.sub{{font-size:13.5px;color:#8b95a1;margin-top:6px;}}
.grid{{display:grid;grid-template-columns:repeat(5,1fr);gap:14px;margin-top:20px;}}
.card{{background:#12151a;border:1px solid #232a33;border-radius:16px;padding:14px;}}
.row{{display:flex;align-items:center;gap:10px;}}
.c{{width:96px;height:96px;border-radius:50%;overflow:hidden;flex:none;box-shadow:0 8px 18px rgba(0,0,0,.45);}}
.c img{{width:100%;height:100%;display:block;}}
.s{{width:72px;height:72px;border-radius:16px;overflow:hidden;flex:none;}}
.s img{{width:100%;height:100%;display:block;}}
.t{{width:40px;height:40px;border-radius:10px;overflow:hidden;flex:none;}}
.t img{{width:100%;height:100%;display:block;}}
.no{{margin-top:12px;font-family:"DejaVu Sans Mono",monospace;font-size:12px;color:#7fb0ff;}}
.name{{font-size:16px;font-weight:800;margin-top:2px;}}
.desc{{font-size:12px;color:#8b95a1;margin-top:4px;line-height:1.5;}}
</style></head><body>
<h1>「话搭子」图标 · 10 个方向</h1>
<div class="sub">每个都按自适应图标（圆形 / 圆角方形 / 40px 小图标）预览；选中编号我就替换并重新打包</div>
<div class="grid">{cards}</div>
</body></html>'''
open(os.path.join(HERE, "grid.html"), "w", encoding="utf-8").write(html)
print("generated", len(items))
