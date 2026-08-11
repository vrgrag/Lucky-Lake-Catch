"""Builds launcher icon sources: a full-bleed legacy square and an adaptive
foreground that covers the whole 108dp canvas, so no empty edges remain after
the launcher applies its mask."""
import os

from PIL import Image

ROOT = r"D:\flutter_proj\Lucky_Lake_Catch"
SRC = os.path.join(ROOT, "assets", "Icon.png")
OUT = os.path.join(ROOT, "assets", "gen", "icon")
os.makedirs(OUT, exist_ok=True)

SIZE = 1024

with Image.open(SRC) as raw:
    icon = raw.convert("RGB")

# Cover-crop to a square, then upscale to the working size.
side = min(icon.size)
left = (icon.width - side) // 2
top = (icon.height - side) // 2
square = icon.crop((left, top, left + side, top + side)).resize((SIZE, SIZE), Image.LANCZOS)
square.save(os.path.join(OUT, "icon_legacy.png"))

# The adaptive foreground keeps the artwork edge to edge; launchers crop the
# outer ~33% away, so the subject stays centred and nothing looks padded.
square.convert("RGBA").save(os.path.join(OUT, "icon_foreground.png"))
print("icons written to", OUT)
