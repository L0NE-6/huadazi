package dev.echoreply.hook.extras

/**
 * BYD 安全打卡页的注入脚本（自研，按打卡页的 DOM 行为规格重写）。
 *
 * 脚本做四件事：
 * 1. 找单选组（input[type=radio]），在同名隐藏域里读正确答案字母（没有隐藏域时走关键词规则兜底）；
 * 2. 点选对应选项（同时点它的 label，兼容只监听 label 点击的组件）；
 * 3. 手抄题：把 #handQuestion 的值抄进 #answerHandQuestion；
 * 4. 状态机循环：作答 → 点「提交」→ 看反馈（「重答」就重来，「继续打卡」就进下一轮，直到 maxRounds）。
 *
 * 只往页面里注入这一份脚本，所有异常都在脚本内部吞掉并返回字符串，不影响宿主页面。
 * 配置占位符：__MAX_ROUNDS__ / __RATE_TARGET__ / __AUTO_START__（由 [bootstrap] 替换成数字/布尔）。
 */
internal object BydQuizScript {

    /** 生成带配置的注入脚本；maxRounds 限 1..200，rateTarget 限 50..100。 */
    fun bootstrap(maxRounds: Int, rateTarget: Int, autoStart: Boolean): String =
        TEMPLATE
            .replace("__MAX_ROUNDS__", maxRounds.coerceIn(1, 200).toString())
            .replace("__RATE_TARGET__", rateTarget.coerceIn(50, 100).toString())
            .replace("__AUTO_START__", if (autoStart) "true" else "false")

    private val TEMPLATE: String = """(function () {
  // DOM 选择器说明（来自对打卡页结构的观察；括号内是把握程度）：
  // - input[type=radio] 按 name 分组（确定：页面单选组按 name 提交）
  // - 同容器 input[type=hidden] 同名隐藏域 = 正确答案（确定：真实页面用隐藏域存正确选项字母）
  // - .qtext1 题干 / .content 题目容器（较确定；找不到 .qtext1 时退回容器全文）
  // - #handQuestion / #answerHandQuestion 手抄题输入框（较确定；缺失就跳过手抄）
  // - 按钮文字「提交」「重答 / 重新答题」「继续打卡」（确定）
  // - 弹层关闭控件：按文字/class 猜（不确定，只点面积很小的控件兜底）
  try {
    var CFG = { maxRounds: __MAX_ROUNDS__, rateTarget: __RATE_TARGET__, autoStart: __AUTO_START__ };
    if (!CFG.autoStart) { return 'auto_start=false'; }
    if (window.__echoBydQuiz) { return 'already'; }
    var S = {
      round: 0, phase: 'answer', retries: 0, submits: 0, stuck: 0, wrong: 0,
      answered: 0, startedAt: Date.now(), lastActionAt: 0, done: false
    };
    window.__echoBydQuiz = S;

    function log(m) { try { console.log('[EchoBydQuiz] ' + m); } catch (e) {} }

    function allDocs() {
      var out = [document];
      try {
        var frames = document.querySelectorAll('iframe');
        for (var i = 0; i < frames.length; i++) {
          try {
            var d = frames[i].contentDocument;
            if (d && d.body) { out.push(d); }
          } catch (e) {}
        }
      } catch (e) {}
      return out;
    }

    function norm(s) { return String(s == null ? '' : s).replace(/[\s\u00a0]+/g, ' ').trim(); }

    function styleOf(el) {
      try {
        var doc = el.ownerDocument || document;
        var w = doc.defaultView || window;
        return w.getComputedStyle ? w.getComputedStyle(el) : null;
      } catch (e) { return null; }
    }

    function isVisible(el) {
      if (!el || !el.getBoundingClientRect) { return false; }
      try {
        var st = styleOf(el);
        if (st) {
          if (st.display === 'none' || st.visibility === 'hidden') { return false; }
          var op = parseFloat(st.opacity);
          if (!isNaN(op) && op <= 0.05) { return false; }
        }
        var r = el.getBoundingClientRect();
        return r.width > 0 && r.height > 0;
      } catch (e) { return true; }
    }

    function fire(el) {
      if (!el) { return false; }
      try { el.scrollIntoView({ block: 'center' }); } catch (e) {}
      var r = null;
      try { r = el.getBoundingClientRect(); } catch (e) {}
      var opt = { bubbles: true, cancelable: true, composed: true };
      if (r) { opt.clientX = r.left + r.width / 2; opt.clientY = r.top + r.height / 2; }
      var types = ['pointerdown', 'mousedown', 'pointerup', 'mouseup', 'click'];
      for (var i = 0; i < types.length; i++) {
        try {
          var Ev = (types[i].indexOf('pointer') === 0 && typeof PointerEvent !== 'undefined') ? PointerEvent : MouseEvent;
          el.dispatchEvent(new Ev(types[i], opt));
        } catch (e) {}
      }
      try { if (typeof el.click === 'function') { el.click(); } } catch (e) {}
      return true;
    }

    function labelText(inp) {
      try {
        var lab = inp.closest ? inp.closest('label') : null;
        if (!lab && inp.id) {
          lab = (inp.ownerDocument || document).querySelector('label[for="' + inp.id + '"]');
        }
        if (lab) { return norm(lab.innerText || lab.textContent || ''); }
        return norm((inp.parentElement && inp.parentElement.innerText) || '');
      } catch (e) { return ''; }
    }

    function clickRadio(inp) {
      if (!inp) { return; }
      try { inp.checked = true; } catch (e) {}
      fire(inp);
      try { inp.dispatchEvent(new Event('input', { bubbles: true })); } catch (e) {}
      try { inp.dispatchEvent(new Event('change', { bubbles: true })); } catch (e) {}
      var lab = null;
      try {
        if (inp.id) { lab = (inp.ownerDocument || document).querySelector('label[for="' + inp.id + '"]'); }
      } catch (e) {}
      try { if (!lab && inp.closest) { lab = inp.closest('label'); } } catch (e) {}
      if (lab) { fire(lab); }
    }

    // 单选组：按 name 分组；没有 name 时按纵向位置跳变切分。
    function radioGroups() {
      var out = [];
      var docs = allDocs();
      for (var k = 0; k < docs.length; k++) {
        var inputs = docs[k].querySelectorAll('input[type=radio], input[type=checkbox]');
        var cur = null;
        for (var i = 0; i < inputs.length; i++) {
          var inp = inputs[i];
          var nm = String(inp.name || '');
          var top = 0;
          try { top = inp.getBoundingClientRect().top; } catch (e) {}
          if (!cur || (nm && cur.name && nm !== cur.name) || (!nm && Math.abs(top - cur.lastTop) > 90)) {
            cur = { name: nm, items: [], lastTop: top };
            out.push(cur);
          }
          cur.items.push(inp);
          cur.lastTop = top;
        }
      }
      return out;
    }

    // 从选项向上找「同容器里带同名隐藏域」的祖先（隐藏域的值就是正确答案），最多 8 层。
    function findContainer(inp, name) {
      var el = inp;
      var depth = 0;
      while (el && depth < 8) {
        try {
          if (name && el.querySelectorAll) {
            var hs = el.querySelectorAll('input[type=hidden]');
            for (var i = 0; i < hs.length; i++) {
              if (String(hs[i].name) === name && norm(hs[i].value || '')) { return el; }
            }
          }
        } catch (e) {}
        el = el.parentElement;
        depth++;
      }
      try { return (inp.closest && inp.closest('.content')) || null; } catch (e) { return null; }
    }

    function hiddenValue(box, name) {
      try {
        if (!box || !name) { return ''; }
        var hs = box.querySelectorAll('input[type=hidden]');
        for (var i = 0; i < hs.length; i++) {
          if (String(hs[i].name) === name) {
            var v = norm(hs[i].value || '');
            if (v) { return v; }
          }
        }
      } catch (e) {}
      return '';
    }

    function questionText(box) {
      try {
        if (!box) { return ''; }
        var q = box.querySelector('.qtext1');
        if (q) { return norm(q.innerText || q.textContent || ''); }
        return norm(box.innerText || box.textContent || '').slice(0, 300);
      } catch (e) { return ''; }
    }

    // 兜底关键词规则（隐藏正确答案缺失时用），与 core:engine 的 BydQuizSupport.RULES 同一份。
    var RULES = [
      { q: ['受限空间'], a: ['通风'] },
      { q: ['灭火器', '压力表'], a: ['偏低'] },
      { q: ['干粉'], a: ['化学抑制'] },
      { q: ['电气火灾'], a: ['断电'] },
      { q: ['安全帽'], a: ['下颌带'] },
      { q: ['高处作业'], a: ['安全带'] },
      { q: ['火警'], a: ['119'] },
      { q: ['急救'], a: ['120'] },
      { q: ['触电'], a: ['切断电源'] },
      { q: ['动火'], a: ['动火证'] },
      { q: ['逃生', '疏散'], a: ['弯腰'] },
      { q: ['安全出口'], a: ['不得锁闭'] }
    ];

    function pickByRules(qText, opts) {
      var qt = norm(qText);
      if (!qt) { return ''; }
      for (var i = 0; i < RULES.length; i++) {
        var rule = RULES[i];
        var hit = false;
        for (var j = 0; j < rule.q.length; j++) {
          if (qt.indexOf(rule.q[j]) >= 0) { hit = true; break; }
        }
        if (!hit) { continue; }
        for (var m = 0; m < rule.a.length; m++) {
          for (var n = 0; n < opts.length; n++) {
            if (norm(opts[n].text).indexOf(rule.a[m]) >= 0) { return opts[n].letter; }
          }
        }
      }
      return '';
    }

    function letterOf(hidden, opts) {
      var h = norm(hidden).toUpperCase();
      if (!h) { return ''; }
      for (var i = 0; i < opts.length; i++) {
        if (norm(opts[i].letter).toUpperCase() === h.charAt(0)) { return opts[i].letter; }
      }
      // 隐藏域里可能是答案全文而不是字母：按选项文本包含匹配
      for (var j = 0; j < opts.length; j++) {
        var t = norm(opts[j].text).toUpperCase();
        if (t && (h.indexOf(t) >= 0 || t.indexOf(h) >= 0)) { return opts[j].letter; }
      }
      return '';
    }

    function answerAll() {
      var groups = radioGroups();
      var seen = {};
      var list = [];
      for (var i = 0; i < groups.length; i++) {
        var g = groups[i];
        // 同一题可能被渲染两遍（name 相同）：只处理第一组
        if (!g.name || seen[g.name]) { continue; }
        seen[g.name] = true;
        var opts = [];
        for (var j = 0; j < g.items.length; j++) {
          opts.push({ letter: norm(g.items[j].value || ''), text: labelText(g.items[j]) });
        }
        if (opts.length < 2) { continue; }
        var box = findContainer(g.items[0], g.name);
        list.push({
          name: g.name, group: g, opts: opts,
          hidden: hiddenValue(box, g.name), qText: questionText(box)
        });
      }
      var total = list.length;
      if (total === 0) { return { total: 0, answered: 0 }; }

      // 控分：rate_target < 100 时，末尾若干题故意选错
      var wrongQuota = 0;
      if (CFG.rateTarget < 100) {
        wrongQuota = Math.round(total * (100 - CFG.rateTarget) / 100);
        if (wrongQuota < 1 && total > 1) { wrongQuota = 1; }
      }

      var answered = 0;
      for (var k = 0; k < total; k++) {
        var item = list[k];
        var letter = letterOf(item.hidden, item.opts);
        if (!letter) { letter = pickByRules(item.qText, item.opts); }
        if (!letter) {
          log('无法判定答案，跳过: ' + item.name + ' | ' + item.qText.slice(0, 40));
          continue;
        }
        var target = null;
        for (var n = 0; n < item.group.items.length; n++) {
          if (norm(item.group.items[n].value || '').toUpperCase() === String(letter).toUpperCase()) {
            target = item.group.items[n];
            break;
          }
        }
        if (!target) { continue; }
        if (wrongQuota > 0 && k >= total - wrongQuota) {
          for (var p = 0; p < item.group.items.length; p++) {
            if (item.group.items[p] !== target) { target = item.group.items[p]; S.wrong++; break; }
          }
        }
        clickRadio(target);
        answered++;
      }
      return { total: total, answered: answered };
    }

    function fillHandCopy() {
      try {
        var src = document.getElementById('handQuestion');
        var dst = document.getElementById('answerHandQuestion');
        if (!src || !dst) { return false; }
        var want = norm(src.value || '');
        if (!want) { return false; }
        try { dst.focus(); } catch (e) {}
        dst.value = want;
        try { dst.dispatchEvent(new Event('input', { bubbles: true })); } catch (e) {}
        try { dst.dispatchEvent(new Event('change', { bubbles: true })); } catch (e) {}
        return dst.value === want;
      } catch (e) { return false; }
    }

    function findClickable(words) {
      var docs = allDocs();
      var best = null;
      var bestArea = 1e9;
      for (var k = 0; k < docs.length; k++) {
        var els = docs[k].querySelectorAll('button, input[type=button], input[type=submit], a, div, span');
        for (var i = 0; i < els.length; i++) {
          var el = els[i];
          if (!isVisible(el)) { continue; }
          var t = norm(el.innerText || el.textContent || el.value || '');
          if (!t || t.length > 12) { continue; }
          var match = false;
          for (var j = 0; j < words.length; j++) {
            if (t === words[j]) { match = true; break; }
          }
          if (!match) { continue; }
          var r = el.getBoundingClientRect();
          var area = r.width * r.height;
          if (area < bestArea) { best = el; bestArea = area; }
        }
      }
      return best;
    }

    function clickButton(words) {
      var el = findClickable(words);
      if (!el) { return false; }
      fire(el);
      return true;
    }

    // 关闭整屏提示层：只点文字精确命中且面积很小的控件，避免误点正文
    function dismissPopups() {
      var words = ['关闭', '×', '✕', '✖', '✗', '╳', '我知道了', '知道了', '跳过', '以后再说', '关闭广告', '不再提示', '收起'];
      var docs = allDocs();
      for (var k = 0; k < docs.length; k++) {
        var els = docs[k].querySelectorAll('div, span, a, button, i, img, label');
        for (var i = 0; i < els.length; i++) {
          var el = els[i];
          if (!isVisible(el)) { continue; }
          var t = norm(el.innerText || el.textContent || el.getAttribute('alt') || el.getAttribute('aria-label') || '');
          var cls = String(el.className || '') + ' ' + String(el.id || '');
          var hit = false;
          for (var j = 0; j < words.length; j++) {
            if (t === words[j]) { hit = true; break; }
          }
          if (!hit && /close|dismiss/i.test(cls) && t.length <= 4) { hit = true; }
          if (!hit) { continue; }
          var r = el.getBoundingClientRect();
          if (r.width > 220 || r.height > 220) { continue; }
          fire(el);
          return true;
        }
      }
      return false;
    }

    function finish(reason) {
      S.done = true;
      try { clearInterval(timer); } catch (e) {}
      log('结束: ' + reason + '（轮次=' + S.round + ' 作答=' + S.answered + ' 故意错=' + S.wrong + '）');
    }

    function tick() {
      if (S.done) { return; }
      var now = Date.now();
      if (now - S.startedAt > 600000) { finish('timeout'); return; }

      dismissPopups();

      if (S.phase === 'answer') {
        if (now - S.lastActionAt < 800) { return; }
        var res = answerAll();
        if (res.total > 0 && res.answered > 0) {
          fillHandCopy();
          S.answered += res.answered;
          S.lastActionAt = now;
          S.phase = 'submit';
          log('已作答 ' + res.answered + '/' + res.total + ' 题');
          return;
        }
        if (res.total === 0) {
          if (clickButton(['安全打卡', '立即打卡', '开始打卡', '去打卡'])) {
            S.lastActionAt = now;
            log('点击打卡入口按钮');
            return;
          }
          if (findClickable(['提交', '提交答案'])) {
            S.phase = 'submit';
          }
          return;
        }
        // 有题目但一道都判定不出来：连续 3 拍仍然如此 → 尝试提交，让页面给反馈
        S.stuck++;
        if (S.stuck >= 3) {
          S.stuck = 0;
          S.phase = 'submit';
          S.lastActionAt = now;
        }
        return;
      }

      if (S.phase === 'submit') {
        if (now - S.lastActionAt < 1000) { return; }
        fillHandCopy();
        if (clickButton(['提交', '提交答案', '立即提交'])) {
          S.submits++;
          S.lastActionAt = now;
          S.phase = 'feedback';
          log('已点击提交（第 ' + (S.round + 1) + ' 轮）');
        } else if (findClickable(['继续打卡']) || findClickable(['重答', '重新答题'])) {
          S.phase = 'feedback';
          S.lastActionAt = now - 2000;
        }
        return;
      }

      if (S.phase === 'feedback') {
        if (now - S.lastActionAt < 1500) { return; }
        var againBtn = findClickable(['重答', '重新答题']);
        if (againBtn) {
          S.retries++;
          S.lastActionAt = now;
          if (S.retries > 3) { finish('retry-limit'); return; }
          fire(againBtn);
          S.phase = 'answer';
          S.submits = 0;
          S.stuck = 0;
          log('检测到「重答」，重新作答（第 ' + S.retries + ' 次）');
          return;
        }
        var nextBtn = findClickable(['继续打卡']);
        if (nextBtn) {
          S.round++;
          S.lastActionAt = now;
          if (S.round >= CFG.maxRounds) { finish('rounds-done'); return; }
          fire(nextBtn);
          S.phase = 'answer';
          S.retries = 0;
          S.submits = 0;
          S.stuck = 0;
          log('点击「继续打卡」，进入第 ' + (S.round + 1) + ' 轮');
          return;
        }
        if (now - S.lastActionAt > 8000) {
          if (S.submits < 2 && clickButton(['提交', '提交答案'])) {
            S.submits++;
            S.lastActionAt = now;
            return;
          }
          S.round++;
          if (S.round >= CFG.maxRounds) { finish('no-feedback'); return; }
          S.phase = 'answer';
          S.submits = 0;
          S.stuck = 0;
        }
      }
    }

    var timer = setInterval(tick, 1200);
    setTimeout(function () { if (!S.done) { finish('hard-timeout'); } }, 600000);
    log('已注入：maxRounds=' + CFG.maxRounds + ' rateTarget=' + CFG.rateTarget);
    return 'installed';
  } catch (e) {
    return 'err:' + (e && e.message ? e.message : e);
  }
})()"""
}
