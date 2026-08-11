"""Slices the delivered 1584x672 sprite sheets into individual trimmed sprites.

Rows are found with alpha projections. Columns inside a row are cut at the
thinnest alpha column near each expected boundary, so items that slightly
overlap (rods, rare fish) are still separated cleanly. Output goes to
assets/gen/ plus assets/audio/.

Usage: python slice_assets.py [sheets|all]
"""
import os
import shutil
import sys

import numpy as np
from PIL import Image

ROOT = r"D:\flutter_proj\Lucky_Lake_Catch"
SRC = os.path.join(ROOT, "assets")
GEN = os.path.join(SRC, "gen")
SPRITES = os.path.join(GEN, "sprites")
BG = os.path.join(GEN, "bg")
UI = os.path.join(GEN, "ui")
AUDIO = os.path.join(SRC, "audio")

for d in (SPRITES, BG, UI, AUDIO):
    os.makedirs(d, exist_ok=True)

ALPHA_MIN = 16
GAP = 10

# Sprites ship at the resolution they are actually drawn at on a phone, so the
# decoded image cache stays small on low end devices.
SPRITE_MAX = 340
FISH_MAX = 480
PROP_MAX = 440
TILE_WIDTH = 900
TILE_OVERLAP = 0.28

# sheet file -> (output prefix, rows, cols)
GRID_SHEETS = {
    "Common_Fish_Set_asset.webp": ("fish_common", 2, 2),
    "Tropical_Fish_Set_asset.webp": ("fish_tropical", 2, 2),
    "Rare_Treasure_Fish_Set_asset.webp": ("fish_rare", 1, 4),
    "Dangerous_Sea_Creature_Set_asset.webp": ("creature", 2, 2),
    "Water_Bubble_Set_asset.webp": ("bubble", 2, 2),
    "Fishing_Rod_Set_asset.webp": ("rod", 1, 4),
    "Fishing_Net_Set_asset.webp": ("net", 1, 4),
    "Fishing_Float_Set_asset.webp": ("float", 1, 4),
    "Fishing_Lure_Set_asset.webp": ("lure", 1, 4),
    "Golden_Coin_Set_asset.webp": ("coin", 1, 4),
    "Coral_Set_asset.webp": ("coral", 1, 4),
    "Seaweed_Set_asset.webp": ("seaweed", 1, 4),
    "Sea_Rock_Set_asset.webp": ("rock", 1, 4),
    "Fisherman_Companion_Set_asset.webp": ("companion", 1, 4),
}

SINGLE_SPRITES = {
    "Small_Fishing_Boat_asset.webp": "boat_small",
    "Upgraded_Exploration_Boat_asset.webp": "boat_upgraded",
    "Main_Fisherman_asset.webp": "fisherman",
    "Island_Base_asset.webp": "island_base",
    "Fishing_Dock_asset.webp": "dock",
    "Lighthouse_asset.webp": "lighthouse",
    "Navigation_Buoy_asset.webp": "buoy",
    "Ocean_Whirlpool_asset.webp": "whirlpool",
    "Storm_Cloud_asset.webp": "storm_cloud",
    "Great_White_Shark_asset.webp": "shark",
    "Sea_Monster_asset.webp": "sea_monster",
    "Rare_Pearl_asset.webp": "pearl",
    "Ancient_Underwater_Artifact_asset.webp": "artifact",
    "Treasure_Chest_asset.webp": "chest",
    "Sunken_Treasure_Chest_asset.webp": "chest_sunken",
    "Sunken_Shipwreck_asset.webp": "shipwreck",
    "Underwater_Cave_asset.webp": "cave",
}

BACKGROUNDS = {
    "Coral_Reef_Background_asset.webp": "bg_reef",
    "Open_Ocean_Background_asset.webp": "bg_ocean",
    "Storm_Zone_Background_asset.webp": "bg_storm",
    "Underwater_Ruins_Background_asset.webp": "bg_ruins",
}

UI_IMAGES = {
    "Game_Name.webp": "logo",
    "Vertical_Loading_Screen.webp": "loading_portrait",
    "Horizontal_Loading_Screen.webp": "loading_landscape",
}


def runs(mask, gap):
    spans = []
    start = None
    for i, v in enumerate(mask):
        if v and start is None:
            start = i
        elif not v and start is not None:
            spans.append([start, i])
            start = None
    if start is not None:
        spans.append([start, len(mask)])
    merged = []
    for s in spans:
        if merged and s[0] - merged[-1][1] < gap:
            merged[-1][1] = s[1]
        else:
            merged.append(s)
    return [tuple(s) for s in merged if s[1] - s[0] > gap]


def valley_cuts(profile, lo, hi, parts):
    """Cut positions splitting [lo, hi) into `parts`, snapped to thinnest columns."""
    if parts == 1:
        return [lo, hi]
    span = hi - lo
    step = span / parts
    cuts = [lo]
    for i in range(1, parts):
        target = lo + int(round(step * i))
        window = max(4, int(step * 0.3))
        a = max(lo + 1, target - window)
        b = min(hi - 1, target + window)
        cuts.append(a + int(np.argmin(profile[a:b])) if b > a else target)
    cuts.append(hi)
    return cuts


def row_runs(mask_row):
    padded = np.concatenate(([0], mask_row.view(np.int8), [0]))
    edges = np.diff(padded)
    return list(zip(np.nonzero(edges == 1)[0], np.nonzero(edges == -1)[0]))


def drop_edge_fragments(im, ratio=0.25):
    """Erases leftovers of neighbouring items that bleed in at the cut edges.

    Components are found with 8-connected run-length labelling. A component is
    erased only when it touches the left or right cut edge and stays well below
    the size of the main item, so detached parts of the item itself (a bobber
    hanging on a line, a loose hook) survive.
    """
    mask = np.array(im.getchannel("A")) > ALPHA_MIN
    height, width = mask.shape
    parent = [0]

    def find(x):
        while parent[x] != x:
            parent[x] = parent[parent[x]]
            x = parent[x]
        return x

    def union(a, b):
        ra, rb = find(a), find(b)
        if ra != rb:
            parent[max(ra, rb)] = min(ra, rb)

    labelled = []
    previous = []
    for y in range(height):
        current = []
        for start, end in row_runs(mask[y]):
            parent.append(len(parent))
            label = len(parent) - 1
            for pstart, pend, plabel in previous:
                if pstart <= end and start <= pend:
                    union(label, plabel)
            current.append((start, end, label))
        labelled.append(current)
        previous = current

    areas, touches_edge = {}, {}
    for row in labelled:
        for start, end, label in row:
            root = find(label)
            areas[root] = areas.get(root, 0) + (end - start)
            if start == 0 or end == width:
                touches_edge[root] = True
    if not areas:
        return im

    biggest = max(areas.values())
    doomed = {root for root, area in areas.items()
              if touches_edge.get(root) and area < biggest * ratio and area != biggest}
    if not doomed:
        return im

    alpha = np.array(im.getchannel("A"))
    for y, row in enumerate(labelled):
        for start, end, label in row:
            if find(label) in doomed:
                alpha[y, start:end] = 0
    cleaned = im.copy()
    cleaned.putalpha(Image.fromarray(alpha))
    return cleaned


def save(im, folder, name, quality=94, max_side=SPRITE_MAX):
    if max_side and max(im.size) > max_side:
        scale = max_side / max(im.size)
        im = im.resize((max(1, round(im.width * scale)), max(1, round(im.height * scale))),
                       Image.LANCZOS)
    im.save(os.path.join(folder, name + ".webp"), "WEBP", quality=quality, method=4)


def trim(im):
    bbox = im.getchannel("A").point(lambda a: 255 if a > ALPHA_MIN else 0).getbbox()
    return im.crop(bbox) if bbox else im


def slice_sheet(path, prefix, rows, cols):
    with Image.open(path) as raw:
        im = raw.convert("RGBA")
    alpha = (np.array(im.getchannel("A")) > ALPHA_MIN).astype(np.int32)

    bands = runs(alpha.any(axis=1), GAP)
    if len(bands) != rows:
        row_profile = alpha.sum(axis=1)
        used = np.nonzero(row_profile)[0]
        cuts = valley_cuts(row_profile, int(used[0]), int(used[-1]) + 1, rows)
        bands = list(zip(cuts[:-1], cuts[1:]))

    count = 0
    for r, (top, bottom) in enumerate(bands):
        band = alpha[top:bottom]
        col_profile = band.sum(axis=0)
        used = np.nonzero(col_profile)[0]
        cuts = valley_cuts(col_profile, int(used[0]), int(used[-1]) + 1, cols)
        for c, (left, right) in enumerate(zip(cuts[:-1], cuts[1:])):
            piece = im.crop((left, top, right, bottom))
            if cols > 1:
                piece = drop_edge_fragments(piece)
            piece = trim(piece)
            if piece.width < 24 or piece.height < 24:
                continue
            count += 1
            limit = FISH_MAX if prefix.startswith(("fish_", "creature")) else SPRITE_MAX
            save(piece, SPRITES, f"{prefix}_{r * cols + c + 1}", max_side=limit)
    print(f"{prefix}: {count}/{rows * cols}")


def filename_of(sprite_name):
    for filename, name in SINGLE_SPRITES.items():
        if name == sprite_name:
            return filename
    raise KeyError(sprite_name)


def make_water_tile(im):
    """Turns a landscape backdrop into a tile that repeats seamlessly downwards.

    A centre square is zoomed to phone width and the bottom band is cross faded
    onto the top band, so the expedition can scroll the water forever.
    """
    side = min(im.size)
    left = (im.width - side) // 2
    square = im.crop((left, 0, left + side, side)).resize((TILE_WIDTH, TILE_WIDTH), Image.LANCZOS)

    data = np.asarray(square).astype(np.float32)
    overlap = int(TILE_WIDTH * TILE_OVERLAP)
    out = data[: TILE_WIDTH - overlap].copy()
    ramp = np.linspace(0.0, 1.0, overlap, dtype=np.float32)[:, None, None]
    out[:overlap] = data[TILE_WIDTH - overlap:] * (1 - ramp) + data[:overlap] * ramp
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))


def main():
    mode = sys.argv[1] if len(sys.argv) > 1 else "all"

    for filename, (prefix, rows, cols) in GRID_SHEETS.items():
        slice_sheet(os.path.join(SRC, filename), prefix, rows, cols)

    if mode == "sheets":
        return

    big = {"island_base", "shipwreck", "cave", "whirlpool", "dock", "boat_small",
           "boat_upgraded", "chest", "chest_sunken", "shark", "sea_monster"}
    for filename, name in SINGLE_SPRITES.items():
        with Image.open(os.path.join(SRC, filename)) as raw:
            im = trim(raw.convert("RGBA"))
        save(im, SPRITES, name, max_side=PROP_MAX if name in big else SPRITE_MAX)

    # The boats are drawn in side view facing right; the expedition is played in
    # portrait with the bow pointing up the screen.
    for name in ("boat_small", "boat_upgraded"):
        with Image.open(os.path.join(SRC, filename_of(name))) as raw:
            src = trim(raw.convert("RGBA"))
        rotated = trim(src.rotate(90, expand=True, resample=Image.BICUBIC))
        save(rotated, SPRITES, name + "_up", max_side=PROP_MAX)

    for filename, name in BACKGROUNDS.items():
        with Image.open(os.path.join(SRC, filename)) as raw:
            make_water_tile(raw.convert("RGB")).save(
                os.path.join(BG, name + ".webp"), "WEBP", quality=86, method=4)

    for filename, name in UI_IMAGES.items():
        with Image.open(os.path.join(SRC, filename)) as raw:
            im = raw.convert("RGBA")
        if name == "logo":
            save(trim(im), UI, name, max_side=420)
        else:
            im.convert("RGB").save(os.path.join(UI, name + ".webp"), "WEBP", quality=86, method=4)

    for filename in os.listdir(SRC):
        if filename.lower().endswith(".mp3"):
            shutil.copy2(os.path.join(SRC, filename), os.path.join(AUDIO, filename))
    print("singles, backgrounds, ui and audio written")


if __name__ == "__main__":
    main()
