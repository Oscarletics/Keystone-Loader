# Keystone Loader site (proof of concept)

A static site: plain HTML, CSS and a little JS. Open `index.html` from a folder; it works offline (relative paths, bundled fonts, no CDNs).

- `*.html`, `docs/*.html`, `assets/` — the built site (committed so it can be opened as-is).
- `assets/brand/` — official symbol and wordmark (SVG), favicons and the Open Graph image. The wordmark uses Inter Bold converted to paths (SIL OFL).
- `tools/` — the generator. `cd tools && npm install && node build.mjs` re-renders the pages and the docs from `../README.md` and `../docs/*.md`.
- Fonts (Inter, Space Grotesk, JetBrains Mono) are bundled under the SIL OFL, see `assets/fonts/OFL.txt`. Icons are from Lucide (ISC).
