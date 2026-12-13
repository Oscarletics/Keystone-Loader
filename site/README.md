# Keystone website

A static site: plain HTML, CSS and a little JavaScript. All page-to-page and asset links are relative, so the folder can be served from `https://oscarletics.github.io/keystone/` (a `/keystone/` folder in the `Oscarletics/oscarletics.github.io` user site) or opened from disk.

- `*.html`, `docs/*.html`, `assets/` — the built site (committed so it can be opened as-is).
- `assets/brand/` — official symbol and wordmark (SVG), favicons and the Open Graph image. The wordmark uses Inter Bold converted to paths (SIL OFL).
- `assets/css/site.css` — one stylesheet with a dark theme (default) and a light theme (`html[data-theme="light"]`); the roadmap stage colours are the `.s-released`, `.s-next`, `.s-testing`, `.s-planned` and `.s-later` classes.
- `tools/pages-roadmap.mjs` — the roadmap content: one entry per feature, grouped by release stage (edit the `STAGES` list). The home page summary reads the same list.
- `tools/` — the generator. `cd tools && npm install && node build.mjs` re-renders the pages and the docs from `../README.md` and `../docs/*.md` on this branch.
- Fonts (Inter, Space Grotesk, JetBrains Mono) are bundled under the SIL OFL, see `assets/fonts/OFL.txt`. Icons are from Lucide (ISC).

Content is written to match the `batch/api-expansion` branch: the released v0.1.0-alpha.1, native 26.1–26.3 support from `main`, and the **unreleased** API update (Stages 1–6), which the docs pages and the roadmap clearly label as not released. When the API update ships, drop the "Preview docs" banner in `tools/docs.mjs`, set `SRC_REF` in `tools/lib.mjs` back to `main`, and move the roadmap cards in `tools/pages-roadmap.mjs` from "In testing" to "Released". Download links point at the real [v0.1.0-alpha.1](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.1) assets. Open Graph and canonical URLs assume the public host `https://oscarletics.github.io/keystone/`.

This folder is the source for the public site. Publishing is done by copying the built files (`*.html`, `docs/`, `assets/`; not `tools/`, `src/` or this README) into `/keystone/` on `Oscarletics/oscarletics.github.io`. A GitHub Actions workflow is not used.
