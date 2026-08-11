import os
from PIL import Image

SRC = r"D:\flutter_proj\Lucky_Lake_Catch\assets"
OUT = r"D:\flutter_proj\Lucky_Lake_Catch\tools\preview"
os.makedirs(OUT, exist_ok=True)

for name in sorted(os.listdir(SRC)):
    if not name.lower().endswith((".webp", ".png")):
        continue
    path = os.path.join(SRC, name)
    with Image.open(path) as im:
        im = im.convert("RGBA")
        alpha = im.getchannel("A")
        amin, amax = alpha.getextrema()
        print(f"{name}\t{im.size}\talpha_min={amin}")
        t = im.copy()
        t.thumbnail((420, 420))
        t.save(os.path.join(OUT, os.path.splitext(name)[0] + ".png"))
