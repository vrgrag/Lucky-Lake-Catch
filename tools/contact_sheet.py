import os
from PIL import Image, ImageDraw

SRC = r"D:\flutter_proj\Lucky_Lake_Catch\tools\preview"
OUT = r"D:\flutter_proj\Lucky_Lake_Catch\tools"

groups = {
    "sheet_gear": [
        "Fishing_Rod_Set_asset", "Fishing_Net_Set_asset",
        "Fishing_Float_Set_asset", "Fishing_Lure_Set_asset",
    ],
    "sheet_loot": [
        "Golden_Coin_Set_asset", "Rare_Pearl_asset",
        "Ancient_Underwater_Artifact_asset", "Sunken_Treasure_Chest_asset",
    ],
    "sheet_world": [
        "Island_Base_asset", "Fishing_Dock_asset",
        "Lighthouse_asset", "Navigation_Buoy_asset",
    ],
    "sheet_hazard": [
        "Ocean_Whirlpool_asset", "Storm_Cloud_asset",
        "Great_White_Shark_asset", "Sea_Monster_asset",
    ],
    "sheet_decor": [
        "Coral_Set_asset", "Seaweed_Set_asset",
        "Sea_Rock_Set_asset", "Water_Bubble_Set_asset",
    ],
    "sheet_chars": [
        "Main_Fisherman_asset", "Fisherman_Companion_Set_asset",
        "Upgraded_Exploration_Boat_asset", "Game_Name",
    ],
    "sheet_bg": [
        "Coral_Reef_Background_asset", "Open_Ocean_Background_asset",
        "Storm_Zone_Background_asset", "Underwater_Ruins_Background_asset",
    ],
    "sheet_misc": [
        "Sunken_Shipwreck_asset", "Underwater_Cave_asset", "Icon",
    ],
}

CELL = 420
for sheet, names in groups.items():
    cols, rows = 2, (len(names) + 1) // 2
    canvas = Image.new("RGB", (cols * CELL, rows * (CELL + 22)), (40, 44, 52))
    d = ImageDraw.Draw(canvas)
    for i, name in enumerate(names):
        p = os.path.join(SRC, name + ".png")
        if not os.path.exists(p):
            continue
        with Image.open(p) as im:
            im = im.convert("RGBA")
            im.thumbnail((CELL, CELL))
            x = (i % cols) * CELL + (CELL - im.width) // 2
            y = (i // cols) * (CELL + 22) + 22
            canvas.paste(im, (x, y), im)
        d.text(((i % cols) * CELL + 6, (i // cols) * (CELL + 22) + 5), name, fill=(255, 255, 255))
    canvas.save(os.path.join(OUT, sheet + ".png"))
    print(sheet)
