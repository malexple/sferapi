#!/usr/bin/env python3
# Writes benchmark-data/procedural/ar2-noise.bin: stationary noisy AR(2) process.
# x[n] = 128 + 1.6*(x[n-1]-128) - 0.8*(x[n-2]-128) + e, e uniform in {-3..3}, clamped to bytes.
# Updates benchmark-data/manifest.csv when it exists.
import hashlib
import random
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "benchmark-data"
SEED = 20261218
LENGTH = 262_144


def generate():
    rng = random.Random(SEED)
    previous = previous2 = 128
    data = bytearray()
    for _ in range(LENGTH):
        value = 128 + 1.6 * (previous - 128) - 0.8 * (previous2 - 128)
        current = max(0, min(255, int(round(value)) + rng.randrange(-3, 4)))
        data.append(current)
        previous2, previous = previous, current
    return bytes(data)


def main():
    target = OUT / "procedural" / "ar2-noise.bin"
    target.parent.mkdir(parents=True, exist_ok=True)
    data = generate()
    target.write_bytes(data)
    digest = hashlib.sha256(data).hexdigest()
    print("wrote", target, len(data), digest)

    manifest = OUT / "manifest.csv"
    if manifest.exists():
        lines = manifest.read_text(encoding="utf-8").splitlines()
        header, rows = lines[0], [line for line in lines[1:] if line]
        path = "procedural/ar2-noise.bin"
        keys = (path + ",", '"' + path + '",')
        rows = [line for line in rows if not line.startswith(keys)]
        rows.append('"%s","procedural",%d,"%s"' % (path, len(data), digest))
        rows.sort(key=lambda line: line.split(",", 1)[0].strip('"'))
        manifest.write_text("\n".join([header] + rows) + "\n", encoding="utf-8")
        print("updated", manifest)


if __name__ == "__main__":
    main()
