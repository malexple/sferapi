#!/usr/bin/env python3
"""Regenerate SferaPi's deterministic benchmark corpus.

Requires Python 3 and Pillow. FFmpeg is optional and is used only for MP4/FFV1.
The generated corpus itself is included in the source distribution, so these
dependencies are not needed to run the Java benchmarks.
"""

from __future__ import annotations

import hashlib
import json
import math
import random
import shutil
import sqlite3
import subprocess
import urllib.request
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "benchmark-data"
SEED = 20261215
RNG = random.Random(SEED)
GUTENBERG = "https://www.gutenberg.org/cache/epub/1342/pg1342.txt"


def write(path: str, data: bytes) -> None:
    target = OUT / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_bytes(data)


def generate_text() -> None:
    try:
        with urllib.request.urlopen(GUTENBERG, timeout=30) as response:
            prose = response.read()
        write("text/natural-en.txt", prose)
    except Exception:
        fallback = ROOT / "benchmark-data" / "text" / "natural-en.txt"
        if not fallback.exists():
            raise

    source_parts = []
    for pattern in ("*.java", "*.gradle"):
        for path in sorted(ROOT.rglob(pattern)):
            if "build" not in path.parts and ".gradle" not in path.parts:
                source_parts.append(f"\n\n/* ===== {path.relative_to(ROOT)} ===== */\n".encode())
                source_parts.append(path.read_bytes())
    source_parts.append((ROOT / "README.md").read_bytes())
    write("text/source-code.txt", b"".join(source_parts))

    sentences = [
        "Сфера задаёт общую карту, а маршрут выбирает последовательность вершин.",
        "Передатчик и приёмник обязаны изменять адаптивную модель одинаково.",
        "Полный размер включает параметры, служебные поля и поправки.",
        "Случайный шум служит контрольным примером, а не источником выигрыша.",
        "Для радиоканала важны задержка, устойчивость и стоимость восстановления.",
        "Каждая новая гипотеза проверяется на одном и том же наборе файлов.",
        "Короткая запись возможна там, где данные следуют известной закономерности.",
        "Изображение помогает исследовать карту, но не доказывает эффективность сжатия.",
        "Телеметрия содержит повторяющиеся ключи и медленно меняющиеся значения.",
        "Алгоритм обязан сохранять запасной режим для неподходящих данных.",
        "Сжатие без потерь проверяется побайтовым сравнением после распаковки.",
        "Число пи порождает начальную геометрию и не заменяет описание выбора.",
    ]
    lines = []
    for index in range(5200):
        first = sentences[RNG.randrange(len(sentences))]
        second = sentences[RNG.randrange(len(sentences))]
        lines.append(f"{index:05d}. {first} Наблюдение {RNG.randrange(100000):05d}. {second}\n")
    write("text/russian-synthetic.txt", "".join(lines).encode("utf-8"))


def generate_structured() -> None:
    events = []
    for index in range(4200):
        event = {
            "seq": index,
            "time_ms": 1_800_000_000_000 + index * 50,
            "device": f"node-{index % 12:02d}",
            "kind": ("telemetry", "heartbeat", "warning", "telemetry")[index % 4],
            "payload": {
                "temperature": round(18 + 7 * math.sin(index / 170) + RNG.random(), 3),
                "voltage": round(11.7 + 0.4 * math.sin(index / 90), 3),
                "ok": index % 97 != 0,
            },
        }
        events.append(json.dumps(event, ensure_ascii=False, separators=(",", ":")) + "\n")
    write("structured/events.jsonl", "".join(events).encode("utf-8"))

    csv_lines = ["timestamp,seq,sine,cosine,temperature,status\n"]
    for index in range(14000):
        csv_lines.append(
            f"{1_800_000_000_000 + index * 100},{index},{math.sin(index / 80):.6f},"
            f"{math.cos(index / 110):.6f},{20 + math.sin(index / 300) * 4:.3f},"
            f"{'OK' if index % 101 else 'CHECK'}\n"
        )
    write("structured/measurements.csv", "".join(csv_lines).encode())

    database_path = OUT / "structured" / "telemetry.sqlite"
    database_path.parent.mkdir(parents=True, exist_ok=True)
    if database_path.exists():
        database_path.unlink()
    connection = sqlite3.connect(database_path)
    connection.executescript(
        "PRAGMA page_size=4096;"
        "CREATE TABLE samples(id INTEGER PRIMARY KEY, device INTEGER, value REAL, status TEXT);"
        "CREATE INDEX samples_device ON samples(device);"
        "CREATE TABLE metadata(key TEXT PRIMARY KEY, value TEXT);"
    )
    connection.executemany(
        "INSERT INTO samples VALUES(?,?,?,?)",
        (
            (index, index % 16, 50 + 20 * math.sin(index / 200) + RNG.random(), "OK" if index % 89 else "WARN")
            for index in range(9000)
        ),
    )
    connection.executemany(
        "INSERT INTO metadata VALUES(?,?)",
        [("schema", "1"), ("generator", "SferaPi deterministic corpus"), ("seed", str(SEED))],
    )
    connection.commit()
    connection.execute("VACUUM")
    connection.close()


def generate_binary() -> None:
    random_bytes = RNG.randbytes(65536)
    write("random/random-64k.bin", random_bytes)

    mixed = bytearray(b"SPAR-MIXED-CORPUS\0")
    for index in range(1000):
        mixed += b"RECORD" + index.to_bytes(4, "big")
        mixed += f"device={index % 20:02d};status={'OK' if index % 41 else 'WARN'};".encode()
        mixed += bytes(96)
        mixed += RNG.randbytes(64)
        mixed += math.sin(index / 30).hex().encode() + b"\n"
    write("mixed/mixed-records.bin", bytes(mixed))

    mostly_zeros = bytearray(512 * 1024)
    for index in range(0, len(mostly_zeros), 4096):
        mostly_zeros[index:index + 16] = index.to_bytes(4, "big") + RNG.randbytes(12)
    write("mixed/mostly-zeros.bin", bytes(mostly_zeros))


def scene_image(noisy: bool = False) -> Image.Image:
    width, height = 480, 270
    image = Image.new("RGB", (width, height))
    pixels = image.load()
    local = random.Random(SEED + (1 if noisy else 0))
    for y in range(height):
        for x in range(width):
            base = (
                int(70 + 80 * (x / width) + 30 * math.sin(y / 35)),
                int(90 + 65 * (y / height) + 25 * math.sin(x / 45)),
                int(125 + 45 * math.sin((x + y) / 70)),
            )
            noise = local.randrange(-70, 71) if noisy else local.randrange(-3, 4)
            pixels[x, y] = tuple(max(0, min(255, channel + noise)) for channel in base)
    draw = ImageDraw.Draw(image)
    draw.rectangle((45, 45, 190, 160), outline=(240, 240, 235), width=4)
    draw.ellipse((280, 55, 410, 185), fill=(195, 85, 75), outline=(255, 220, 170), width=3)
    draw.line((0, 235, 480, 190), fill=(40, 45, 60), width=7)
    draw.text((55, 185), "SFERAPI BENCHMARK", fill=(245, 245, 240))
    return image


def generate_images() -> None:
    (OUT / "images").mkdir(parents=True, exist_ok=True)
    for name, noisy in (("scene", False), ("noise", True)):
        image = scene_image(noisy)
        image.save(OUT / "images" / f"{name}.bmp")
        image.save(OUT / "images" / f"{name}.png", optimize=True)
    scene_image(False).save(OUT / "images" / "scene.jpg", quality=90, subsampling=0)


def generate_video() -> None:
    width, height, frames = 160, 120, 32
    frame_size = width * height
    stream = bytearray()
    for frame in range(frames):
        y_plane = bytearray(frame_size)
        box_x = 5 + frame * 3
        box_y = 30 + int(12 * math.sin(frame / 5))
        for y in range(height):
            for x in range(width):
                value = 45 + int(70 * x / width) + int(35 * y / height)
                if box_x <= x < box_x + 38 and box_y <= y < box_y + 30:
                    value = 210
                if (x - 125) ** 2 + (y - 55) ** 2 < 18 ** 2:
                    value = 80 + frame * 3
                y_plane[y * width + x] = max(0, min(255, value))
        stream += y_plane
        stream += bytes([96 + frame // 4]) * (frame_size // 4)
        stream += bytes([160 - frame // 5]) * (frame_size // 4)
    raw_path = OUT / "video" / "moving-160x120-32f.yuv"
    write("video/moving-160x120-32f.yuv", bytes(stream))

    if shutil.which("ffmpeg"):
        common = ["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "rawvideo",
                  "-pix_fmt", "yuv420p", "-s", f"{width}x{height}", "-r", "15", "-i", str(raw_path)]
        subprocess.run(common + ["-c:v", "libx264", "-preset", "medium", "-crf", "23",
                                  "-pix_fmt", "yuv420p", str(OUT / "video" / "moving-h264.mp4")], check=True)
        subprocess.run(common + ["-c:v", "ffv1", "-level", "3", str(OUT / "video" / "moving-ffv1.mkv")], check=True)


def manifest() -> None:
    rows = ["path,category,bytes,sha256"]
    for path in sorted(OUT.rglob("*")):
        if not path.is_file() or path.name in {"manifest.csv", "README.md"}:
            continue
        data = path.read_bytes()
        relative = path.relative_to(OUT)
        rows.append(f'"{relative.as_posix()}","{relative.parts[0]}",{len(data)},"{hashlib.sha256(data).hexdigest()}"')
    (OUT / "manifest.csv").write_text("\n".join(rows) + "\n", encoding="utf-8")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    generate_text()
    generate_structured()
    generate_binary()
    generate_images()
    generate_video()
    manifest()
    print(f"Corpus generated at {OUT}")
