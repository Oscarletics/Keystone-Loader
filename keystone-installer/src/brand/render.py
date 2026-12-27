#!/usr/bin/env python3
"""Regenerate the installer icon and logo from the Keystone symbol SVG.

Needs rsvg-convert (Debian package librsvg2-bin). From the repo root:

    python3 keystone-installer/src/brand/render.py

Writes:
  keystone-installer/src/windows/keystone.ico
      PNG-compressed icon, sizes 16, 20, 24, 32, 48, 64, 128, 256
  keystone-installer/src/main/resources/keystone-install/logo.png
      256px light-stone mark, used by the Java installer and the dark theme
  keystone-installer/src/brand/keystone-symbol-dark-256.png
      256px dark-stone mark, embedded by the native window for the light theme

The light-stone symbol is the one drawn on dark taskbars and dark headers.
The dark-stone symbol is the header mark on a light background.
The wordmarks are kept beside them as source art.
"""

import struct
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
SYMBOL = HERE / "keystone-symbol.svg"
DARK_SYMBOL = HERE / "keystone-symbol-dark.svg"
ICO = ROOT / "src" / "windows" / "keystone.ico"
LOGO = ROOT / "src" / "main" / "resources" / "keystone-install" / "logo.png"
DARK_LOGO = HERE / "keystone-symbol-dark-256.png"
SIZES = (16, 20, 24, 32, 48, 64, 128, 256)


def render(svg: Path, size: int, dest: Path) -> None:
    subprocess.run(
        ["rsvg-convert", "-w", str(size), "-h", str(size), "-o", str(dest), str(svg)],
        check=True,
    )


def pack_ico(pngs: list[tuple[int, bytes]]) -> bytes:
    # Vista-style ICO: each image is a PNG. Width/height 256 is stored as 0.
    header = struct.pack("<HHH", 0, 1, len(pngs))
    offset = 6 + 16 * len(pngs)
    entries = bytearray()
    blobs = bytearray()
    for size, data in pngs:
        dim = 0 if size >= 256 else size
        entries += struct.pack("<BBBBHHII", dim, dim, 0, 0, 1, 32, len(data), offset)
        offset += len(data)
        blobs += data
    return header + entries + blobs


def main() -> int:
    if not SYMBOL.is_file() or not DARK_SYMBOL.is_file():
        print(f"missing {SYMBOL} or {DARK_SYMBOL}", file=sys.stderr)
        return 1
    pngs: list[tuple[int, bytes]] = []
    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        for size in SIZES:
            out = tmp_path / f"{size}.png"
            render(SYMBOL, size, out)
            pngs.append((size, out.read_bytes()))
        logo_tmp = tmp_path / "logo.png"
        render(SYMBOL, 256, logo_tmp)
        LOGO.parent.mkdir(parents=True, exist_ok=True)
        LOGO.write_bytes(logo_tmp.read_bytes())
        render(DARK_SYMBOL, 256, DARK_LOGO)
    ICO.parent.mkdir(parents=True, exist_ok=True)
    ICO.write_bytes(pack_ico(pngs))
    print(
        f"wrote {ICO} ({ICO.stat().st_size} bytes), {LOGO} ({LOGO.stat().st_size} bytes)"
        f" and {DARK_LOGO} ({DARK_LOGO.stat().st_size} bytes)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
