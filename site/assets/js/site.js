/* Keystone site: progressive enhancement only. Everything works offline from a folder (no fetch, no CDNs). */
(function () {
  'use strict';
  var d = document, reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
  var $ = function (s, r) { return (r || d).querySelector(s); }, $$ = function (s, r) { return Array.prototype.slice.call((r || d).querySelectorAll(s)); };

  /* colour theme: stored choice wins; otherwise follow prefers-color-scheme */
  var THEME_KEY = 'ks-theme';
  function systemTheme() { return matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark'; }
  function storedTheme() { try { var t = localStorage.getItem(THEME_KEY); return (t === 'light' || t === 'dark') ? t : null; } catch (e) { return null; } }
  function applyTheme(theme, persist) {
    d.documentElement.setAttribute('data-theme', theme);
    d.documentElement.style.colorScheme = theme;
    var meta = $('#theme-color') || $('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', theme === 'light' ? '#faf6f1' : '#0b0d11');
    $$('[data-theme-toggle]').forEach(function (btn) {
      var next = theme === 'light' ? 'dark' : 'light';
      btn.setAttribute('aria-label', 'Switch to ' + next + ' theme');
      btn.setAttribute('title', 'Switch to ' + next + ' theme');
      btn.setAttribute('aria-pressed', String(theme === 'light'));
    });
    if (persist) try { localStorage.setItem(THEME_KEY, theme); } catch (e) {}
    d.dispatchEvent(new CustomEvent('ks-theme', { detail: theme }));
  }
  applyTheme(storedTheme() || systemTheme(), false);
  $$('[data-theme-toggle]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      applyTheme((d.documentElement.getAttribute('data-theme') === 'light') ? 'dark' : 'light', true);
    });
  });
  var mq = matchMedia('(prefers-color-scheme: light)');
  var onSys = function () { if (!storedTheme()) applyTheme(systemTheme(), false); };
  if (mq.addEventListener) mq.addEventListener('change', onSys); else if (mq.addListener) mq.addListener(onSys);

  /* reveal on scroll */
  var rev = $$('.reveal');
  if ('IntersectionObserver' in window && !reduce) {
    var io = new IntersectionObserver(function (es) { es.forEach(function (e) { if (e.isIntersecting) { e.target.classList.add('in'); io.unobserve(e.target); } }); }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });
    rev.forEach(function (el) { io.observe(el); });
  } else rev.forEach(function (el) { el.classList.add('in'); });

  /* cursor glow on cards */
  $$('.card, .rcard').forEach(function (c) {
    c.addEventListener('pointermove', function (e) { var r = c.getBoundingClientRect(); c.style.setProperty('--mx', (e.clientX - r.left) + 'px'); c.style.setProperty('--my', (e.clientY - r.top) + 'px'); });
  });

  /* copy buttons */
  $$('.copy').forEach(function (b) {
    b.addEventListener('click', function () {
      var code = b.closest('.code').querySelector('code'), text = code.innerText;
      var done = function () { b.classList.add('done'); b.lastChild.textContent = 'Copied'; setTimeout(function () { b.classList.remove('done'); b.lastChild.textContent = 'Copy'; }, 1600); };
      if (navigator.clipboard && window.isSecureContext) navigator.clipboard.writeText(text).then(done, fallback); else fallback();
      function fallback() { var t = d.createElement('textarea'); t.value = text; t.style.position = 'fixed'; t.style.opacity = '0'; d.body.appendChild(t); t.select(); try { d.execCommand('copy'); done(); } catch (e) {} d.body.removeChild(t); }
    });
  });

  /* tabs */
  $$('[data-tabs]').forEach(function (g) {
    var btns = $$('[role=tab]', g), panes = $$('.tab-pane', g);
    function show(id) { btns.forEach(function (b) { b.setAttribute('aria-selected', String(b.dataset.tab === id)); }); panes.forEach(function (p) { p.classList.toggle('on', p.dataset.pane === id); }); }
    btns.forEach(function (b) { b.addEventListener('click', function () { show(b.dataset.tab); }); });
    show(btns[0].dataset.tab);
  });

  /* docs: highlight current heading in the table of contents */
  var toc = $$('.toc a');
  if (toc.length && 'IntersectionObserver' in window) {
    var map = {}; toc.forEach(function (a) { map[a.getAttribute('href').slice(1)] = a; });
    var hs = $$('.prose h2[id], .prose h3[id]');
    var so = new IntersectionObserver(function (es) { es.forEach(function (e) { if (e.isIntersecting) { toc.forEach(function (a) { a.classList.remove('on'); }); var a = map[e.target.id]; if (a) a.classList.add('on'); } }); }, { rootMargin: '-72px 0px -70% 0px' });
    hs.forEach(function (h) { so.observe(h); });
  }

  /* search (index is loaded from assets/js/search-index.js as a plain script, so it works from file://) */
  var modal = $('#search'), q = $('#q'), res = $('#results'), sel = 0, items = [], last = null;
  if (!modal) return;
  function open() { last = d.activeElement; modal.hidden = false; d.body.style.overflow = 'hidden'; q.value = ''; render(''); setTimeout(function () { q.focus(); }, 10); }
  function close() { modal.hidden = true; d.body.style.overflow = ''; if (last) last.focus(); }
  $$('[data-search]').forEach(function (b) { b.addEventListener('click', open); });
  modal.addEventListener('mousedown', function (e) { if (e.target === modal) close(); });
  d.addEventListener('keydown', function (e) {
    var typing = /input|textarea|select/i.test((d.activeElement || {}).tagName || '');
    if ((e.key === 'k' && (e.ctrlKey || e.metaKey)) || (e.key === '/' && !typing && modal.hidden)) { e.preventDefault(); modal.hidden ? open() : close(); }
    else if (!modal.hidden) {
      if (e.key === 'Escape') close();
      else if (e.key === 'ArrowDown') { e.preventDefault(); move(1); }
      else if (e.key === 'ArrowUp') { e.preventDefault(); move(-1); }
      else if (e.key === 'Enter' && items[sel]) { location.href = items[sel].href; }
    }
  });
  function move(n) { if (!items.length) return; sel = (sel + n + items.length) % items.length; paint(); }
  function paint() { $$('a', res).forEach(function (a, i) { a.classList.toggle('sel', i === sel); if (i === sel) a.scrollIntoView({ block: 'nearest' }); }); }
  var esc = function (s) { return s.replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); };
  function search(str) {
    var terms = str.toLowerCase().split(/\s+/).filter(Boolean); if (!terms.length) return [];
    var out = [];
    (window.KS_INDEX || []).forEach(function (e) {
      var h = (e.h || '').toLowerCase(), t = (e.t || '').toLowerCase(), x = (e.x || '').toLowerCase(), score = 0;
      for (var i = 0; i < terms.length; i++) {
        var w = terms[i], s = 0;
        if (h.indexOf(w) > -1) s += 8; if (t.indexOf(w) > -1) s += 3;
        var k = x.indexOf(w); if (k > -1) { s += 2; var c = 0; while (k > -1 && c < 4) { c++; k = x.indexOf(w, k + 1); } s += c * .3; }
        if (!s) return; score += s;
      }
      if (/testing\.html|versions-26x/.test(e.p)) score *= 0.5;
      out.push({ e: e, s: score });
    });
    return out.sort(function (a, b) { return b.s - a.s; }).slice(0, 12).map(function (o) { return o.e; });
  }
  function snippet(e, terms) {
    var x = e.x || '', low = x.toLowerCase(), k = -1;
    for (var i = 0; i < terms.length; i++) { k = low.indexOf(terms[i]); if (k > -1) break; }
    var a = Math.max(0, (k < 0 ? 0 : k) - 40), s = esc(x.slice(a, a + 140));
    terms.forEach(function (w) { if (w.length > 1) s = s.replace(new RegExp('(' + w.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + ')', 'ig'), '<mark>$1</mark>'); });
    return (a > 0 ? '\u2026' : '') + s + (a + 140 < x.length ? '\u2026' : '');
  }
  var QUICK = [['Install Keystone', 'docs/players.html#installing'], ['Your first mod', 'docs/first-mod.html'], ['Compatibility layer', 'docs/compat.html'], ['Python mods', 'docs/python-mods.html'], ['Roadmap', 'roadmap.html'], ['FAQ & troubleshooting', 'docs/faq.html']];
  function render(str) {
    var root = window.KS_ROOT || '';
    if (!str.trim()) { items = QUICK.map(function (r) { return { href: root + r[1] }; }); res.innerHTML = '<div class="sr-label">Quick links</div>' + QUICK.map(function (r, i) { return '<a class="' + (i ? '' : 'sel') + '" href="' + root + r[1] + '"><b>' + r[0] + '</b></a>'; }).join(''); sel = 0; return; }
    var terms = str.toLowerCase().split(/\s+/).filter(Boolean), r = search(str);
    items = r.map(function (e) { return { href: root + e.p + (e.a ? '#' + e.a : '') }; }); sel = 0;
    res.innerHTML = r.length ? r.map(function (e, i) { return '<a class="' + (i ? '' : 'sel') + '" href="' + root + e.p + (e.a ? '#' + e.a : '') + '"><span class="sr-page">' + esc(e.t) + '</span><b>' + esc(e.h || e.t) + '</b><span class="sr-snip">' + snippet(e, terms) + '</span></a>'; }).join('') : '<div class="sr-empty">No results for \u201C' + esc(str) + '\u201D</div>';
  }
  q.addEventListener('input', function () { render(q.value); });
})();
