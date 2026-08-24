"""Prepares icon2 for adaptive launcher + splash.

The PNG is written full-bleed as drawable/ic_fg. Safe-zone padding lives in
the adaptive-icon XML (14% inset), not in the bitmap — otherwise a circular
mask clips the shield and Android 12 splash silently falls back to the
launcher icon.
"""
from __future__ import annotations

import os

from PIL import Image, ImageDraw

ROOT = r"D:\flutter_proj\Lucky_Lake_Catch"
SRC_CANDIDATES = [
    os.path.join(ROOT, "assets", "icon2.jpg"),
    os.path.join(ROOT, "assets", "icon2.png"),
    os.path.join(ROOT, "assets", "Icon.png"),
]
RES = os.path.join(ROOT, "android", "app", "src", "main", "res")
GEN = os.path.join(ROOT, "assets", "gen", "icon")
os.makedirs(GEN, exist_ok=True)

FG_SIZE = 1024
LEGACY = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def find_src() -> str:
    for path in SRC_CANDIDATES:
        if os.path.isfile(path):
            return path
    raise FileNotFoundError("no icon2.jpg / icon2.png / Icon.png")


def trim_empty(im: Image.Image) -> Image.Image:
    """Drop transparent / near-black padding left by older adaptive plates."""
    rgba = im.convert("RGBA")
    px = rgba.load()
    w, h = rgba.size
    minx, miny, maxx, maxy = w, h, -1, -1
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a > 12 and (r > 10 or g > 10 or b > 10):
                if x < minx:
                    minx = x
                if y < miny:
                    miny = y
                if x > maxx:
                    maxx = x
                if y > maxy:
                    maxy = y
    if maxx < minx:
        return rgba
    pad = 1
    minx = max(0, minx - pad)
    miny = max(0, miny - pad)
    maxx = min(w - 1, maxx + pad)
    maxy = min(h - 1, maxy + pad)
    return rgba.crop((minx, miny, maxx + 1, maxy + 1))


def cover_square(src: Image.Image, size: int) -> Image.Image:
    rgb = src.convert("RGB")
    side = min(rgb.size)
    left = (rgb.width - side) // 2
    top = (rgb.height - side) // 2
    return rgb.crop((left, top, left + side, top + side)).resize((size, size), Image.LANCZOS)


def corner_hex(square: Image.Image) -> str:
    w, h = square.size
    samples = [
        square.getpixel((2, 2)),
        square.getpixel((w - 3, 2)),
        square.getpixel((2, h - 3)),
        square.getpixel((w - 3, h - 3)),
    ]
    # Darkest corner — seamless under circle / squircle / teardrop.
    r, g, b = min(samples, key=lambda c: c[0] + c[1] + c[2])
    return f"#{r:02X}{g:02X}{b:02X}"


def write_round(square: Image.Image, size: int, dest: str) -> None:
    img = square.resize((size, size), Image.LANCZOS).convert("RGBA")
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    out.save(dest, "PNG")


src_path = find_src()
with Image.open(src_path) as raw:
    square = cover_square(trim_empty(raw), FG_SIZE)

square.save(os.path.join(GEN, "icon_foreground.png"))
square.save(os.path.join(GEN, "icon_legacy.png"))

nodpi = os.path.join(RES, "drawable-nodpi")
os.makedirs(nodpi, exist_ok=True)
fg_path = os.path.join(nodpi, "ic_fg.png")
square.save(fg_path, "PNG")

for bucket, size in LEGACY.items():
    folder = os.path.join(RES, f"mipmap-{bucket}")
    os.makedirs(folder, exist_ok=True)
    legacy = square.resize((size, size), Image.LANCZOS)
    legacy.save(os.path.join(folder, "ic_launcher.png"), "PNG")
    write_round(square, size, os.path.join(folder, "ic_launcher_round.png"))

print("src", src_path)
print("ic_fg", fg_path)
print("suggested launch_bg", corner_hex(square))
