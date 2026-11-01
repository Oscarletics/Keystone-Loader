// Sets the icon and version information on the jpackage launcher exe (pure JS PE resource editing; no packing).
// usage: node set-resources.mjs <exe> <ico> <version e.g. 0.1.0> <display version>
import * as ResEdit from 'resedit';
import * as PE from 'pe-library';
import fs from 'node:fs';
const [exePath, icoPath, numeric, display] = process.argv.slice(2);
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
  CompanyName: 'Keystone', FileDescription: 'Keystone Installer', FileVersion: display, ProductVersion: display,
  ProductName: 'Keystone', InternalName: 'Keystone Installer', OriginalFilename: 'Keystone Installer.exe',
  LegalCopyright: 'Keystone contributors. LGPL-3.0-only', Comments: 'Installs the Keystone Minecraft mod loader. Source: https://github.com/Oscarletics/Keystone-Loader',
});
res.entries = res.entries.filter(x => x.type !== 16);
vi.outputToResourceEntries(res.entries);
res.outputResource(exe);
fs.writeFileSync(exePath, Buffer.from(exe.generate()));
console.log('resources set on ' + exePath);
