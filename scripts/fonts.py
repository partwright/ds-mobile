#!/usr/bin/env python3
"""The web half's variable woff2 faces as static TTF cuts for Compose resources, latin and cyrillic merged.

Compose resources take ttf or otf, and a variable face's weight axis is not honoured alike on
Android and desktop: static cuts at the weights the themes use render the same on both.
Run with uv: `uv run --with 'fonttools[woff]' scripts/fonts.py [WEB_FONTS_DIR]`.
"""

import sys
import tempfile
from pathlib import Path

from fontTools.merge import Merger
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

HERE = Path(__file__).resolve().parent.parent
OUT = HERE / "ds/src/commonMain/composeResources/font"
STEMS = ("Inter", "JetBrainsMono")
SUBSETS = ("latin", "cyrillic")
# The themes' weights: text, label, strong, and the code keyword's bold.
UPRIGHT = (400, 500, 600, 700)
# Only comments set italic, at the text weight.
ITALIC = (400,)


def cut(source: Path, stem: str, italic: bool, weight: int, scratch: Path) -> Path:
    suffix = "-italic" if italic else ""
    parts = []
    for subset in SUBSETS:
        font = TTFont(source / f"{stem}-{subset}-wght{suffix}.woff2")
        static = instantiateVariableFont(font, {"wght": weight})
        static.flavor = None
        part = scratch / f"{stem}-{subset}-{weight}{suffix}.ttf"
        static.save(part)
        parts.append(str(part))
    merged = Merger().merge(parts)
    out = OUT / f"{stem.lower()}_{weight}{'_italic' if italic else ''}.ttf"
    merged.save(out)
    return out


def main() -> int:
    source = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE / "vendor/design-system/src/fonts"
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        for stem in STEMS:
            for italic, weights in ((False, UPRIGHT), (True, ITALIC)):
                for weight in weights:
                    print(cut(source, stem, italic, weight, Path(tmp)).relative_to(HERE))
    return 0


if __name__ == "__main__":
    sys.exit(main())
