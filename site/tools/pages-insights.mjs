import { layout, icon, pageHead, head } from './lib.mjs';

export function insights() {
  const sec = (id, kicker, title, sub, inner, alt = '', ice = false) => `<section class="s ${alt}" id="${id}"><div class="wrap">${head(kicker, title, sub, false, ice)}${inner}</div></section>`;
  const body = `${pageHead('Insights', 'Keystone <span class="grad">Insights</span>', 'A prototype of the planned public dashboard: popular mods, preferred original loaders, game versions and compatibility, common crash causes and the mod blocklist. Aggregates only, never per-player data.')}
<div class="proto-banner" role="note"><span class="pb-tag">Prototype</span><strong>Prototype \u2014 example data, not real telemetry</strong><span class="pb-more">Telemetry doesn\u2019t exist yet. The mods, loaders, versions and statuses mirror our real test results; every number is invented.</span></div>
<noscript><div class="wrap"><p class="ins-empty">This dashboard needs JavaScript to draw its charts. Without it, nothing is shown.</p></div></noscript>
<div id="ins-app">
<div class="filters" role="group" aria-label="Dashboard filters"><div class="wrap fl">
  <label>Minecraft version<select id="f-version"><option value="all">All versions</option></select></label>
  <label>Original loader<select id="f-loader"><option value="all">All loaders</option></select></label>
  <div class="rng" role="group" aria-label="Time range"><span class="rng-l">Time range</span><div><button type="button" data-range="d7" aria-pressed="false">7d</button><button type="button" data-range="d30" aria-pressed="false">30d</button><button type="button" data-range="all" aria-pressed="true">All</button></div></div>
  <button class="reset" type="button" id="f-reset">Reset</button>
  <p id="ins-summary" aria-live="polite"></p>
</div></div>

${sec('overview', 'Overview', 'The <span class="grad">big picture</span>', 'Headline numbers for the current filters. Every figure on this page is an <b>example</b>.', '<div class="stats" id="stats"></div>')}
${sec('mods', 'Popular mods', 'Mods people <span class="grad-ice">run on Keystone</span>', 'Sortable and filterable. The mod list is the set we have actually tested, with each mod\u2019s real original loader, the versions it was tested on and its documented status. Only installs, success rates and trends are example numbers.', `<div class="tbar"><label class="search-l">${icon('search')}<input id="f-q" type="search" placeholder="Filter mods\u2026" aria-label="Filter mods by name or loader" autocomplete="off"></label><span id="mods-count" class="muted-s"></span></div><div class="table-wrap ins-wrap" id="mods-table"></div><button type="button" class="reset more-btn" id="mods-more" hidden></button><p class="legend-s"><span class="status ok">Works</span><span class="status mostly">Mostly works</span><span class="status warn">Partial</span><span class="status dev">Server-side, dev branch</span><span class="status no">Fails</span><span class="status blocked">Blocked by design</span> <em>The coloured version chips show each tested version\u2019s status.</em></p>`, 'alt', true)}
<section class="s" id="loaders"><div class="wrap"><div class="two-col">
  <div>${head('Preferred loaders', 'Original <span class="grad">loaders</span>', 'Share of installs by the loader a mod was originally built for (Fabric, NeoForge, Forge) and native Keystone mods.')}<div class="chart-card" id="donut"><em class="ex">Example</em></div></div>
  <div>${head('Minecraft versions', 'Game <span class="grad-ice">versions</span>', 'Installs by Minecraft version.', false, true)}<div class="chart-card bars" id="bars"><em class="ex">Example</em></div></div>
</div></div></section>
${sec('heatmap', 'Compatibility', 'Success rates by <span class="grad">loader and version</span>', 'Average compatibility success, weighted by installs. Hatched cells are combinations Keystone doesn\u2019t support. NeoForge on 26.3 exists only as server-side work on an unreleased dev branch.', '<div class="chart-card" id="heat"><em class="ex">Example</em></div>', 'alt')}
${sec('crashes', 'Common crash causes', 'What <span class="grad-ice">goes wrong</span> most', 'Ranked by example report counts. The causes are real issues we hit while testing, and each shows where it stands today.', '<div class="chart-card" id="crash-box"><em class="ex">Example</em></div>', '', true)}
${sec('blocklist', 'Mod blocklist', 'The public <span class="grad">blocklist</span>', 'A signed list that can disable malicious or compromised mods, inspired by the 2023 Fractureiser incident. Entries match a jar hash, or a mod id plus a version range, and are lifted when a false positive is found. <b>All entries here are fictional or historical illustrations.</b>', '<div class="table-wrap ins-wrap" id="bl-box"></div>', 'alt')}
${sec('privacy', 'Privacy', 'Anonymous, <span class="grad">opt-in</span>, off by default', 'How the real dashboard is planned to work.', `<div class="cards">
  <article class="card"><div class="ico">${icon('lock')}</div><h3>Opt-in, off by default</h3><p>Telemetry is off by default. The first launch explains what would be sent and nothing uploads unless you opt in. You can switch it on or off at any time.</p></article>
  <article class="card"><div class="ico ice">${icon('shield')}</div><h3>Aggregates only</h3><p>No usernames, UUIDs, IPs, world names, file paths or chat. Only aggregate counts are kept, never per-player records.</p></article>
  <article class="card"><div class="ico ok">${icon('chart')}</div><h3>Minimum install threshold</h3><p>Mods with fewer than <b id="min-n">100</b> installs are hidden, so rare setups can\u2019t identify anyone. This prototype applies that rule to the example data (see the hidden count above).</p></article>
</div><p class="note-p" style="margin-top:28px">Read the full plan in the <a href="roadmap.html#telemetry">roadmap\u2019s telemetry section</a> and about the <a href="roadmap.html#dashboard">public dashboard</a>.</p>`)}
</div>
<script src="src/insights-sample.js"></script>
<script src="assets/js/insights.js" defer></script>`;
  return layout({ title: 'Insights (prototype) · Keystone Loader', desc: 'Prototype of the planned public Keystone Insights dashboard. Example data only: no real telemetry exists yet.', active: 'insights', body });
}
