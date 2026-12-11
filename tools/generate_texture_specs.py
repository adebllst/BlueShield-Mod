#!/usr/bin/env python3
"""Regenerate the editable pixel-art specs for Blue Shield's textures.

The specs under tools/textures/ are the source of truth for the PNGs shipped in
src/main/resources. This script rebuilds them from a vanilla 1.20.1 client jar by
cropping the vanilla sprites and remapping their red palette to blue.

Usage:
    python3 tools/generate_texture_specs.py --client-jar ~/.minecraft/versions/1.20.1/1.20.1.jar
    python3 tools/generate_texture_specs.py --client-jar ... --out tools/textures

Requires Pillow. The resulting JSON files use the grid format of the
deterministic-pixel-art tool:
    {"version": 1, "kind": "grid", "palette": {".": null, "a": "2166FF", ...},
     "rows": [".........", "..bb.bb..", ...]}
"""

from __future__ import annotations

import argparse
import json
import zipfile
from io import BytesIO
from pathlib import Path

from PIL import Image

# 1.20.1 assets/minecraft/textures/gui/icons.png layout (9x9 sprites).
HEART_CROPS = {
    "blue_heart": (52, 0),
    "blue_heart_half": (61, 0),
    "blue_heart_background": (16, 0),
}

# Vanilla red palette -> blue palette.
HEART_COLORS = {
    (255, 19, 19, 255): "2166FF",   # main red -> main blue
    (187, 19, 19, 255): "1A44C8",   # shadow
    (255, 200, 200, 255): "C2DAFF", # highlight
    (0, 0, 0, 255): "000000",       # container outline
    (40, 40, 40, 255): "1B2547",    # container fill
}

# 1.20.1 assets/minecraft/textures/mob_effect/<vanilla>.png (18x18).
EFFECT_SOURCES = {
    "shield_regeneration": "regeneration",
    "shield_boost": "health_boost",
}

EFFECT_COLORS = {
    (255, 6, 6, 255): "2166FF",
    (198, 34, 59, 255): "3E58D8",
    (161, 14, 10, 255): "1A44C8",
    (108, 16, 12, 255): "122E92",
    (59, 4, 2, 255): "091436",
    (255, 129, 129, 255): "C2DAFF",
}


def read_png(jar: zipfile.ZipFile, path: str) -> Image.Image:
    return Image.open(BytesIO(jar.read(path))).convert("RGBA")


def to_spec(image: Image.Image, mapping: dict[tuple[int, int, int, int], str], name: str) -> dict:
    used: list[tuple[int, int, int, int]] = []
    for y in range(image.height):
        for x in range(image.width):
            pixel = image.getpixel((x, y))
            if pixel[3] == 0:
                continue
            if pixel not in mapping:
                raise SystemExit(f"{name}: unmapped color {pixel} at ({x}, {y})")
            if pixel not in used:
                used.append(pixel)

    used.sort(key=lambda color: mapping[color])
    symbols = {color: "abcdefgh"[i] for i, color in enumerate(used)}

    palette: dict[str, str | None] = {".": None}
    for color in used:
        palette[symbols[color]] = mapping[color]

    rows = []
    for y in range(image.height):
        row = ""
        for x in range(image.width):
            pixel = image.getpixel((x, y))
            row += "." if pixel[3] == 0 else symbols[pixel]
        rows.append(row)

    return {"version": 1, "kind": "grid", "palette": palette, "rows": rows}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--client-jar", required=True, help="vanilla 1.20.1 client.jar")
    parser.add_argument("--out", default="tools/textures", help="output directory for JSON specs")
    args = parser.parse_args()

    out_dir = Path(args.out)
    out_dir.mkdir(parents=True, exist_ok=True)

    with zipfile.ZipFile(args.client_jar) as jar:
        icons = read_png(jar, "assets/minecraft/textures/gui/icons.png")
        for name, (x, y) in HEART_CROPS.items():
            spec = to_spec(icons.crop((x, y, x + 9, y + 9)), HEART_COLORS, name)
            (out_dir / f"{name}.json").write_text(
                json.dumps(spec, indent=2) + "\n", encoding="utf-8"
            )
            print(f"wrote {out_dir / (name + '.json')} ({len(spec['rows'])}x{len(spec['rows'][0])})")

        for name, source in EFFECT_SOURCES.items():
            image = read_png(jar, f"assets/minecraft/textures/mob_effect/{source}.png")
            spec = to_spec(image, EFFECT_COLORS, name)
            (out_dir / f"{name}.json").write_text(
                json.dumps(spec, indent=2) + "\n", encoding="utf-8"
            )
            print(f"wrote {out_dir / (name + '.json')} ({len(spec['rows'])}x{len(spec['rows'][0])})")


if __name__ == "__main__":
    main()
