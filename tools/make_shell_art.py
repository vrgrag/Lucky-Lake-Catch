"""Generate gray-shell artwork, launcher icons, and secret arrays."""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont

ROOT = Path(r"D:\flutter_proj\Lucky_Lake_Catch")
RES = ROOT / "android" / "app" / "src" / "main" / "res"
NODPI = RES / "drawable-nodpi"
PREVIEW = ROOT / "_preview"
PREVIEW.mkdir(exist_ok=True)

SEED_PHRASE = "qR8!nW4kx_p2"
STREAM_LEN = 31

PLAINTEXT = {
    "CONFIG_ENDPOINT_BYTES": "https://luckylakecatch.com/config.php",
    "ATTRIBUTION_KEY_BYTES": "",
    "MESSAGING_PROJECT_BYTES": "",
    "CHROME_VERSION_BYTES": "132.0.6834.122",
    "WEBKIT_VERSION_BYTES": "537.36",
}


def stream() -> list[int]:
    h = 0x811C9DC5
    for c in SEED_PHRASE:
        h = (h ^ ord(c)) & 0xFFFFFFFF
        h = (h * 0x01000193) & 0xFFFFFFFF
    state = h if h else 0x9E3779B9
    out: list[int] = []
    for _ in range(STREAM_LEN):
        state = (state ^ ((state << 13) & 0xFFFFFFFF)) & 0xFFFFFFFF
        state = (state ^ (state >> 17)) & 0xFFFFFFFF
        state = (state ^ ((state << 5) & 0xFFFFFFFF)) & 0xFFFFFFFF
        out.append((state >> 16) & 0xFF)
    return out


def pack(plaintext: str) -> list[int]:
    s = stream()
    return [(ord(ch) ^ s[i % STREAM_LEN] ^ (i & 0xFF)) & 0xFF for i, ch in enumerate(plaintext)]


def dump_secrets() -> None:
    ks = stream()
    print(f"seed={SEED_PHRASE!r}  stream_len={STREAM_LEN}")
    for name, plain in PLAINTEXT.items():
        encoded = pack(plain)
        joined = ", ".join(str(b) for b in encoded) if encoded else ""
        print(f"\n// Plaintext length={len(plain)}")
        print(f"val {name} = intArrayOf({joined})")
        decoded = "".join(
            chr((b ^ ks[i % STREAM_LEN] ^ (i & 0xFF)) & 0xFF) for i, b in enumerate(encoded)
        )
        assert decoded == plain, f"round-trip failed for {name}"


def rounded_rect(draw: ImageDraw.ImageDraw, box, radius: int, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def wood_panel(base: Image.Image, box, radius: int) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    panel = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(panel)
    d.rounded_rectangle((0, 0, w - 1, h - 1), radius=radius, fill=(78, 46, 22, 245))
    # grain stripes
    for i in range(8, h - 8, 14):
        alpha = 28 if i % 28 == 8 else 16
        d.line((18, i, w - 18, i), fill=(140, 92, 48, alpha), width=2)
    # inner well
    inset = 14
    d.rounded_rectangle(
        (inset, inset, w - inset - 1, h - inset - 1),
        radius=max(12, radius - 10),
        fill=(42, 24, 12, 210),
        outline=(212, 162, 64, 230),
        width=4,
    )
    # gold outer rim
    d.rounded_rectangle(
        (2, 2, w - 3, h - 3),
        radius=radius,
        outline=(255, 197, 61, 255),
        width=6,
    )
    d.rounded_rectangle(
        (8, 8, w - 9, h - 9),
        radius=max(10, radius - 8),
        outline=(120, 72, 28, 180),
        width=2,
    )
    shadow = Image.new("RGBA", base.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle((x0 + 10, y0 + 16, x1 + 10, y1 + 16), radius=radius, fill=(0, 0, 0, 110))
    shadow = shadow.filter(ImageFilter.GaussianBlur(18))
    out = Image.alpha_composite(base.convert("RGBA"), shadow)
    out.paste(panel, (x0, y0), panel)
    base.paste(out.convert(base.mode))


def wifi_icon(draw: ImageDraw.ImageDraw, cx: int, cy: int, scale: int, color):
    # three arcs + slash
    for i, r in enumerate((scale, int(scale * 0.68), int(scale * 0.38))):
        bbox = (cx - r, cy - r, cx + r, cy + r)
        draw.arc(bbox, start=200, end=340, fill=color, width=max(8, scale // 10))
    draw.ellipse((cx - 10, cy + scale // 5, cx + 10, cy + scale // 5 + 20), fill=color)
    # slash
    draw.line((cx - scale * 0.7, cy + scale * 0.55, cx + scale * 0.7, cy - scale * 0.75), fill=(255, 90, 70, 255), width=max(8, scale // 9))


def bell_icon(draw: ImageDraw.ImageDraw, cx: int, cy: int, scale: int, color):
    body = [
        (cx - scale * 0.42, cy - scale * 0.05),
        (cx - scale * 0.38, cy + scale * 0.38),
        (cx + scale * 0.38, cy + scale * 0.38),
        (cx + scale * 0.42, cy - scale * 0.05),
    ]
    draw.polygon(body, fill=color)
    draw.pieslice(
        (cx - scale * 0.48, cy - scale * 0.62, cx + scale * 0.48, cy + scale * 0.18),
        start=180,
        end=360,
        fill=color,
    )
    draw.ellipse((cx - 14, cy + scale * 0.38, cx + 14, cy + scale * 0.38 + 22), fill=color)
    draw.arc(
        (cx - 18, cy - scale * 0.78, cx + 18, cy - scale * 0.42),
        start=200,
        end=340,
        fill=color,
        width=8,
    )


def caption(draw: ImageDraw.ImageDraw, text: str, cx: int, y: int, size: int, fill):
    try:
        font = ImageFont.truetype("arialbd.ttf", size)
    except Exception:
        try:
            font = ImageFont.truetype("C:/Windows/Fonts/arialbd.ttf", size)
        except Exception:
            font = ImageFont.load_default()
    bbox = draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    draw.text((cx - tw // 2, y), text, font=font, fill=fill)


def tablet_box(w: int, h: int, landscape: bool):
    if landscape:
        tw = int(w * 0.46)
        th = int(h * 0.58)
        x0 = (w - tw) // 2
        y0 = int(h * 0.36)
    else:
        tw = int(w * 0.78)
        th = int(h * 0.30)
        x0 = (w - tw) // 2
        y0 = int(h * 0.52)
    return x0, y0, x0 + tw, y0 + th


def compose_screen(src: Path, kind: str, landscape: bool) -> tuple[Image.Image, float]:
    im = Image.open(src).convert("RGBA")
    w, h = im.size
    # slightly darken lower half so the tablet reads
    overlay = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    if landscape:
        od.rectangle((0, int(h * 0.28), w, h), fill=(4, 20, 36, 70))
    else:
        od.rectangle((0, int(h * 0.46), w, h), fill=(4, 20, 36, 80))
    im = Image.alpha_composite(im, overlay)

    box = tablet_box(w, h, landscape)
    wood_panel(im, box, radius=48 if landscape else 56)
    x0, y0, x1, y1 = box
    tw, th = x1 - x0, y1 - y0
    d = ImageDraw.Draw(im)
    cx = (x0 + x1) // 2
    icon_cy = y0 + int(th * 0.28)
    scale = int(min(tw, th) * 0.16)
    gold = (255, 220, 120, 255)
    if kind == "dry":
        wifi_icon(d, cx, icon_cy, scale, gold)
        caption(d, "No connection", cx, icon_cy + scale + 18, 42 if landscape else 48, (255, 244, 214, 255))
    else:
        bell_icon(d, cx, icon_cy, scale, gold)
        caption(d, "Stay in the loop", cx, icon_cy + scale + 18, 42 if landscape else 48, (255, 244, 214, 255))

    # content bottom (start of empty button band inside the tablet)
    content_bottom = (y0 + int(th * 0.58)) / h
    return im.convert("RGB"), content_bottom


def save_webp(im: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path, "WEBP", quality=88, method=6)


def make_shell_art() -> dict[str, float]:
    metrics = {}
    jobs = [
        ("loading_portrait.webp", "cove_boot_port.webp", None, False),
        ("loading_landscape.webp", "cove_boot_land.webp", None, True),
        ("loading_portrait.webp", "cove_dry_port.webp", "dry", False),
        ("loading_landscape.webp", "cove_dry_land.webp", "dry", True),
        ("loading_portrait.webp", "cove_ping_port.webp", "ping", False),
        ("loading_landscape.webp", "cove_ping_land.webp", "ping", True),
    ]
    for src_name, dst_name, kind, land in jobs:
        src = NODPI / src_name
        if kind is None:
            im = Image.open(src).convert("RGB")
            save_webp(im, NODPI / dst_name)
            im.save(PREVIEW / dst_name.replace(".webp", ".png"))
            continue
        im, bottom = compose_screen(src, kind, land)
        save_webp(im, NODPI / dst_name)
        im.save(PREVIEW / dst_name.replace(".webp", ".png"))
        key = f"{kind}_{'land' if land else 'port'}"
        metrics[key] = bottom
        print(f"{dst_name}: {im.size} cardBottom={bottom:.4f}")
    return metrics


def make_icons() -> None:
    src = Image.open(r"D:\flutter_proj\REVOLUT_Coin_Flow\assets\icon2.jpg").convert("RGBA")
    # square crop center
    w, h = src.size
    side = min(w, h)
    left = (w - side) // 2
    top = (h - side) // 2
    src = src.crop((left, top, left + side, top + side))

    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    fg_sizes = {
        "mipmap-mdpi": 108,
        "mipmap-hdpi": 162,
        "mipmap-xhdpi": 216,
        "mipmap-xxhdpi": 324,
        "mipmap-xxxhdpi": 432,
    }
    bg_color = (18, 8, 42, 255)

    for folder, size in densities.items():
        d = RES / folder
        d.mkdir(parents=True, exist_ok=True)
        ico = src.resize((size, size), Image.Resampling.LANCZOS)
        ico.save(d / "ic_launcher.png")
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
        round_img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        round_img.paste(ico, (0, 0))
        round_img.putalpha(mask)
        round_img.save(d / "ic_launcher_round.png")

    # adaptive: content in 66% safe zone of 108dp canvas
    for folder, canvas in fg_sizes.items():
        d = RES / folder
        fg = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
        inner = int(canvas * 0.66)
        art = src.resize((inner, inner), Image.Resampling.LANCZOS)
        off = (canvas - inner) // 2
        fg.paste(art, (off, off), art)
        fg.save(d / "ic_launcher_foreground.png")
        bg = Image.new("RGBA", (canvas, canvas), bg_color)
        bg.save(d / "ic_launcher_background.png")

    # xml adaptive icon
    anydpi = RES / "mipmap-anydpi-v26"
    anydpi.mkdir(parents=True, exist_ok=True)
    (anydpi / "ic_launcher.xml").write_text(
        """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
""",
        encoding="utf-8",
    )
    (anydpi / "ic_launcher_round.xml").write_text(
        (anydpi / "ic_launcher.xml").read_text(encoding="utf-8"),
        encoding="utf-8",
    )
    print("icons written")


def overlay_buttons(kind: str, landscape: bool, bottom: float) -> None:
    name = f"cove_{kind}_{'land' if landscape else 'port'}.png"
    im = Image.open(PREVIEW / name).convert("RGBA")
    w, h = im.size
    d = ImageDraw.Draw(im)
    # replay Crop-less (preview is 1:1 with source)
    card_y = int(bottom * h)
    btn_h = int(54 * (h / (1080 if landscape else 2400)) * (h / 1080 if landscape else 1))
    # use dp-ish: 54px at mdpi scaled by image
    btn_h = max(70, int(h * (0.09 if landscape else 0.045)))
    gap = int(h * 0.012)
    if kind == "dry":
        bw = int(w * (0.30 if landscape else 0.55))
        bx = (w - bw) // 2
        by = card_y + gap
        d.rounded_rectangle((bx, by, bx + bw, by + btn_h), radius=22, fill=(255, 197, 61, 255))
        caption(d, "Retry", bx + bw // 2, by + btn_h // 2 - 18, 36, (255, 255, 255, 255))
    else:
        if landscape:
            bw = int(w * 0.26)
            total = bw * 2 + 36
            x = (w - total) // 2
            by = card_y + gap
            d.rounded_rectangle((x, by, x + bw, by + btn_h), radius=22, fill=(255, 197, 61, 255))
            caption(d, "Accept", x + bw // 2, by + btn_h // 2 - 18, 32, (255, 255, 255, 255))
            x2 = x + bw + 36
            d.rounded_rectangle((x2, by, x2 + bw, by + btn_h), radius=22, fill=(14, 107, 168, 255))
            caption(d, "Skip", x2 + bw // 2, by + btn_h // 2 - 18, 32, (255, 255, 255, 255))
        else:
            bw = int(w * 0.70)
            bx = (w - bw) // 2
            by = card_y + gap
            d.rounded_rectangle((bx, by, bx + bw, by + btn_h), radius=22, fill=(255, 197, 61, 255))
            caption(d, "Accept", bx + bw // 2, by + btn_h // 2 - 18, 36, (255, 255, 255, 255))
            by2 = by + btn_h + gap
            d.rounded_rectangle((bx, by2, bx + bw, by2 + int(btn_h * 0.9)), radius=22, fill=(14, 107, 168, 255))
            caption(d, "Skip", bx + bw // 2, by2 + int(btn_h * 0.9) // 2 - 18, 34, (255, 255, 255, 255))
    out = PREVIEW / f"check_{kind}_{'land' if landscape else 'port'}.png"
    im.save(out)
    print("preview", out)


if __name__ == "__main__":
    dump_secrets()
    metrics = make_shell_art()
    make_icons()
    for kind in ("dry", "ping"):
        for land in (False, True):
            overlay_buttons(kind, land, metrics[f"{kind}_{'land' if land else 'port'}"])
    print("METRICS", metrics)
