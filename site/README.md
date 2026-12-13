# Keystone website

A static site: plain HTML, CSS and a little JavaScript. All page-to-page and asset links are relative, so the folder can be served from `https://oscarletics.github.io/keystone/` (a `/keystone/` folder in the `Oscarletics/oscarletics.github.io` user site) or opened from disk.

- `*.html`, `docs/*.html`, `assets/` — the built site (committed so it can be opened as-is).
- `assets/brand/` — official symbol and wordmark (SVG), favicons and the Open Graph image. The wordmark uses Inter Bold converted to paths (SIL OFL).
- `tools/` — the generator. `cd tools && npm install && node build.mjs` re-renders the pages and the docs from `../README.md` and `../docs/*.md` on this branch.
- Fonts (Inter, Space Grotesk, JetBrains Mono) are bundled under the SIL OFL, see `assets/fonts/OFL.txt`. Icons are from Lucide (ISC).

Content is written to match Keystone `main` (v0.1.0-alpha.1, with native 26.1–26.3 support documented on `main`). Download links point at the real [v0.1.0-alpha.1](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.1) assets. Open Graph and canonical URLs assume the public host `https://oscarletics.github.io/keystone/`.

This folder is the source for the public site. Publishing is done by copying the built files (not `tools/` or `src/`) into `/keystone/` on `Oscarletics/oscarletics.github.io`. A GitHub Actions workflow is not used.
