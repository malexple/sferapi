#!/usr/bin/env python3
"""Exports the real scikit-image photographs as lossless 24-bit BMP files."""
import csv
import hashlib
from pathlib import Path

from PIL import Image
from skimage import data

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "real-image-data"


def main():
    OUT.mkdir(exist_ok=True)
    items = (("astronaut", data.astronaut()), ("coffee", data.coffee()), ("camera", data.camera()))
    rows = []
    for name, array in items:
        image = Image.fromarray(array)
        if image.mode != "RGB":
            image = image.convert("RGB")
        target = OUT / (name + ".bmp")
        image.save(target)
        raw = target.read_bytes()
        rows.append((target.name, len(raw), hashlib.sha256(raw).hexdigest()))
        print(name, image.size, len(raw), rows[-1][2])
    with (OUT / "manifest.csv").open("w", newline="", encoding="utf-8") as output:
        writer = csv.writer(output, lineterminator="\n")
        writer.writerow(("path", "bytes", "sha256"))
        writer.writerows(rows)


if __name__ == "__main__":
    main()
