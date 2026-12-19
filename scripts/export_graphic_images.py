#!/usr/bin/env python3
"""Builds the screenshot, logo and geometric-graphics corpus as 24-bit BMP files."""
import csv
import hashlib
import io
import math
from pathlib import Path
from urllib.request import Request, urlopen

import cairosvg
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "graphic-image-data"
MAX_DISCOVERY_BYTES = 2_000_000

SCREENSHOTS = {
    "marktext": "https://raw.githubusercontent.com/marktext/marktext/b35418715b83cc1f83b66014a1d12c52886966fb/docs/assets/marktext.png",
    "zettlr": "https://raw.githubusercontent.com/Zettlr/Zettlr/0d6f36fccba5e75342b89dbde712177e6186fc91/resources/screenshots/zettlr_view.png",
    "qownnotes": "https://raw.githubusercontent.com/QOwnNotes/QOwnNotes/a4a0acaabe2ed8ee482c63988aacfa1920277928/screenshots/screenshot.png",
}
LOGOS = {
    "github": "https://raw.githubusercontent.com/simple-icons/simple-icons/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/github.svg",
    "python": "https://raw.githubusercontent.com/simple-icons/simple-icons/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/python.svg",
    "docker": "https://raw.githubusercontent.com/simple-icons/simple-icons/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons/docker.svg",
}


def download(url):
    request = Request(url, headers={"User-Agent": "SferaPi graphic corpus exporter"})
    with urlopen(request, timeout=60) as response:
        return response.read()


def rgb(image):
    if image.mode in {"RGBA", "LA"} or "transparency" in image.info:
        rgba = image.convert("RGBA")
        background = Image.new("RGBA", rgba.size, (255, 255, 255, 255))
        return Image.alpha_composite(background, rgba).convert("RGB")
    return image.convert("RGB")


def save(image, relative):
    target = OUT / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    rgb(image).save(target, format="BMP")
    print(relative, image.size, target.stat().st_size)


def export_sources():
    for name, url in SCREENSHOTS.items():
        image = rgb(Image.open(io.BytesIO(download(url))))
        if image.width > 960:
            height = round(image.height * 960 / image.width)
            image = image.resize((960, height), Image.Resampling.LANCZOS)
        bmp_size = 54 + ((image.width * 3 + 3) // 4) * 4 * image.height
        if bmp_size > MAX_DISCOVERY_BYTES:
            scale = math.sqrt((MAX_DISCOVERY_BYTES - 54) / bmp_size) * 0.999
            width = max(1, int(image.width * scale))
            height = max(1, round(image.height * width / image.width))
            image = image.resize((width, height), Image.Resampling.LANCZOS)
        save(image, f"external/screenshots/{name}.bmp")
    for name, url in LOGOS.items():
        png = cairosvg.svg2png(bytestring=download(url), output_width=420, output_height=420)
        logo = Image.open(io.BytesIO(png)).convert("RGBA")
        canvas = Image.new("RGBA", (512, 512), (245, 247, 250, 255))
        canvas.alpha_composite(logo, ((512 - logo.width) // 2, (512 - logo.height) // 2))
        save(canvas, f"external/logos/{name}.bmp")


def geometry_flat():
    image = Image.new("RGB", (480, 320), (238, 241, 245))
    draw = ImageDraw.Draw(image)
    draw.rectangle((42, 42, 210, 170), outline=(205, 55, 65), width=6)
    draw.ellipse((270, 45, 430, 185), fill=(45, 150, 110))
    draw.ellipse((120, 200, 280, 295), outline=(50, 90, 190), width=5)
    draw.polygon(((340, 225), (420, 290), (300, 290)), fill=(240, 170, 45))
    save(image, "synthetic/geometry-flat.bmp")


def geometry_grid():
    image = Image.new("RGB", (480, 320), (248, 248, 246))
    draw = ImageDraw.Draw(image)
    for row in range(3):
        for column in range(4):
            x = 24 + column * 114
            y = 22 + row * 100
            draw.rectangle((x, y, x + 92, y + 76), outline=(55, 65, 85), width=3)
            if (row + column) % 2 == 0:
                draw.ellipse((x + 24, y + 16, x + 68, y + 60), fill=(230, 125, 45))
            else:
                draw.line((x + 16, y + 58, x + 76, y + 18), fill=(50, 145, 105), width=4)
    save(image, "synthetic/geometry-grid.bmp")


def gradient_geometry():
    width, height = 480, 320
    image = Image.new("RGB", (width, height))
    pixels = image.load()
    for y in range(height):
        for x in range(width):
            red = 90 + 55 * x / (width - 1) + 18 * math.sin(2 * math.pi * y / 70)
            green = 105 + 45 * y / (height - 1) + 15 * math.sin(2 * math.pi * x / 90)
            blue = 135 + 25 * (x + y) / (width + height - 2)
            pixels[x, y] = tuple(max(0, min(255, round(value))) for value in (red, green, blue))
    draw = ImageDraw.Draw(image)
    draw.rectangle((55, 58, 218, 174), outline=(235, 235, 240), width=5)
    draw.ellipse((275, 92, 420, 230), fill=(35, 45, 65))
    save(image, "synthetic/gradient-geometry.bmp")


def ui_dashboard():
    image = Image.new("RGB", (640, 400), (238, 241, 246))
    draw = ImageDraw.Draw(image)
    font = ImageFont.load_default(size=15)
    small = ImageFont.load_default(size=12)
    title = ImageFont.load_default(size=21)
    draw.rectangle((0, 0, 639, 51), fill=(28, 35, 50))
    draw.text((20, 15), "SferaPi dashboard", font=title, fill=(245, 247, 250))
    draw.rectangle((0, 52, 139, 399), fill=(38, 48, 66))
    for index, label in enumerate(("Overview", "Geometry", "Archives", "Settings")):
        y = 78 + index * 43
        if index == 0:
            draw.rectangle((10, y - 8, 129, y + 22), fill=(55, 105, 170))
        draw.text((20, y), label, font=font, fill=(230, 235, 242))
    draw.text((163, 72), "Compression overview", font=title, fill=(30, 38, 52))
    for index, (label, value) in enumerate((("Files", "24"), ("AUTO", "2.10 MB"), ("CRC32C", "OK"))):
        x = 162 + index * 154
        draw.rectangle((x, 112, x + 137, 180), fill=(255, 255, 255), outline=(210, 216, 226))
        draw.text((x + 12, 124), label, font=small, fill=(90, 100, 116))
        draw.text((x + 12, 146), value, font=title, fill=(35, 45, 62))
    draw.rectangle((162, 204, 451, 366), fill=(255, 255, 255), outline=(210, 216, 226))
    draw.text((177, 216), "Archive size by family", font=font, fill=(45, 55, 72))
    points = ((180, 330), (220, 305), (260, 318), (300, 264), (340, 278), (380, 235), (425, 247))
    draw.line(points, fill=(55, 115, 190), width=3)
    for x, y in points:
        draw.ellipse((x - 4, y - 4, x + 4, y + 4), fill=(235, 135, 45))
    draw.rectangle((474, 204, 615, 366), fill=(255, 255, 255), outline=(210, 216, 226))
    draw.text((489, 216), "Models", font=font, fill=(45, 55, 72))
    for index, (label, color) in enumerate((("Formula", (55, 115, 190)), ("Residual", (235, 135, 45)), ("Match", (55, 155, 110)))):
        y = 254 + index * 34
        draw.ellipse((490, y, 502, y + 12), fill=color)
        draw.text((512, y - 2), label, font=small, fill=(70, 80, 96))
    save(image, "synthetic/ui-dashboard.bmp")


def write_manifest():
    rows = []
    for path in sorted(OUT.rglob("*.bmp")):
        raw = path.read_bytes()
        rows.append((path.relative_to(OUT).as_posix(), len(raw), hashlib.sha256(raw).hexdigest()))
    with (OUT / "manifest.csv").open("w", newline="", encoding="utf-8") as output:
        writer = csv.writer(output, lineterminator="\n")
        writer.writerow(("path", "bytes", "sha256"))
        writer.writerows(rows)
    print("manifest", len(rows), "files")


def main():
    export_sources()
    geometry_flat()
    geometry_grid()
    gradient_geometry()
    ui_dashboard()
    write_manifest()


if __name__ == "__main__":
    main()
