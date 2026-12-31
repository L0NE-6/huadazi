/* ============================================================
 * md3.js — MD3 色彩引擎（OKLCH 近似 HCT）+ 调色板/主题切换
 * 无依赖，挂到 window.MD3
 * ============================================================ */
(function () {
  'use strict';

  // ---------- sRGB <-> OKLab/OKLCH ----------
  function clamp01(x) { return Math.max(0, Math.min(1, x)); }
  function srgbToLinear(v) { v /= 255; return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); }
  function linearToSrgb(v) { return 255 * (v <= 0.0031308 ? 12.92 * v : 1.055 * Math.pow(v, 1 / 2.4) - 0.055); }

  function hexToRgb(hex) {
    let h = hex.replace('#', '').trim();
    if (h.length === 3) h = h[0] + h[0] + h[1] + h[1] + h[2] + h[2];
    const n = parseInt(h, 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }
  function rgbToHex(r, g, b) {
    const to = (v) => Math.round(clamp01(v) * 255).toString(16).padStart(2, '0');
    return '#' + to(r) + to(g) + to(b);
  }

  function rgbToOklab(r, g, b) {
    // r,g,b 0..1 linear
    const l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b;
    const m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b;
    const s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b;
    const l_ = Math.cbrt(l), m_ = Math.cbrt(m), s_ = Math.cbrt(s);
    return [
      0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
      1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
      0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_,
    ];
  }
  function oklabToLinearRgb(L, a, b) {
    const l_ = L + 0.3963377774 * a + 0.2158037573 * b;
    const m_ = L - 0.1055613458 * a - 0.0638541728 * b;
    const s_ = L - 0.0894841775 * a - 1.2914855480 * b;
    const l = l_ * l_ * l_, m = m_ * m_ * m_, s = s_ * s_ * s_;
    return [
      4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
      -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
      -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
    ];
  }

  function hexToOklch(hex) {
    const [r, g, b] = hexToRgb(hex);
    const [L, A, B] = rgbToOklab(srgbToLinear(r), srgbToLinear(g), srgbToLinear(b));
    const C = Math.sqrt(A * A + B * B);
    let H = Math.atan2(B, A) * 180 / Math.PI;
    if (H < 0) H += 360;
    return { L, C, H };
  }

  function oklchToHex(L, C, H) {
    // 逐步降低 chroma 直到进入 sRGB 色域
    let c = Math.max(0, C);
    const rad = H * Math.PI / 180;
    for (let i = 0; i < 40; i++) {
      const a = c * Math.cos(rad), b = c * Math.sin(rad);
      const rgb = oklabToLinearRgb(L, a, b);
      if (rgb.every((v) => v >= -0.0005 && v <= 1.0005)) {
        return rgbToHex(linearToSrgb(clamp01(rgb[0])) / 255, linearToSrgb(clamp01(rgb[1])) / 255, linearToSrgb(clamp01(rgb[2])) / 255);
      }
      c *= 0.94;
    }
    const g = linearToSrgb(clamp01(L)) / 255;
    return rgbToHex(g, g, g);
  }

  // ---------- 色调板（Tonal Palettes）----------
  // 种子色 → 6 条 0..100 的 tone 阶
  function tonalPalettes(seedHex, variant) {
    const s = hexToOklch(seedHex);
    const H = s.H;
    let primaryC = 0.145, secondaryC = 0.045, tertiaryC = 0.115, tertiaryH = H + 60;
    if (variant === 'vibrant') { primaryC = 0.185; secondaryC = 0.11; tertiaryC = 0.16; }
    else if (variant === 'expressive') { primaryC = 0.165; secondaryC = 0.085; tertiaryC = 0.15; tertiaryH = H + 110; }
    else if (variant === 'neutral') { primaryC = 0.07; secondaryC = 0.03; tertiaryC = 0.06; }
    else if (variant === 'monochrome') { primaryC = 0.004; secondaryC = 0.004; tertiaryC = 0.004; }
    else if (variant === 'content') { primaryC = Math.max(0.05, Math.min(0.2, s.C)); }

    const mk = (h, c) => (tone) => oklchToHex(tone / 100, c, h);
    return {
      primary: mk(H, primaryC),
      secondary: mk(H, secondaryC),
      tertiary: mk(tertiaryH, tertiaryC),
      neutral: mk(H, 0.008),
      neutralVariant: mk(H, 0.022),
      error: mk(27, 0.165),
    };
  }

  // 角色 → tone 的映射（MD3 明/暗）
  const ROLE_TONES_LIGHT = {
    primary: ['primary', 40], onPrimary: ['primary', 100], primaryContainer: ['primary', 90], onPrimaryContainer: ['primary', 10],
    secondary: ['secondary', 40], onSecondary: ['secondary', 100], secondaryContainer: ['secondary', 90], onSecondaryContainer: ['secondary', 10],
    tertiary: ['tertiary', 40], onTertiary: ['tertiary', 100], tertiaryContainer: ['tertiary', 90], onTertiaryContainer: ['tertiary', 10],
    error: ['error', 40], onError: ['error', 100], errorContainer: ['error', 90], onErrorContainer: ['error', 10],
    background: ['neutral', 98], onBackground: ['neutral', 10],
    surface: ['neutral', 98], onSurface: ['neutral', 10],
    surfaceVariant: ['neutralVariant', 90], onSurfaceVariant: ['neutralVariant', 30],
    surfaceContainerLowest: ['neutral', 100], surfaceContainerLow: ['neutral', 96], surfaceContainer: ['neutral', 94],
    surfaceContainerHigh: ['neutral', 92], surfaceContainerHighest: ['neutral', 90],
    outline: ['neutralVariant', 50], outlineVariant: ['neutralVariant', 80],
    inverseSurface: ['neutral', 20], inverseOnSurface: ['neutral', 95], inversePrimary: ['primary', 80],
    scrim: ['neutral', 0],
  };
  const ROLE_TONES_DARK = {
    primary: ['primary', 80], onPrimary: ['primary', 20], primaryContainer: ['primary', 30], onPrimaryContainer: ['primary', 90],
    secondary: ['secondary', 80], onSecondary: ['secondary', 20], secondaryContainer: ['secondary', 30], onSecondaryContainer: ['secondary', 90],
    tertiary: ['tertiary', 80], onTertiary: ['tertiary', 20], tertiaryContainer: ['tertiary', 30], onTertiaryContainer: ['tertiary', 90],
    error: ['error', 80], onError: ['error', 20], errorContainer: ['error', 30], onErrorContainer: ['error', 90],
    background: ['neutral', 6], onBackground: ['neutral', 90],
    surface: ['neutral', 6], onSurface: ['neutral', 90],
    surfaceVariant: ['neutralVariant', 30], onSurfaceVariant: ['neutralVariant', 80],
    surfaceContainerLowest: ['neutral', 4], surfaceContainerLow: ['neutral', 10], surfaceContainer: ['neutral', 12],
    surfaceContainerHigh: ['neutral', 17], surfaceContainerHighest: ['neutral', 22],
    outline: ['neutralVariant', 60], outlineVariant: ['neutralVariant', 30],
    inverseSurface: ['neutral', 90], inverseOnSurface: ['neutral', 20], inversePrimary: ['primary', 40],
    scrim: ['neutral', 0],
  };

  function generateScheme(seedHex, opts) {
    const o = Object.assign({ dark: true, variant: 'tonal' }, opts || {});
    const pal = tonalPalettes(seedHex, o.variant);
    const map = o.dark ? ROLE_TONES_DARK : ROLE_TONES_LIGHT;
    const roles = {};
    for (const k of Object.keys(map)) {
      const [p, t] = map[k];
      roles[k] = pal[p](t);
    }
    roles._palettes = pal;
    roles._seed = seedHex;
    roles._dark = o.dark;
    roles._variant = o.variant;
    return roles;
  }

  // ---------- 应用到 CSS 变量 ----------
  function kebab(s) { return s.replace(/([A-Z])/g, '-$1').toLowerCase(); }
  function applyScheme(roles) {
    const root = document.documentElement;
    for (const k of Object.keys(roles)) {
      if (k.startsWith('_')) continue;
      root.style.setProperty('--md-' + kebab(k), roles[k]);
    }
    root.style.setProperty('--md-dark', roles._dark ? '1' : '0');
    root.classList.toggle('md-dark', !!roles._dark);
    // 玻璃着色 / 背景场景用色
    root.style.setProperty('--glass-tint', hexToRgba(roles.primary, roles._dark ? 0.10 : 0.08));
    root.style.setProperty('--glass-border', hexToRgba(roles.onSurface, roles._dark ? 0.20 : 0.14));
    root.style.setProperty('--scene-bg', roles._dark ? '#05070c' : '#e9edf5');
    root.style.setProperty('--scene-c1', roles.primary);
    root.style.setProperty('--scene-c2', roles.tertiary);
    root.style.setProperty('--scene-c3', roles.secondary);
  }

  function hexToRgba(hex, a) {
    const [r, g, b] = hexToRgb(hex);
    return 'rgba(' + r + ',' + g + ',' + b + ',' + a + ')';
  }

  // ---------- 预设种子色 ----------
  const SEEDS = [
    { id: 'bamboo', name: '竹青', hex: '#2E7D6B' },
    { id: 'vermilion', name: '朱砂', hex: '#C4492E' },
    { id: 'indigo', name: '靛蓝', hex: '#3B5BDB' },
    { id: 'amber', name: '琥珀', hex: '#B8892F' },
    { id: 'wisteria', name: '紫藤', hex: '#7C5CD6' },
    { id: 'turquoise', name: '松石', hex: '#0E8C8C' },
    { id: 'rose', name: '玫瑰', hex: '#C2185B' },
    { id: 'graphite', name: '石墨', hex: '#3C4043' },
    { id: 'ocean', name: '海盐', hex: '#2F6FED' },
    { id: 'moss', name: '苔绿', hex: '#5B7F3A' },
  ];

  window.MD3 = { hexToOklch, oklchToHex, tonalPalettes, generateScheme, applyScheme, SEEDS, hexToRgba, rgbToHex, hexToRgb };
})();
