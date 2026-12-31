/* ============================================================
 * glass.js — 液态玻璃 WebGL 渲染器（GLSL ES 1.00 / WebGL1）
 *
 * 原理：
 *  1) 全屏程序：程序化场景 sceneAt(px)（深色底 + 3 个流动色团 + 细环 + 暗角）
 *  2) 面板程序：对每个 [data-glass] 元素，画一个圆角矩形 quad：
 *       - 用圆角矩形 SDF 求「到边缘的距离」
 *       - 边缘附近用 circleMap 计算折射位移（refractionHeight / refractionAmount）
 *       - 沿法线方向 + depth 做透镜式偏移
 *       - R/G/B 用不同偏移采样 → 色散（chromatic dispersion）
 *       - frost > 0 时叠加 12 点模糊（磨砂选项）
 *       - tint 着色 + 边缘高光（specular rim）
 *  3) 面板画在同一张 canvas 上（canvas 在 DOM 之下），DOM 文本浮在上面。
 *     所以玻璃真的「贴」在页面 UI 上，而不是一张示意图。
 * ============================================================ */
(function () {
  'use strict';

  var canvas = document.getElementById('glass-canvas');
  var root = document.documentElement;

  function fail() {
    root.classList.add('no-gl');
  }
  if (!canvas) { fail(); return; }
  var gl = canvas.getContext('webgl', { alpha: false, antialias: true, premultipliedAlpha: false, preserveDrawingBuffer: true });
  if (!gl) { fail(); return; }

  // ---------- 着色器 ----------
  var VERT = 'attribute vec2 aPos; void main(){ gl_Position = vec4(aPos, 0.0, 1.0); }';

  var COMMON = [
    'precision highp float;',
    'uniform vec2 uRes;',
    'uniform float uTime;',
    'uniform vec3 uBg;',
    'uniform vec3 uC1;',
    'uniform vec3 uC2;',
    'uniform vec3 uC3;',
    'vec3 sceneAt(vec2 px){',
    '  vec2 uv = px / uRes;',
    '  float aspect = uRes.x / uRes.y;',
    '  vec2 p = vec2(uv.x * aspect, uv.y);',
    '  float t = uTime;',
    '  vec3 col = uBg;',
    '  vec2 c1 = vec2(0.22 * aspect + 0.10 * aspect * sin(t * 0.23), 0.74 + 0.09 * cos(t * 0.19));',
    '  col = mix(col, uC1, smoothstep(0.72, 0.05, length(p - c1)) * 0.85);',
    '  vec2 c2 = vec2(0.80 * aspect + 0.10 * aspect * cos(t * 0.17), 0.26 + 0.10 * sin(t * 0.21));',
    '  col = mix(col, uC2, smoothstep(0.62, 0.02, length(p - c2)) * 0.75);',
    '  vec2 c3 = vec2(0.50 * aspect + 0.18 * aspect * sin(t * 0.13 + 1.4), 0.98 + 0.06 * cos(t * 0.25));',
    '  col = mix(col, uC3, smoothstep(0.55, 0.02, length(p - c3)) * 0.55);',
    '  vec2 cc = vec2(0.5 * aspect, 0.5);',
    '  float stripe = smoothstep(0.46, 0.56, fract((p.x * 1.1 + p.y) * 3.4 + t * 0.04));',
    '  col += vec3(0.05, 0.055, 0.07) * stripe * smoothstep(1.1, 0.2, length(p - cc));',
    '  vec2 gg = fract(p * 26.0) - 0.5;',
    '  col += vec3(0.06) * smoothstep(0.18, 0.06, length(gg)) * smoothstep(0.9, 0.15, length(p - cc));',
    '  float ring = sin(length(p - cc) * 46.0 - t * 1.4);',
    '  col += vec3(0.045) * ring * smoothstep(0.9, 0.1, length(p - cc));',
    '  float v = smoothstep(1.25, 0.30, length(p - cc));',
    '  col *= mix(0.62, 1.0, v);',
    '  return col;',
    '}'
  ].join('\n');

  var BG_FRAG = COMMON + '\n' + [
    'void main(){',
    '  gl_FragColor = vec4(sceneAt(gl_FragCoord.xy), 1.0);',
    '}'
  ].join('\n');

  var PANEL_FRAG = COMMON + '\n' + [
    'uniform vec4 uRect;',        // x,y,w,h（像素，原点左下）
    'uniform float uRadius;',
    'uniform float uRefractH;',
    'uniform float uRefractA;',
    'uniform float uDisp;',
    'uniform float uDepth;',
    'uniform float uFrost;',
    'uniform float uHighlight;',
    'uniform vec4 uTint;',
    'float sdRoundBox(vec2 p, vec2 b, float r){',
    '  vec2 q = abs(p) - (b - vec2(r));',
    '  return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;',
    '}',
    'vec2 gradRoundBox(vec2 p, vec2 b, float r){',
    '  vec2 q = abs(p) - (b - vec2(r));',
    '  vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);',
    '  if (q.x > 0.0 || q.y > 0.0) {',
    '    vec2 m = max(q, 0.0);',
    '    float l = max(length(m), 1e-5);',
    '    return s * m / l;',
    '  }',
    '  return s * (q.x > q.y ? vec2(1.0, 0.0) : vec2(0.0, 1.0));',
    '}',
    'float circleMap(float x){ return 1.0 - sqrt(max(0.0, 1.0 - x * x)); }',
    'void main(){',
    '  vec2 halfSize = uRect.zw * 0.5;',
    '  vec2 center = uRect.xy + halfSize;',
    '  vec2 q = gl_FragCoord.xy - center;',
    '  float sd = sdRoundBox(q, halfSize, uRadius);',
    '  if (sd > 1.0) discard;',
    '  float edge = max(-sd, 0.0);',
    '  float h = max(uRefractH, 0.001);',
    '  float f = clamp(1.0 - edge / h, 0.0, 1.0);',
    '  float bend = circleMap(f) * uRefractA;',
    '  vec2 grad = gradRoundBox(q, halfSize, min(uRadius * 1.6, min(halfSize.x, halfSize.y) * 0.98));',
    '  vec2 dir = normalize(grad + uDepth * normalize(q + vec2(1e-4)) + vec2(1e-5));',
    '  vec2 refr = gl_FragCoord.xy + dir * bend;',
    '  float disp = uDisp * ((q.x * q.y) / max(halfSize.x * halfSize.y, 1.0));',
    '  vec2 dv = dir * bend * disp;',
    '  vec3 col;',
    '  col.r = sceneAt(refr + dv).r;',
    '  col.g = sceneAt(refr).g;',
    '  col.b = sceneAt(refr - dv).b;',
    '  if (uFrost > 0.001) {',
    '    vec3 acc = vec3(0.0);',
    '    float rad = 8.0 + uFrost * 30.0;',
    '    for (int i = 0; i < 12; i++) {',
    '      float a = float(i) * 0.5235988;',
    '      float rr = rad * (0.35 + 0.65 * fract(float(i) * 0.3819));',
    '      acc += sceneAt(gl_FragCoord.xy + vec2(cos(a), sin(a)) * rr);',
    '    }',
    '    col = mix(col, acc / 12.0, clamp(uFrost, 0.0, 1.0));',
    '  }',
    '  col = mix(col, uTint.rgb, uTint.a);',
    '  float rim = smoothstep(2.6, 0.0, edge) * uHighlight;',
    '  float topLight = clamp(0.35 + 0.65 * max(dir.y, 0.0), 0.0, 1.0);',
    '  col += vec3(1.0) * rim * (0.18 + 0.5 * topLight);',
    '  float alpha = smoothstep(1.0, 0.0, sd);',
    '  gl_FragColor = vec4(col, alpha);',
    '}'
  ].join('\n');

  function compile(type, src) {
    var s = gl.createShader(type);
    gl.shaderSource(s, src);
    gl.compileShader(s);
    if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) {
      console.error('shader compile failed:', gl.getShaderInfoLog(s));
      return null;
    }
    return s;
  }
  function makeProgram(fragSrc) {
    var vs = compile(gl.VERTEX_SHADER, VERT);
    var fs = compile(gl.FRAGMENT_SHADER, fragSrc);
    if (!vs || !fs) return null;
    var p = gl.createProgram();
    gl.attachShader(p, vs);
    gl.attachShader(p, fs);
    gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) {
      console.error('link failed:', gl.getProgramInfoLog(p));
      return null;
    }
    return p;
  }

  var bgProg = makeProgram(BG_FRAG);
  var panelProg = makeProgram(PANEL_FRAG);
  if (!bgProg || !panelProg) { fail(); return; }

  var buf = gl.createBuffer();
  gl.bindBuffer(gl.ARRAY_BUFFER, buf);
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(8), gl.DYNAMIC_DRAW);

  function bindPos(prog) {
    var loc = gl.getAttribLocation(prog, 'aPos');
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.enableVertexAttribArray(loc);
    gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);
  }

  // ---------- 状态 ----------
  var state = {
    mode: 'liquid',          // liquid | frosted | hybrid
    t: 0,
    last: 0,
    scene: { bg: [0.02, 0.03, 0.05], c1: [0.1, 0.5, 0.4], c2: [0.5, 0.2, 0.5], c3: [0.2, 0.3, 0.8] },
    overrides: new WeakMap(), // el -> params
    dpr: 1,
  };

  function hexToUnit(hex) {
    hex = (hex || '').trim();
    if (hex.charAt(0) === '#') hex = hex.slice(1);
    if (hex.length === 3) hex = hex[0] + hex[0] + hex[1] + hex[1] + hex[2] + hex[2];
    var n = parseInt(hex, 16);
    if (isNaN(n)) return [0.1, 0.1, 0.1];
    return [((n >> 16) & 255) / 255, ((n >> 8) & 255) / 255, (n & 255) / 255];
  }

  function syncTheme() {
    var cs = getComputedStyle(root);
    state.scene.bg = hexToUnit(cs.getPropertyValue('--scene-bg'));
    state.scene.c1 = hexToUnit(cs.getPropertyValue('--scene-c1'));
    state.scene.c2 = hexToUnit(cs.getPropertyValue('--scene-c2'));
    state.scene.c3 = hexToUnit(cs.getPropertyValue('--scene-c3'));
  }

  function resize() {
    var dpr = Math.min(window.devicePixelRatio || 1, 2);
    state.dpr = dpr;
    var w = Math.floor(window.innerWidth * dpr);
    var h = Math.floor(window.innerHeight * dpr);
    if (canvas.width !== w || canvas.height !== h) {
      canvas.width = w;
      canvas.height = h;
    }
  }

  function parseColor(str) {
    // "rgba(r,g,b,a)" 或 "#rrggbb"
    if (!str) return null;
    str = str.trim();
    if (str.charAt(0) === '#') {
      var c = hexToUnit(str);
      return [c[0], c[1], c[2], 1];
    }
    var m = str.match(/rgba?\(([^)]+)\)/);
    if (!m) return null;
    var parts = m[1].split(',').map(function (s) { return parseFloat(s); });
    return [parts[0] / 255, parts[1] / 255, parts[2] / 255, parts.length > 3 ? parts[3] : 1];
  }

  function readTint(el) {
    var ds = el.dataset.tint;
    if (ds) return parseColor(ds) || [1, 1, 1, 0.08];
    var cs = getComputedStyle(el);
    var v = cs.getPropertyValue('--glass-tint');
    return parseColor(v) || [1, 1, 1, 0.08];
  }

  function num(v, fallback) {
    var n = parseFloat(v);
    return isNaN(n) ? fallback : n;
  }

  function paramsFor(el, rect, dpr) {
    var w = rect.width, h = rect.height;
    var cs = getComputedStyle(el);
    var radius = num(el.dataset.radius, num(parseFloat(cs.borderTopLeftRadius), Math.min(w, h) * 0.28));
    var baseH = Math.min(48, Math.max(10, Math.min(w, h) * 0.32));
    var p = {
      radius: radius,
      refractH: num(el.dataset.refractH, baseH),
      refractA: num(el.dataset.refractA, Math.min(16, Math.max(3, baseH * 0.36))),
      disp: num(el.dataset.disp, 0.45),
      depth: num(el.dataset.depth, 0.35),
      frost: num(el.dataset.frost, 0),
      highlight: num(el.dataset.highlight, 0.85),
      tint: readTint(el),
    };
    var ov = state.overrides.get(el);
    if (ov) for (var k in ov) if (Object.prototype.hasOwnProperty.call(ov, k)) p[k] = ov[k];

    if (state.mode === 'frosted') {
      p.refractA *= 0.12; p.disp = 0; p.frost = Math.max(p.frost, 0.95);
    } else if (state.mode === 'hybrid') {
      p.frost = Math.max(p.frost, 0.5);
      p.refractA *= 0.8;
    }
    return p;
  }

  function draw(now) {
    var dt = state.last ? Math.min(0.05, (now - state.last) / 1000) : 0.016;
    state.last = now;
    state.t += dt;
    resize();
    var W = canvas.width, H = canvas.height;
    gl.viewport(0, 0, W, H);

    // 1) 背景
    gl.disable(gl.BLEND);
    gl.useProgram(bgProg);
    bindPos(bgProg);
    var quad = new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]);
    gl.bufferData(gl.ARRAY_BUFFER, quad, gl.DYNAMIC_DRAW);
    gl.uniform2f(gl.getUniformLocation(bgProg, 'uRes'), W, H);
    gl.uniform1f(gl.getUniformLocation(bgProg, 'uTime'), state.t * 0.5);
    gl.uniform3fv(gl.getUniformLocation(bgProg, 'uBg'), state.scene.bg);
    gl.uniform3fv(gl.getUniformLocation(bgProg, 'uC1'), state.scene.c1);
    gl.uniform3fv(gl.getUniformLocation(bgProg, 'uC2'), state.scene.c2);
    gl.uniform3fv(gl.getUniformLocation(bgProg, 'uC3'), state.scene.c3);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);

    // 2) 玻璃面板
    var els = document.querySelectorAll('[data-glass]');
    var dpr = state.dpr;
    gl.useProgram(panelProg);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
    bindPos(panelProg);
    gl.uniform2f(gl.getUniformLocation(panelProg, 'uRes'), W, H);
    gl.uniform1f(gl.getUniformLocation(panelProg, 'uTime'), state.t * 0.5);
    gl.uniform3fv(gl.getUniformLocation(panelProg, 'uBg'), state.scene.bg);
    gl.uniform3fv(gl.getUniformLocation(panelProg, 'uC1'), state.scene.c1);
    gl.uniform3fv(gl.getUniformLocation(panelProg, 'uC2'), state.scene.c2);
    gl.uniform3fv(gl.getUniformLocation(panelProg, 'uC3'), state.scene.c3);

    for (var i = 0; i < els.length; i++) {
      var el = els[i];
      if (el.dataset.glass === 'off') continue;
      var rect = el.getBoundingClientRect();
      if (rect.width < 2 || rect.height < 2) continue;
      if (rect.bottom < 0 || rect.top > window.innerHeight || rect.right < 0 || rect.left > window.innerWidth) continue;
      if (el.offsetParent === null && getComputedStyle(el).position !== 'fixed') continue;

      var x = rect.left * dpr;
      var y = H - (rect.top + rect.height) * dpr;
      var w = rect.width * dpr;
      var h = rect.height * dpr;
      var x1 = (x / W) * 2 - 1, x2 = ((x + w) / W) * 2 - 1;
      var y1 = (y / H) * 2 - 1, y2 = ((y + h) / H) * 2 - 1;
      var q = new Float32Array([x1, y1, x2, y1, x1, y2, x2, y2]);
      gl.bufferData(gl.ARRAY_BUFFER, q, gl.DYNAMIC_DRAW);

      var p = paramsFor(el, rect, dpr);
      gl.uniform4f(gl.getUniformLocation(panelProg, 'uRect'), x, y, w, h);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uRadius'), p.radius * dpr);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uRefractH'), p.refractH * dpr);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uRefractA'), p.refractA * dpr);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uDisp'), p.disp);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uDepth'), p.depth);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uFrost'), p.frost);
      gl.uniform1f(gl.getUniformLocation(panelProg, 'uHighlight'), p.highlight);
      gl.uniform4f(gl.getUniformLocation(panelProg, 'uTint'), p.tint[0], p.tint[1], p.tint[2], p.tint[3]);
      gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    }

    requestAnimationFrame(draw);
  }

  syncTheme();
  resize();
  window.addEventListener('resize', resize);
  requestAnimationFrame(draw);

  window.Glass = {
    syncTheme: syncTheme,
    setMode: function (m) { state.mode = m; },
    getMode: function () { return state.mode; },
    setParams: function (el, obj) {
      var cur = state.overrides.get(el) || {};
      for (var k in obj) if (Object.prototype.hasOwnProperty.call(obj, k)) cur[k] = obj[k];
      state.overrides.set(el, cur);
    },
    clearParams: function (el) { state.overrides.delete(el); },
    state: state,
    fragSource: PANEL_FRAG,
  };
})();
