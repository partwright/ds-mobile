#!/usr/bin/env python3
"""One review page: each desktop golden beside the web reference at the same width.

The web side is shot by the lab's webshot from the pinned web half's built reference, the Core and
Console tabs, which hold the controls the widgets render; the mobile side is screenshots/, the
goldens the reference test captures. Out: .cache/ds-mobile/review/index.html under the lab.
"""

import html
import shutil
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent.parent
# The goldens' width in dp, which is CSS px on the web side.
WIDTH = 360
TABS = ("core", "console")
PORT = 8765


def lab_root() -> Path:
    for d in HERE.parents:
        if (d / "partlab.example.toml").is_file():
            return d
    sys.exit("review-page: no lab checkout above")


def main() -> int:
    lab = lab_root()
    out = lab / ".cache/ds-mobile/review"
    out.mkdir(parents=True, exist_ok=True)
    web = HERE / "vendor/design-system"
    build = out / "web-reference"
    subprocess.run(["node", str(web / "bin/ds.js"), "build", "--out", str(build)], check=True, stdout=subprocess.DEVNULL)
    shot = lab / "tools/AGENTS/skills/webshot/shot.sh"
    # Served, not opened from disk: the page links its sheets one folder up.
    serve = ["--serve", f"python3 -m http.server {PORT} --bind 127.0.0.1", "--port", str(PORT), "--cwd", str(build)]
    for tab in TABS:
        target = f"http://127.0.0.1:{PORT}/reference/index.html#/{tab}"
        subprocess.run([str(shot), target, *serve, "--width", str(WIDTH), "--full", "-o", str(out / f"web-{tab}.png")], check=True)
    mobile = sorted((HERE / "screenshots").glob("*.png"))
    for png in mobile:
        shutil.copy(png, out / f"mobile-{png.name}")
    cells = "".join(
        f'<figure><figcaption>{html.escape(caption)}</figcaption><img src="{src}" width="{WIDTH}"></figure>'
        for caption, src in [*((f"web {t}", f"web-{t}.png") for t in TABS), *((f"mobile {p.stem}", f"mobile-{p.name}") for p in mobile)]
    )
    (out / "index.html").write_text(
        f"""<!doctype html><meta charset="utf-8"><title>ds-mobile review</title>
<style>body{{margin:16px;font:13px ui-monospace,monospace;background:#888}}
main{{display:flex;gap:16px;align-items:flex-start;overflow-x:auto}}
figure{{margin:0}}img{{display:block;border:1px solid #000}}</style>
<main>{cells}</main>
"""
    )
    print(out / "index.html")
    return 0


if __name__ == "__main__":
    sys.exit(main())
