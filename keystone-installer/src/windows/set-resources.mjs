// Sets the icon, version information and manifest on the launcher exe (pure JS PE resource editing; no packing).
// usage: node set-resources.mjs <exe> <ico> <version e.g. 0.1.0> <display version> [manifest]
import * as ResEdit from 'resedit';
import * as PE from 'pe-library';
import fs from 'node:fs';
const [exePath, icoPath, numeric, display, manifestPath] = process.argv.slice(2);
const exe = PE.NtExecutable.from(fs.readFileSync(exePath));
const res = PE.NtExecutableResource.from(exe);
const ico = ResEdit.Data.IconFile.from(fs.readFileSync(icoPath));
// replace all existing icon groups with ours (id 1)
for (const e of ResEdit.Resource.IconGroupEntry.fromEntries(res.entries))
  res.entries = res.entries.filter(x => !(x.type === 14 && x.id === e.id));
ResEdit.Resource.IconGroupEntry.replaceIconsForResource(res.entries, 1, 1033, ico.icons.map(i => i.data));
const [a, b, c] = numeric.split('.').map(Number);
const vi = ResEdit.Resource.VersionInfo.createEmpty();
vi.lang = 1033;
vi.setFileVersion(a, b, c, 0, 1033);
vi.setProductVersion(a, b, c, 0, 1033);
vi.setStringValues({ lang: 1033, codepage: 1200 }, {
  CompanyName: 'Keystone Project', FileDescription: 'Keystone Installer', FileVersion: display, ProductVersion: display,
  ProductName: 'Keystone', InternalName: 'Keystone Installer', OriginalFilename: "Keystone-Installer.exe",
  LegalCopyright: 'Keystone contributors. LGPL-3.0-only', Comments: 'Native installer for the Keystone Minecraft mod loader (no Java needed). Source: https://github.com/Oscarletics/Keystone-Loader',
});
res.entries = res.entries.filter(x => x.type !== 16);
vi.outputToResourceEntries(res.entries);
if (manifestPath) {
  res.entries = res.entries.filter(x => x.type !== 24);
  res.entries.push({ type: 24, id: 1, lang: 1033, codepage: 0, bin: fs.readFileSync(manifestPath) });
}
res.outputResource(exe);
const out = Buffer.from(exe.generate());
// standard PE checksum (16-bit one's-complement sum of the file, checksum field skipped, plus the file length)
const sumAt = out.readUInt32LE(0x3c) + 4 + 20 + 64;
let sum = 0;
for (let i = 0; i < out.length; i += 2) {
  if (i === sumAt || i === sumAt + 2) continue;
  sum += i + 1 < out.length ? out.readUInt16LE(i) : out[i];
  sum = (sum & 0xffff) + (sum >>> 16);
}
out.writeUInt32LE(((sum & 0xffff) + (sum >>> 16) + out.length) >>> 0, sumAt);
fs.writeFileSync(exePath, out);
console.log('resources set on ' + exePath);
