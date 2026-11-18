// One-off generator for src/insights-sample.js.
// REAL: which mods were tested, their original loader, the game versions tested, and the pass / known-gap status
//       (from docs/COMPAT.md section 7, docs/PLAYERS.md and the Project Tester QA reports).
// EXAMPLE: every install count, percentage, trend and crash count (invented, rounded, illustrative).
// Re-run: node make-insights-sample.mjs   (output is committed so the page works from file://)
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
const out = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../src/insights-sample.js');
const V = ['26.3', '1.21.1', '1.20.1'];
const rnd = (n, to) => Math.max(to, Math.round(n / to) * to);
const hash = s => [...s].reduce((a, c) => (a * 31 + c.charCodeAt(0)) >>> 0, 7);
// status: works | mostly | partial | dev (server-side on the unreleased NeoForge 26.x branch) | fails | blocked
const SUCCESS = { works: [94, 6], mostly: [82, 8], partial: [56, 10], dev: [86, 8], fails: [6, 8] };
const NOTES = {
  sodium: 'Works through its Fabric build (feature-probed); the NeoForge build is blocked.',
  jei: 'Mostly works on NeoForge 1.21.1 (probes + real-input QA). Fabric 26.3: partial. Not yet: NeoForge brewing recipes.',
  'farmers-delight': 'NeoForge 1.21.1: mostly works, known gaps in PLAYERS.md. Forge 1.20.1: does not load (85 missing Forge APIs).',
  'mouse-tweaks': 'Fails cleanly: init NPE (needs Minecraft.getInstance() during construction).',
  architectury: 'Blocked: needs NeoForge\u2019s SecureJar module system.',
  controlling: 'Blocked: accessor targets a NeoForge-patched KeyBindsScreen field.',
  comforts: 'Fails (with SpectreLib); parked.',
  ferritecore: 'NeoForge build blocked by design: use the Fabric build.',
  lithium: 'NeoForge build blocked by design: use the Fabric build.',
  'fast-ip-ping': 'Client-only mod: skipped on dedicated servers.',
};
// [id, name, original loader, { version: [status, example all-time installs] }, trend slope]
const M = [
  // Fabric (1.21.1 / 1.20.1 / 26.3 sets)
  ['sodium', 'Sodium', 'fabric', { '1.21.1': ['works', 16800] }, 2],
  ['lithium', 'Lithium', 'fabric', { '26.3': ['works', 8100], '1.21.1': ['works', 12400], '1.20.1': ['works', 5200] }, 1],
  ['ferritecore', 'FerriteCore', 'fabric', { '26.3': ['works', 6000], '1.21.1': ['works', 9800], '1.20.1': ['works', 4100] }, 0],
  ['chunky', 'Chunky', 'fabric', { '26.3': ['works', 5200], '1.21.1': ['works', 7400], '1.20.1': ['works', 3500] }, 1],
  ['clumps', 'Clumps', 'fabric', { '26.3': ['works', 3600], '1.21.1': ['works', 5100], '1.20.1': ['works', 2300] }, 0],
  ['no-chat-reports', 'No Chat Reports', 'fabric', { '26.3': ['works', 6300], '1.21.1': ['works', 8800], '1.20.1': ['works', 4000] }, 1],
  ['appleskin', 'AppleSkin', 'fabric', { '26.3': ['works', 4800], '1.21.1': ['works', 6900], '1.20.1': ['works', 3000] }, 0],
  ['fast-ip-ping', 'Fast IP Ping', 'fabric', { '26.3': ['works', 1500], '1.21.1': ['works', 2100], '1.20.1': ['works', 900] }, -1],
  ['krypton', 'Krypton', 'fabric', { '1.21.1': ['works', 3300], '1.20.1': ['works', 1700] }, 0],
  ['packet-fixer', 'Packet Fixer', 'fabric', { '1.21.1': ['works', 2600], '1.20.1': ['works', 1200] }, 0],
  ['threadtweak', 'ThreadTweak', 'fabric', { '1.21.1': ['works', 70], '1.20.1': ['works', 40] }, 0],
  ['cloth-config', 'Cloth Config', 'fabric', { '26.3': ['works', 4400] }, 1],
  ['jei', 'JEI', 'fabric', { '26.3': ['partial', 3900] }, 1],
  // NeoForge (1.21.1 docs set; 26.3 = server-side set on the unreleased dev branch)
  ['jei', 'JEI', 'neoforge', { '26.3': ['dev', 6200], '1.21.1': ['mostly', 13500] }, 2],
  ['jade', 'Jade', 'neoforge', { '1.21.1': ['works', 7800] }, 1],
  ['farmers-delight', 'Farmer\u2019s Delight', 'neoforge', { '1.21.1': ['mostly', 9600] }, 2],
  ['chunky', 'Chunky', 'neoforge', { '26.3': ['dev', 3100], '1.21.1': ['works', 5800] }, 0],
  ['clumps', 'Clumps', 'neoforge', { '26.3': ['dev', 2200], '1.21.1': ['works', 4200] }, 0],
  ['no-chat-reports', 'No Chat Reports', 'neoforge', { '26.3': ['dev', 3900], '1.21.1': ['works', 7000] }, 1],
  ['appleskin', 'AppleSkin', 'neoforge', { '26.3': ['dev', 2800], '1.21.1': ['works', 5400] }, 0],
  ['fast-ip-ping', 'Fast IP Ping', 'neoforge', { '1.21.1': ['works', 1700] }, -1],
  ['packet-fixer', 'Packet Fixer', 'neoforge', { '1.21.1': ['works', 2000] }, 0],
  ['cloth-config', 'Cloth Config', 'neoforge', { '26.3': ['dev', 3300], '1.21.1': ['works', 6100] }, 0],
  ['balm', 'Balm', 'neoforge', { '26.3': ['dev', 2500], '1.21.1': ['works', 4800] }, 0],
  ['searchables', 'Searchables', 'neoforge', { '1.21.1': ['works', 900] }, 0],
  ['waystones', 'Waystones', 'neoforge', { '26.3': ['dev', 3400], '1.21.1': ['works', 6600] }, 1],
  ['gravestone', 'Gravestone', 'neoforge', { '26.3': ['dev', 2000], '1.21.1': ['works', 3700] }, 0],
  ['iron-furnaces', 'Iron Furnaces', 'neoforge', { '1.21.1': ['works', 2900] }, 0],
  ['torchmaster', 'Torchmaster', 'neoforge', { '1.21.1': ['works', 1500] }, 0],
  ['natures-compass', 'Nature\u2019s Compass', 'neoforge', { '26.3': ['dev', 1800], '1.21.1': ['works', 3300] }, 0],
  ['netherportalfix', 'NetherPortalFix', 'neoforge', { '1.21.1': ['works', 1900] }, 0],
  ['macaws-bridges', 'Macaw\u2019s Bridges', 'neoforge', { '26.3': ['dev', 1900], '1.21.1': ['works', 3500] }, 0],
  ['macaws-doors', 'Macaw\u2019s Doors', 'neoforge', { '26.3': ['dev', 1600], '1.21.1': ['works', 3000] }, 0],
  ['macaws-windows', 'Macaw\u2019s Windows', 'neoforge', { '26.3': ['dev', 1700], '1.21.1': ['works', 3200] }, 0],
  ['mouse-tweaks', 'Mouse Tweaks', 'neoforge', { '1.21.1': ['fails', 2200] }, -1],
  ['architectury', 'Architectury', 'neoforge', { '1.21.1': ['blocked', 1400] }, -1],
  ['controlling', 'Controlling', 'neoforge', { '1.21.1': ['blocked', 900] }, -1],
  ['comforts', 'Comforts', 'neoforge', { '1.21.1': ['fails', 800] }, -1],
  ['ferritecore', 'FerriteCore', 'neoforge', { '26.3': ['blocked', 400], '1.21.1': ['blocked', 600] }, -1],
  ['lithium', 'Lithium', 'neoforge', { '26.3': ['blocked', 500], '1.21.1': ['blocked', 700] }, -1],
  ['sodium', 'Sodium', 'neoforge', { '1.21.1': ['blocked', 500] }, -1],
  // NeoForge 26.3 content + original sets (server-side, dev branch)
  ['advanced-netherite', 'Advanced Netherite', 'neoforge', { '26.3': ['dev', 2100] }, 1],
  ['biomes-o-plenty', 'Biomes O\u2019 Plenty', 'neoforge', { '26.3': ['dev', 4300] }, 1],
  ['glitchcore', 'GlitchCore', 'neoforge', { '26.3': ['dev', 2100] }, 0],
  ['serene-seasons', 'Serene Seasons', 'neoforge', { '26.3': ['dev', 2600] }, 1],
  ['terrablender', 'TerraBlender', 'neoforge', { '26.3': ['dev', 3800] }, 0],
  ['terralith', 'Terralith', 'neoforge', { '26.3': ['dev', 4100] }, 1],
  ['lithostitched', 'Lithostitched', 'neoforge', { '26.3': ['dev', 1300] }, 0],
  ['cooking-for-blockheads', 'Cooking for Blockheads', 'neoforge', { '26.3': ['dev', 1900] }, 0],
  ['corpse', 'Corpse', 'neoforge', { '26.3': ['dev', 2400] }, 1],
  ['crafting-tweaks', 'Crafting Tweaks', 'neoforge', { '26.3': ['dev', 2000] }, 0],
  ['easy-villagers', 'Easy Villagers', 'neoforge', { '26.3': ['dev', 1500] }, 0],
  ['shogi', 'Shogi', 'neoforge', { '26.3': ['dev', 90] }, 0],
  ['sophisticated-backpacks', 'Sophisticated Backpacks', 'neoforge', { '26.3': ['dev', 3600] }, 2],
  ['sophisticated-core', 'Sophisticated Core', 'neoforge', { '26.3': ['dev', 3300] }, 1],
  ['travelers-backpack', 'Traveler\u2019s Backpack', 'neoforge', { '26.3': ['dev', 3000] }, 2],
  // Forge 1.20.1
  ['chunky', 'Chunky', 'forge', { '1.20.1': ['works', 3900] }, 0],
  ['clumps', 'Clumps', 'forge', { '1.20.1': ['works', 2400] }, 0],
  ['no-chat-reports', 'No Chat Reports', 'forge', { '1.20.1': ['works', 4600] }, 0],
  ['appleskin', 'AppleSkin', 'forge', { '1.20.1': ['works', 3500] }, 0],
  ['fast-ip-ping', 'Fast IP Ping', 'forge', { '1.20.1': ['works', 800] }, -1],
  ['ferritecore', 'FerriteCore', 'forge', { '1.20.1': ['works', 5200] }, 0],
  ['packet-fixer', 'Packet Fixer', 'forge', { '1.20.1': ['works', 1500] }, 0],
  ['farmers-delight', 'Farmer\u2019s Delight', 'forge', { '1.20.1': ['fails', 1100] }, -2],
  // Keystone native example mods (tested on all three versions)
  ['glowberries', 'Glow Berries', 'keystone', { '26.3': ['works', 1800], '1.21.1': ['works', 1500], '1.20.1': ['works', 1300] }, 2],
  ['pythonberries', 'Python Berries', 'keystone', { '26.3': ['works', 900], '1.21.1': ['works', 800], '1.20.1': ['works', 700] }, 2],
];
const mods = M.map(([id, name, loader, tested, slope], k) => {
  const t = {};
  let total = 0;
  for (const [v, [status, all]] of Object.entries(tested)) {
    const small = all < 500;
    const e = { status, installs: { all: rnd(all, small ? 10 : 100), d30: rnd(all * .34, small ? 10 : 100), d7: rnd(all * .09, small ? 10 : 50) } };
    if (status === 'blocked') e.success = null;
    else { const [b, s] = SUCCESS[status]; e.success = b + (hash(id + loader + v) % s); }
    t[v] = e; total += all;
  }
  const trend = Array.from({ length: 12 }, (_, w) => rnd(Math.max(20, total * .03 * (1 + slope * 0.05 * (w - 6)) * (1 + .07 * Math.sin(w * 1.3 + k))), 10));
  const o = { id: id + '@' + loader, name, loader, tested: t, trend };
  const n = NOTES[id]; if (n) o.note = n;
  return o;
});
// Real issues met while testing, as example crash causes. Counts are invented. status: where each stands today.
const C = [
  ['missing-api', 'Missing NeoForge / Forge API stub', 'Compatibility', 'A converted mod calls an API Keystone doesn\u2019t implement yet, e.g. a NeoForge ModelProperty constructor or ItemStack.update(\u2026) on 26.x, or 85 missing Forge APIs for Forge Farmer\u2019s Delight.', 'open', { neoforge: { '26.3': 90, '1.21.1': 40 }, forge: { '1.20.1': 55 }, fabric: { '26.3': 15 } }],
  ['onload', 'Block-entity onLoad not called', 'Lifecycle', 'A NeoForge mod\u2019s onLoad hook never ran for block entities loaded from disk, so backpacks and similar blocks broke after a restart.', 'fixed', { neoforge: { '26.3': 60, '1.21.1': 30 } }],
  ['hopper', 'Hopper \u2194 modded item-handler exception', 'Containers', 'A mod\u2019s item handler threw during a hopper transfer. Keystone now skips that transfer and logs it once per position.', 'guarded', { neoforge: { '26.3': 45, '1.21.1': 25 } }],
  ['serializer', 'Unregistered entity-data serializer', 'Registries', 'A mod\u2019s custom EntityDataSerializer wasn\u2019t registered, so its entity (Corpse) couldn\u2019t spawn on 26.x.', 'fixed', { neoforge: { '26.3': 25 } }],
  ['shape-cache', 'Block-state shape cache not initialised', 'Registries', 'A block\u2019s states had no shape cache, so placing it crashed with an NPE and could make a world unloadable (Serene Seasons\u2019 season sensor on 26.x).', 'fixed', { neoforge: { '26.3': 20 } }],
  ['tooltip', 'Custom tooltip rendering crash', 'Rendering', 'Hovering a JEI ingredient or cooking-pot entry crashed the client on NeoForge 1.21.1.', 'fixed', { neoforge: { '1.21.1': 30 } }],
  ['init-order', 'Mod init runs too early', 'Lifecycle', 'A mod\u2019s initialiser assumed the game was already up (Mouse Tweaks calling Minecraft.getInstance(); JEI on Fabric 26.3 before recipe serializers existed).', 'open', { neoforge: { '1.21.1': 20 }, fabric: { '26.3': 20 } }],
  ['loader-internals', 'Needs unsupported loader internals', 'Compatibility', 'A mod depends on loader internals Keystone doesn\u2019t provide (Architectury\u2019s SecureJar modules, a patched KeyBindsScreen field). These mods are blocked with a message.', 'blocked', { neoforge: { '1.21.1': 35 } }],
  ['cache-race', 'Conversion-cache race', 'Cache', 'Several servers converting mods at once into a shared cache corrupted an entry. Fixed by atomic writes and recovery of incomplete entries.', 'fixed', { neoforge: { '26.3': 15 } }],
];
const crashes = C.map(([id, cause, category, desc, status, byLoader]) => ({ id, cause, category, desc, status, counts: { all: byLoader } }));
const data = {
  prototype: true,
  note: 'EXAMPLE DATA ONLY. Telemetry does not exist yet. The mods, loaders, game versions and pass/known-gap statuses come from the project\u2019s compatibility docs and QA reports; every install count, percentage, trend and crash count is invented.',
  sources: ['docs/COMPAT.md section 7', 'docs/PLAYERS.md known caveats', 'Project Tester QA reports (JEI + Farmer\u2019s Delight on 1.21.1; NeoForge 26.3 server sets on the unreleased dev branch)'],
  windowWeeks: 12,
  minInstalls: 100,
  rangeScale: { d7: 0.1, d30: 0.34, all: 1 },
  versions: V,
  loaders: [{ id: 'fabric', name: 'Fabric' }, { id: 'neoforge', name: 'NeoForge' }, { id: 'forge', name: 'Forge' }, { id: 'keystone', name: 'Keystone (native)' }],
  statuses: {
    works: 'Works', mostly: 'Mostly works', partial: 'Partial', dev: 'Server-side, dev branch', fails: 'Fails', blocked: 'Blocked by design',
  },
  ranges: { d7: 'Last 7 days', d30: 'Last 30 days', all: 'All time (12 weeks)' },
  mods, crashes,
  blocklist: [
    { id: 'EX-0001', mod: 'Example Trojan Mod (fictional)', kind: 'Illustration', match: 'jar hash', versions: '1.21.1', hashes: ['sha256:0000\u2026e1e4 (example, not a real hash)'], reason: 'Fictional example: a mod that steals launcher session tokens.', added: '2026-01-15 (example)', advisory: { label: 'Example advisory', href: 'roadmap.html#telemetry' }, status: 'active' },
    { id: 'EX-0002', mod: 'Historical illustration: Fractureiser-style worm', kind: 'Historical illustration', match: 'jar hash + mod id', versions: 'various (illustration)', hashes: ['sha256:0000\u2026f7a3 (example, not a real hash)'], reason: 'Illustrates the 2023 Fractureiser incident, where malware spread through trojanised Minecraft mods. Not a Keystone advisory.', added: '2023-06 (incident date, illustration)', advisory: { label: 'About the blocklist plan', href: 'roadmap.html#telemetry' }, status: 'active' },
    { id: 'EX-0003', mod: 'Example False-Positive Mod (fictional)', kind: 'Illustration', match: 'mod id + version range', versions: '>=2.0 <2.3', hashes: [], reason: 'Fictional example: a clean build matched an entry by mistake. The entry was lifted; users can also override with a warning.', added: '2026-02-03 (example)', advisory: { label: 'Example advisory', href: 'roadmap.html#telemetry' }, status: 'lifted' },
  ],
};
fs.mkdirSync(path.dirname(out), { recursive: true });
const rows = a => '[\n' + a.map(x => '    ' + JSON.stringify(x)).join(',\n') + '\n  ]';
const body = JSON.stringify({ ...data, mods: '@@M', crashes: '@@C', blocklist: '@@B' }, null, 2)
  .replace('"@@M"', rows(mods)).replace('"@@C"', rows(crashes)).replace('"@@B"', rows(data.blocklist));
fs.writeFileSync(out, `/* Keystone Insights: EXAMPLE DATA ONLY (telemetry doesn't exist yet).\n * Single data source for insights.html. To use a real API later, replace this file with a script that sets\n * window.KS_INSIGHTS to the same shape (see assets/js/insights.js), or fetch() it from a server.\n * Real: the mod list, original loaders, tested versions and statuses. Invented: all counts and percentages.\n * Generated by tools/make-insights-sample.mjs. */\nwindow.KS_INSIGHTS = ${body};\n`);
console.log('wrote', mods.length, 'mod entries,', new Set(mods.map(m => m.name)).size, 'distinct names;', fs.statSync(out).size, 'bytes');
