"""Copies prepared game art into Android resource folders.

The Flutter-era asset pipeline already split the supplied sprite sheets. This
script keeps those lossless outputs and only maps them to Android-safe names.
"""
from pathlib import Path
import shutil


ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "assets"
ANDROID = ROOT / "android" / "app" / "src" / "main" / "res"

DRAWABLE = ANDROID / "drawable-nodpi"
RAW = ANDROID / "raw"
FONT = ANDROID / "font"
MIPMAP = ANDROID / "mipmap-xxxhdpi"

for folder in (DRAWABLE, RAW, FONT, MIPMAP):
    folder.mkdir(parents=True, exist_ok=True)

for folder in (SOURCE / "gen" / "bg", SOURCE / "gen" / "sprites", SOURCE / "gen" / "ui"):
    for file in folder.glob("*.*"):
        shutil.copy2(file, DRAWABLE / file.name.lower())

audio_names = {
    "Boat_Movement_asset.mp3": "boat_movement.mp3",
    "Boat_Repair_asset.mp3": "boat_repair.mp3",
    "Button_Click_asset.mp3": "button_click.mp3",
    "Expedition_Start_asset.mp3": "expedition_start.mp3",
    "Fishing_Cast_asset.mp3": "fishing_cast.mp3",
    "Fish_Bite_asset.mp3": "fish_bite.mp3",
    "Fish_Catch_asset.mp3": "fish_catch.mp3",
    "Map_Location_Select_asset.mp3": "map_location_select.mp3",
    "Menu_Close_asset.mp3": "menu_close.mp3",
    "Menu_Open_asset.mp3": "menu_open.mp3",
    "Rare_Catch_asset.mp3": "rare_catch.mp3",
    "Resource_Collection_asset.mp3": "resource_collection.mp3",
    "Storm_Warning_asset.mp3": "storm_warning.mp3",
    "Treasure_Chest_Open_asset.mp3": "treasure_chest_open.mp3",
    "Upgrade_Complete_asset.mp3": "upgrade_complete.mp3",
}
for old, new in audio_names.items():
    shutil.copy2(SOURCE / "audio" / old, RAW / new)

font_names = {
    "LuckiestGuy-Regular.ttf": "luckiest_guy.ttf",
    "Nunito-400.ttf": "nunito_regular.ttf",
    "Nunito-600.ttf": "nunito_semibold.ttf",
    "Nunito-700.ttf": "nunito_bold.ttf",
    "Nunito-800.ttf": "nunito_extrabold.ttf",
}
for old, new in font_names.items():
    shutil.copy2(SOURCE / "fonts" / old, FONT / new)

shutil.copy2(SOURCE / "gen" / "icon" / "icon_legacy.png", MIPMAP / "ic_launcher.png")
shutil.copy2(SOURCE / "gen" / "icon" / "icon_legacy.png", MIPMAP / "ic_launcher_round.png")

print(
    f"Prepared {len(list(DRAWABLE.glob('*')))} drawables, "
    f"{len(list(RAW.glob('*')))} sounds and {len(list(FONT.glob('*')))} fonts."
)
