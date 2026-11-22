/* Keystone Insights prototype. Renders everything from window.KS_INSIGHTS (src/insights-sample.js, EXAMPLE DATA).
 * Hand-written inline SVG/HTML charts; no libraries, no network. Works from file://. */
(function () {
  'use strict';
  var D = window.KS_INSIGHTS;
  var $ = function (s, r) { return (r || document).querySelector(s); };
  if (!D) { var e = $('#ins-app'); if (e) e.innerHTML = '<p class="ins-empty">Could not load src/insights-sample.js.</p>'; return; }
  var LOADER = {}; D.loaders.forEach(function (l) { LOADER[l.id] = l; });
  var COLORS = { fabric: '#62d6e4', neoforge: '#ffab40', forge: '#b79cff', keystone: '#7ddb94' };
  var STATUS_CLASS = { works: 'ok', mostly: 'mostly', partial: 'warn', dev: 'dev', fails: 'no', blocked: 'blocked' };
  var F = { version: 'all', loader: 'all', range: 'all' };
  var sort = { key: 'installs', dir: -1 }, query = '', expanded = false, LIMIT = 12;
  var esc = function (s) { return String(s).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); };
  var fmt = function (n) { return Number(n).toLocaleString('en-GB'); };
  var pct = function (n) { return n == null ? '\u2014' : Math.round(n) + '%'; };
  var vname = function (v) { return v === 'all' ? 'all versions' : 'Minecraft ' + v; };

  /* ---- data views ---- */
  function rows(opt) {
    opt = opt || {};
    var out = [], hidden = 0;
    D.mods.forEach(function (m) {
      if (!opt.anyLoader && F.loader !== 'all' && m.loader !== F.loader) return;
      var vs = Object.keys(m.tested).filter(function (v) { return opt.anyVersion || F.version === 'all' || v === F.version; });
      if (!vs.length) return;
      var inst = 0, sw = 0, si = 0;
      vs.forEach(function (v) {
        var t = m.tested[v], n = t.installs[F.range]; inst += n;
        if (t.success != null) { sw += t.success * n; si += n; }
      });
      var r = { m: m, versions: vs, installs: inst, success: si ? sw / si : null };
      if (inst < D.minInstalls) { hidden++; return; }
      out.push(r);
    });
    out.hidden = hidden;
    return out;
  }
  function sumInstalls(rs, range, ver) {
    return rs.reduce(function (a, r) { return a + r.versions.reduce(function (b, v) { return b + ((!ver || v === ver) ? r.m.tested[v].installs[range] : 0); }, 0); }, 0);
  }
  function weighted(rs) {
    var sw = 0, si = 0;
    rs.forEach(function (r) { r.versions.forEach(function (v) { var t = r.m.tested[v]; if (t.success != null) { var n = t.installs[F.range]; sw += t.success * n; si += n; } }); });
    return si ? sw / si : null;
  }

  /* ---- small svg helpers ---- */
  function spark(trend) {
    var w = 96, h = 28, p = 3, mx = Math.max.apply(null, trend), mn = Math.min.apply(null, trend), span = mx - mn || 1;
    var pts = trend.map(function (v, i) { return [p + i * (w - 2 * p) / (trend.length - 1), h - p - (v - mn) / span * (h - 2 * p)]; });
    var line = pts.map(function (q) { return q[0].toFixed(1) + ',' + q[1].toFixed(1); }).join(' ');
    var a = trend.slice(0, 4).reduce(function (x, y) { return x + y; }, 0), b = trend.slice(-4).reduce(function (x, y) { return x + y; }, 0);
    var ch = Math.round((b - a) / a * 100), up = ch >= 0, light = document.documentElement.getAttribute('data-theme') === 'light', col = up ? (light ? '#15803d' : '#7ddb94') : (light ? '#be123c' : '#ff8a80'), last = pts[pts.length - 1];
    var id = 'g' + Math.random().toString(36).slice(2, 7);
    return '<span class="spark"><svg viewBox="0 0 ' + w + ' ' + h + '" width="' + w + '" height="' + h + '" role="img" aria-label="12-week trend, ' + (up ? 'up ' : 'down ') + Math.abs(ch) + ' percent">' +
      '<defs><linearGradient id="' + id + '" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="' + col + '" stop-opacity=".35"/><stop offset="1" stop-color="' + col + '" stop-opacity="0"/></linearGradient></defs>' +
      '<polygon points="' + p + ',' + h + ' ' + line + ' ' + (w - p) + ',' + h + '" fill="url(#' + id + ')"/>' +
      '<polyline points="' + line + '" fill="none" stroke="' + col + '" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"/>' +
      '<circle cx="' + last[0].toFixed(1) + '" cy="' + last[1].toFixed(1) + '" r="2.4" fill="' + col + '"/></svg>' +
      '<small style="color:' + col + '">' + (up ? '+' : '\u2212') + Math.abs(ch) + '%</small></span>';
  }
  function badge(kind, text) { return '<span class="status ' + kind + '">' + text + '</span>'; }
  function chips(r) {
    return '<span class="vchips">' + r.versions.map(function (v) {
      var t = r.m.tested[v]; return '<i class="vc ' + STATUS_CLASS[t.status] + '" title="' + esc(D.statuses[t.status]) + ' on ' + v + '">' + v + '</i>';
    }).join('') + '</span>';
  }

  /* ---- renderers ---- */
  function renderStats() {
    var rs = rows(), n7 = sumInstalls(rs.map(function (r) { return r; }), 'd7'), avg = weighted(rs);
    // "active this week" always uses the 7-day figures for the same filters
    var save = F.range; F.range = 'd7'; var wk = rows(); var act = sumInstalls(wk, 'd7'); F.range = save;
    var cards = [
      ['layers', 'Mod installs', fmt(sumInstalls(rs, F.range)), D.ranges[F.range] + ' \u00B7 example'],
      ['activity', 'Active this week', fmt(act), 'last 7 days \u00B7 example'],
      ['blocks', 'Mods tracked', String(rs.length), rs.hidden + ' hidden (fewer than ' + D.minInstalls + ' installs)'],
      ['check', 'Avg. compatibility success', pct(avg), 'weighted by installs \u00B7 example'],
    ];
    $('#stats').innerHTML = cards.map(function (c) {
      return '<article class="stat"><span class="stat-ic">' + ICON[c[0]] + '</span><span class="stat-l">' + c[1] + '</span><strong>' + c[2] + '</strong><small>' + c[3] + '</small><em class="ex">Example</em></article>';
    }).join('');
  }

  function renderTable() {
    var rs = rows(), q = query.trim().toLowerCase();
    if (q) rs = rs.filter(function (r) { return r.m.name.toLowerCase().indexOf(q) > -1 || LOADER[r.m.loader].name.toLowerCase().indexOf(q) > -1; });
    var key = sort.key;
    rs.sort(function (a, b) {
      var x, y;
      if (key === 'name') { x = a.m.name.toLowerCase(); y = b.m.name.toLowerCase(); return x < y ? -sort.dir : x > y ? sort.dir : 0; }
      if (key === 'loader') { x = a.m.loader; y = b.m.loader; return x < y ? -sort.dir : x > y ? sort.dir : 0; }
      if (key === 'success') { x = a.success == null ? -1 : a.success; y = b.success == null ? -1 : b.success; }
      else if (key === 'trend') { x = tr(a.m.trend); y = tr(b.m.trend); }
      else { x = a.installs; y = b.installs; }
      return (x - y) * sort.dir;
    });
    function tr(t) { var p = t.slice(0, 4).reduce(function (s, v) { return s + v; }, 0); return (t.slice(-4).reduce(function (s, v) { return s + v; }, 0) - p) / p; }
    var total = rs.length, cut = !expanded && !q && total > LIMIT;
    if (cut) rs = rs.slice(0, LIMIT);
    var cols = [['name', 'Mod'], ['loader', 'Original loader'], ['installs', 'Installs'], ['success', 'Compat. success'], ['status', 'Tested on'], ['trend', '12-week trend']];
    var head = cols.map(function (c) {
      if (c[0] === 'status') return '<th scope="col">' + c[1] + '</th>';
      var on = sort.key === c[0];
      return '<th scope="col" aria-sort="' + (on ? (sort.dir > 0 ? 'ascending' : 'descending') : 'none') + '"><button type="button" data-sort="' + c[0] + '">' + c[1] + '<span class="sort-i">' + (on ? (sort.dir > 0 ? '\u25B2' : '\u25BC') : '\u2195') + '</span></button></th>';
    }).join('');
    var max = rs.reduce(function (a, r) { return Math.max(a, r.installs); }, 1);
    var body = rs.map(function (r) {
      var succ = r.success == null ? '<span class="muted">\u2014 blocked</span>' :
        '<span class="sbar"><i style="width:' + Math.round(r.success) + '%;background:' + (r.success >= 85 ? 'var(--ok)' : r.success >= 60 ? 'var(--warn)' : 'var(--danger)') + '"></i></span><b>' + pct(r.success) + '</b>';
      return '<tr><th scope="row"' + (r.m.note ? ' title="' + esc(r.m.note) + '"' : '') + '>' + esc(r.m.name) + (r.m.note ? ' <span class="info-i" aria-label="' + esc(r.m.note) + '">i</span>' : '') + '</th>' +
        '<td><span class="lbadge" style="--c:' + COLORS[r.m.loader] + '">' + esc(LOADER[r.m.loader].name) + '</span></td>' +
        '<td class="num"><span class="ibar"><i style="width:' + Math.max(3, Math.round(r.installs / max * 100)) + '%"></i></span>' + fmt(r.installs) + '</td>' +
        '<td class="succ">' + succ + '</td><td>' + chips(r) + '</td><td>' + spark(r.m.trend) + '</td></tr>';
    }).join('');
    $('#mods-table').innerHTML = '<table class="ins-table"><thead><tr>' + head + '</tr></thead><tbody>' + (body || '<tr><td colspan="6" class="ins-empty">No mods match these filters.</td></tr>') + '</tbody></table>';
    var mb = $('#mods-more'); mb.hidden = !(cut || (expanded && !q && total > LIMIT)); mb.textContent = cut ? 'Show all ' + total + ' mods' : 'Show top ' + LIMIT + ' only'; mb.setAttribute('aria-expanded', String(!cut));
    $('#mods-count').textContent = rs.length + ' shown \u00B7 ' + rows().hidden + ' hidden below the ' + D.minInstalls + '-install minimum';
  }

  function renderDonut() {
    var rs = rows({ anyLoader: true }), tot = {}, all = 0;
    D.loaders.forEach(function (l) { tot[l.id] = 0; });
    rs.forEach(function (r) { var n = sumInstalls([r], F.range); tot[r.m.loader] += n; all += n; });
    var R = 70, C = 2 * Math.PI * R, off = 0, segs = '', gap = 3;
    D.loaders.forEach(function (l) {
      var f = all ? tot[l.id] / all : 0, len = Math.max(0, f * C - (f > 0 ? gap : 0)), dim = F.loader !== 'all' && F.loader !== l.id;
      segs += '<circle class="seg' + (dim ? ' dim' : '') + '" r="' + R + '" cx="100" cy="100" fill="none" stroke="' + COLORS[l.id] + '" stroke-width="26" stroke-dasharray="' + len.toFixed(2) + ' ' + (C - len).toFixed(2) + '" stroke-dashoffset="' + (-off).toFixed(2) + '" transform="rotate(-90 100 100)"><title>' + esc(l.name) + ': ' + fmt(tot[l.id]) + ' (' + Math.round(f * 100) + '%)</title></circle>';
      off += f * C;
    });
    var sel = F.loader !== 'all' ? F.loader : null;
    var ctr = sel ? Math.round((all ? tot[sel] / all : 0) * 100) + '%' : fmt(all);
    var sub = sel ? LOADER[sel].name : 'installs';
    $('#donut').innerHTML = '<div class="donut"><svg viewBox="0 0 200 200" role="img" aria-label="Share of installs by original loader">' +
      '<circle r="' + R + '" cx="100" cy="100" fill="none" stroke="var(--chart-track)" stroke-width="26"/>' + segs +
      '<text x="100" y="98" text-anchor="middle" class="d-big">' + ctr + '</text><text x="100" y="118" text-anchor="middle" class="d-sub">' + sub + '</text></svg>' +
      '<ul class="legend-l">' + D.loaders.map(function (l) {
        var f = all ? tot[l.id] / all : 0, dim = F.loader !== 'all' && F.loader !== l.id;
        return '<li class="' + (dim ? 'dim' : '') + '"><i style="background:' + COLORS[l.id] + '"></i><span>' + esc(l.name) + '</span><b>' + Math.round(f * 100) + '%</b><small>' + fmt(tot[l.id]) + '</small></li>';
      }).join('') + '</ul></div>';
  }

  function renderBars() {
    var rs = rows({ anyVersion: true }), vals = D.versions.map(function (v) { return sumInstalls(rs, F.range, v); });
    var mx = Math.max.apply(null, vals.concat([1])), tot = vals.reduce(function (a, b) { return a + b; }, 0);
    var W = 420, H = 230, pb = 34, pt = 24, bw = 74, gap = (W - 3 * bw) / 4;
    var svg = '<svg viewBox="0 0 ' + W + ' ' + H + '" role="img" aria-label="Installs by Minecraft version">';
    [0, .5, 1].forEach(function (g) { var y = H - pb - g * (H - pb - pt); svg += '<line x1="10" x2="' + (W - 10) + '" y1="' + y + '" y2="' + y + '" stroke="var(--chart-grid)" stroke-dasharray="3 5"/>'; });
    D.versions.forEach(function (v, i) {
      var h = vals[i] / mx * (H - pb - pt), x = gap + i * (bw + gap), y = H - pb - h, dim = F.version !== 'all' && F.version !== v;
      svg += '<g class="bar' + (dim ? ' dim' : '') + '"><rect x="' + x + '" y="' + y + '" width="' + bw + '" height="' + Math.max(h, 2) + '" rx="8" fill="url(#bg' + i + ')" style="transform-origin:' + (x + bw / 2) + 'px ' + (H - pb) + 'px"><title>' + v + ': ' + fmt(vals[i]) + '</title></rect>' +
        '<text x="' + (x + bw / 2) + '" y="' + (y - 8) + '" text-anchor="middle" class="b-val">' + fmt(vals[i]) + '</text>' +
        '<text x="' + (x + bw / 2) + '" y="' + (H - 12) + '" text-anchor="middle" class="b-lab">' + v + '</text>' +
        '<text x="' + (x + bw / 2) + '" y="' + (H - pb - 8) + '" text-anchor="middle" class="b-pct">' + (tot ? Math.round(vals[i] / tot * 100) : 0) + '%</text></g>';
    });
    var cols = ['#ffd08a;#ff8f26', '#b6f1f7;#4aa8ff', '#d6c6ff;#8f6bff'];
    var defs = '<defs>' + cols.map(function (c, i) { var p = c.split(';'); return '<linearGradient id="bg' + i + '" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="' + p[0] + '"/><stop offset="1" stop-color="' + p[1] + '"/></linearGradient>'; }).join('') + '</defs>';
    $('#bars').innerHTML = svg.replace('>', '>' + defs) + '</svg>';
  }

  function heatColor(v) {
    // red (low) -> amber -> green (high); stronger fill in the light theme so cells stay readable
    var t = Math.max(0, Math.min(1, (v - 78) / 20)), light = document.documentElement.getAttribute('data-theme') === 'light';
    var c = t < .5 ? [255, 138 + (171 - 138) * (t / .5), 128 - (128 - 64) * (t / .5)] : [255 - (255 - 125) * ((t - .5) / .5), 171 + (219 - 171) * ((t - .5) / .5), 64 + (148 - 64) * ((t - .5) / .5)];
    if (light) c = t < .5 ? [190, 18 + (180 - 18) * (t / .5), 60] : [180 - (180 - 21) * ((t - .5) / .5), 83 + (128 - 83) * ((t - .5) / .5), 9 + (61 - 9) * ((t - .5) / .5)];
    return 'rgba(' + c.map(Math.round).join(',') + ',' + (light ? (0.28 + t * 0.42) : (0.2 + t * 0.35)).toFixed(2) + ')';
  }
  function renderHeat() {
    var save = { l: F.loader, v: F.version }; F.loader = 'all'; F.version = 'all';
    var rs = rows(); F.loader = save.l; F.version = save.v;
    var h = '<div class="heat" role="table" aria-label="Compatibility success by loader and game version"><div class="hrow hhead" role="row"><span></span>' + D.versions.map(function (v) { return '<span role="columnheader" class="' + (F.version === v ? 'sel' : '') + '">' + v + '</span>'; }).join('') + '</div>';
    D.loaders.forEach(function (l) {
      h += '<div class="hrow" role="row"><span role="rowheader" class="hl ' + (F.loader === l.id ? 'sel' : '') + '"><i style="background:' + COLORS[l.id] + '"></i>' + esc(l.name) + '</span>';
      D.versions.forEach(function (v) {
        var sw = 0, si = 0, n = 0, dev = false;
        rs.forEach(function (r) {
          if (r.m.loader !== l.id || !r.m.tested[v]) return; var t = r.m.tested[v]; n++;
          if (t.status === 'dev') dev = true;
          if (t.success != null) { var i = t.installs[F.range]; sw += t.success * i; si += i; }
        });
        var sel = (F.loader === 'all' || F.loader === l.id) && (F.version === 'all' || F.version === v);
        if (!n) h += '<span role="cell" class="hc na' + (sel ? '' : ' dim') + '" title="Not supported or not tested"><b>n/a</b></span>';
        else { var val = si ? sw / si : null; h += '<span role="cell" class="hc' + (dev ? ' dev' : '') + (sel ? '' : ' dim') + '" style="background:' + (val == null ? 'transparent' : heatColor(val)) + '" title="' + n + ' mods' + (dev ? ' (server-side, unreleased dev branch)' : '') + '"><b>' + pct(val) + '</b><small>' + n + ' mods' + (dev ? ' \u00B7 dev' : '') + '</small></span>'; }
      });
      h += '</div>';
    });
    $('#heat').innerHTML = h + '</div><div class="heat-key"><span>lower</span><i></i><span>higher</span><em><b class="hc na">n/a</b> not supported</em><em><b class="hc dev">dev</b> server-side on the unreleased NeoForge 26.x branch</em></div>';
  }

  function renderCrashes() {
    var sc = D.rangeScale[F.range], tot = 0, list = D.crashes.map(function (c) {
      var n = 0, by = c.counts.all;
      Object.keys(by).forEach(function (l) { if (F.loader !== 'all' && F.loader !== l) return; Object.keys(by[l]).forEach(function (v) { if (F.version === 'all' || F.version === v) n += by[l][v]; }); });
      n = Math.round(n * sc / 5) * 5; tot += n; return { c: c, n: n };
    }).filter(function (x) { return x.n > 0; }).sort(function (a, b) { return b.n - a.n; });
    var mx = list.length ? list[0].n : 1;
    var ST = { open: ['no', 'Open'], fixed: ['ok', 'Fixed on dev branch'], guarded: ['todo', 'Guarded'], blocked: ['blocked', 'Blocked by design'] };
    $('#crash-box').innerHTML = list.length ? '<ol class="crash-list">' + list.map(function (x, i) {
      var s = ST[x.c.status];
      return '<li><span class="rank">' + (i + 1) + '</span><div class="cbody"><div class="chead"><b>' + esc(x.c.cause) + '</b><span class="cat">' + esc(x.c.category) + '</span>' + badge(s[0], s[1]) + '</div><p>' + esc(x.c.desc) + '</p>' +
        '<div class="cbar"><i style="width:' + Math.round(x.n / mx * 100) + '%"></i></div></div><div class="cnum"><strong>' + fmt(x.n) + '</strong><small>' + (tot ? Math.round(x.n / tot * 100) : 0) + '% of reports</small></div></li>';
    }).join('') + '</ol>' : '<p class="ins-empty">No crash reports in this example for these filters.</p>';
  }

  var ICON = {
    layers: '<svg class="i" viewBox="0 0 24 24"><path d="m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z"/><path d="m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65"/><path d="m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65"/></svg>',
    activity: '<svg class="i" viewBox="0 0 24 24"><path d="M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"/></svg>',
    blocks: '<svg class="i" viewBox="0 0 24 24"><rect width="7" height="7" x="14" y="3" rx="1"/><path d="M10 21V8a1 1 0 0 0-1-1H4a1 1 0 0 0-1 1v12a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-5a1 1 0 0 0-1-1H3"/></svg>',
    check: '<svg class="i" viewBox="0 0 24 24"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/><path d="m9 12 2 2 4-4"/></svg>',
  };

  function renderBlocklist() {
    $('#bl-box').innerHTML = '<table class="ins-table block"><thead><tr><th scope="col">Mod</th><th scope="col">Match</th><th scope="col">Affected</th><th scope="col">Reason</th><th scope="col">Added</th><th scope="col">Advisory</th><th scope="col">Status</th></tr></thead><tbody>' +
      D.blocklist.map(function (b) {
        return '<tr class="' + b.status + '"><th scope="row"><span class="kind">' + esc(b.kind) + '</span>' + esc(b.mod) + '<small>' + esc(b.id) + '</small></th><td>' + esc(b.match) + '</td><td>' + esc(b.versions) + (b.hashes.length ? '<code>' + b.hashes.map(esc).join('<br>') + '</code>' : '') + '</td><td>' + esc(b.reason) + '</td><td class="nw">' + esc(b.added) + '</td><td><a href="' + esc(b.advisory.href) + '">' + esc(b.advisory.label) + '</a></td><td>' + badge(b.status === 'active' ? 'no' : 'ok', b.status === 'active' ? 'Active' : 'Lifted') + '</td></tr>';
      }).join('') + '</tbody></table>';
  }

  function summary() {
    var parts = [vname(F.version), F.loader === 'all' ? 'all loaders' : LOADER[F.loader].name, D.ranges[F.range].toLowerCase()];
    $('#ins-summary').textContent = 'Showing ' + parts.join(' \u00B7 ');
  }
  function renderAll() { summary(); renderStats(); renderTable(); renderDonut(); renderBars(); renderHeat(); renderCrashes(); }

  /* ---- controls ---- */
  var sv = $('#f-version'), sl = $('#f-loader');
  D.versions.forEach(function (v) { sv.insertAdjacentHTML('beforeend', '<option value="' + v + '">' + v + '</option>'); });
  D.loaders.forEach(function (l) { sl.insertAdjacentHTML('beforeend', '<option value="' + l.id + '">' + esc(l.name) + '</option>'); });
  sv.addEventListener('change', function () { F.version = sv.value; renderAll(); });
  sl.addEventListener('change', function () { F.loader = sl.value; renderAll(); });
  function setRange(r) { F.range = r; document.querySelectorAll('[data-range]').forEach(function (b) { b.setAttribute('aria-pressed', String(b.dataset.range === r)); }); renderAll(); }
  document.querySelectorAll('[data-range]').forEach(function (b) { b.addEventListener('click', function () { setRange(b.dataset.range); }); });
  $('#f-reset').addEventListener('click', function () { sv.value = 'all'; sl.value = 'all'; F.version = 'all'; F.loader = 'all'; $('#f-q').value = ''; query = ''; expanded = false; setRange('all'); });
  $('#mods-more').addEventListener('click', function () { expanded = !expanded; renderTable(); });
  $('#f-q').addEventListener('input', function (e) { query = e.target.value; renderTable(); });
  $('#mods-table').addEventListener('click', function (e) {
    var b = e.target.closest('[data-sort]'); if (!b) return;
    var k = b.dataset.sort; if (sort.key === k) sort.dir *= -1; else { sort.key = k; sort.dir = (k === 'name' || k === 'loader') ? 1 : -1; }
    renderTable();
  });
  $('#min-n').textContent = D.minInstalls;
  renderBlocklist();
  setRange('all');
  document.addEventListener('ks-theme', function () { renderAll(); });
  // keep the sticky banner below the real header height (the header wraps on small screens)
  function navH() { var h = document.querySelector('.nav'); if (h) document.documentElement.style.setProperty('--navh', h.offsetHeight + 'px'); var b = $('.proto-banner'); if (b) document.documentElement.style.setProperty('--banh', b.offsetHeight + 'px'); }
  navH(); window.addEventListener('resize', navH);
})();
