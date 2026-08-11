import os
from PIL import Image, ImageDraw

SRC = r"D:\flutter_proj\Lucky_Lake_Catch\assets\gen\sprites"
OUT = r"D:\flutter_proj\Lucky_Lake_Catch\tools"

groups = {
    "check_1": ["fish_rare_1", "fish_rare_2", "fish_rare_3", "fish_rare_4",
                "creature_1", "creature_2", "creature_3", "creature_4"],
    "check_2": ["rod_1", "rod_2", "rod_3", "rod_4",
                "net_1", "net_2", "net_3", "net_4"],
    "check_3": ["lure_1", "lure_2", "lure_3", "lure_4",
                "boat_small_up", "boat_upgraded_up", "fish_common_1", "companion_1"],
}

CELL = 200
for sheet, names in groups.items():
    cols = 4
    rows = (len(names) + cols - 1) // cols
    canvas = Image.new("RGB", (cols * CELL, rows * (CELL + 18)), (40, 44, 52))
    d = ImageDraw.Draw(canvas)
    for i, name in enumerate(names):
        p = os.path.join(SRC, name + ".webp")
        with Image.open(p) as im:
            im = im.convert("RGBA")
            im.thumbnail((CELL - 8, CELL - 8))
            x = (i % cols) * CELL + (CELL - im.width) // 2
            y = (i // cols) * (CELL + 18) + 18
            canvas.paste(im, (x, y), im)
        d.text(((i % cols) * CELL + 4, (i // cols) * (CELL + 18) + 3), name, fill=(255, 255, 255))
    canvas.save(os.path.join(OUT, sheet + ".png"))
    print(sheet)
