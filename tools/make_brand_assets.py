#!/usr/bin/env python3
"""Gera os assets de marca do repositório (banner, ícone e capturas otimizadas).

Uso:
    python tools/make_brand_assets.py

Requer Pillow. Os arquivos são escritos em docs/assets/ e design/screens/.
"""

from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "docs" / "assets"
SCREENS = ROOT / "design" / "screens"

ACCENT = (252, 148, 28)
AMBER = (255, 181, 116)
BLUE = (92, 179, 255)
TEXT = (245, 247, 250)
MUTED = (155, 163, 176)
FAINT = (110, 118, 131)
BG_TOP = (10, 13, 18)
BG_BOTTOM = (23, 26, 32)

FONT_BOLD = "C:/Windows/Fonts/segoeuib.ttf"
FONT_REGULAR = "C:/Windows/Fonts/segoeui.ttf"
FONT_LIGHT = "C:/Windows/Fonts/segoeuisl.ttf"


def lerp(a: tuple[int, int, int], b: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def bar_color(distance_from_bottom: float) -> tuple[int, int, int]:
    t = distance_from_bottom / 180.0
    if t < 0.5:
        return lerp(ACCENT, AMBER, t * 2)
    return lerp(AMBER, BLUE, (t - 0.5) * 2)


def vertical_gradient(size: tuple[int, int], top, bottom) -> Image.Image:
    width, height = size
    image = Image.new("RGB", size, top)
    pixels = image.load()
    for y in range(height):
        color = lerp(top, bottom, y / max(1, height - 1))
        for x in range(width):
            pixels[x, y] = color
    return image


def add_glow(image: Image.Image, center, radius, color, alpha=90) -> None:
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    for step in range(14, 0, -1):
        r = int(radius * step / 14)
        a = int(alpha * (1 - step / 15) ** 2)
        draw.ellipse(
            [center[0] - r, center[1] - r, center[0] + r, center[1] + r],
            fill=(*color, a),
        )
    layer = layer.filter(ImageFilter.GaussianBlur(radius * 0.08))
    image.alpha_composite(layer)


def draw_visualizer(draw: ImageDraw.ImageDraw, center, base_radius, max_length, bars=48) -> None:
    cx, cy = center
    for ring_index, factor in enumerate((0.62, 0.80, 0.98)):
        r = base_radius + max_length * factor
        draw.ellipse(
            [cx - r, cy - r, cx + r, cy + r],
            outline=(*ACCENT, 34 - ring_index * 8),
            width=2,
        )
    for index in range(bars):
        angle = -90 + index * (360 / bars)
        distance = abs(((angle - 90) % 360 + 360) % 360 - 180)
        spectrum = abs(math.sin(index * 0.73 + 1.2)) * 0.55 + abs(
            math.sin(index * 0.21 + 0.4)
        ) * 0.45
        length = 18 + spectrum * max_length
        rad = math.radians(angle)
        x1 = cx + math.cos(rad) * base_radius
        y1 = cy + math.sin(rad) * base_radius
        x2 = cx + math.cos(rad) * (base_radius + length)
        y2 = cy + math.sin(rad) * (base_radius + length)
        color = bar_color(distance)
        width = 7
        draw.line([(x1, y1), (x2, y2)], fill=(*color, 255), width=width)
        draw.ellipse(
            [x2 - width / 2, y2 - width / 2, x2 + width / 2, y2 + width / 2],
            fill=(*color, 255),
        )
        draw.ellipse(
            [x1 - width / 2, y1 - width / 2, x1 + width / 2, y1 + width / 2],
            fill=(*color, 255),
        )
    # disco central
    disc = 62
    draw.ellipse(
        [cx - disc, cy - disc, cx + disc, cy + disc],
        fill=(16, 19, 25, 255),
        outline=(*ACCENT, 190),
        width=3,
    )
    triangle = [
        (cx - 14, cy - 22),
        (cx + 24, cy),
        (cx - 14, cy + 22),
    ]
    draw.polygon(triangle, fill=(*ACCENT, 255))


def make_banner() -> Image.Image:
    width, height = 1600, 560
    image = vertical_gradient((width, height), BG_TOP, BG_BOTTOM).convert("RGBA")

    add_glow(image, (1330, 470), 420, ACCENT, 60)
    add_glow(image, (1450, 80), 380, BLUE, 26)

    overlay = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)

    # linhas diagonais discretas
    for offset in range(-height, width, 90):
        draw.line([(offset, height), (offset + height, 0)], fill=(255, 255, 255, 6), width=1)

    draw_visualizer(draw, (1310, 280), 120, 185)

    font_badge = ImageFont.truetype(FONT_BOLD, 18)
    font_title = ImageFont.truetype(FONT_BOLD, 104)
    font_tagline = ImageFont.truetype(FONT_REGULAR, 30)
    font_chip = ImageFont.truetype(FONT_REGULAR, 19)
    font_small = ImageFont.truetype(FONT_REGULAR, 18)

    # selo
    badge = "OPEN SOURCE  ·  ANDROID"
    badge_box = [96, 78, 96 + draw.textlength(badge, font=font_badge) + 40, 120]
    draw.rounded_rectangle(badge_box, radius=21, fill=(252, 148, 28, 26), outline=(252, 148, 28, 120), width=1)
    draw.text((badge_box[0] + 20, badge_box[1] + 10), badge, font=font_badge, fill=(*ACCENT, 255))

    # título
    kasiel = "Kasiel"
    player = " Player"
    x = 92
    y = 150
    draw.text((x, y), kasiel, font=font_title, fill=(*TEXT, 255))
    x += draw.textlength(kasiel, font=font_title)
    draw.text((x, y), player, font=font_title, fill=(*ACCENT, 255))

    draw.text(
        (96, 300),
        "Your music. Your folders. Zero duplicates.",
        font=font_tagline,
        fill=(*MUTED, 255),
    )

    chips = ["Kotlin", "Jetpack Compose", "Media3", "2.5 MB APK"]
    chip_x = 96
    chip_y = 372
    for chip in chips:
        chip_width = draw.textlength(chip, font=font_chip) + 34
        draw.rounded_rectangle(
            [chip_x, chip_y, chip_x + chip_width, chip_y + 40],
            radius=20,
            fill=(255, 255, 255, 8),
            outline=(255, 255, 255, 28),
            width=1,
        )
        draw.text((chip_x + 17, chip_y + 8), chip, font=font_chip, fill=(*TEXT, 220))
        chip_x += chip_width + 12

    draw.text(
        (96, 482),
        "github.com/andiimdevlp/Kasiel-Player",
        font=font_small,
        fill=(*FAINT, 255),
    )

    image.alpha_composite(overlay)
    return image.convert("RGB")


def make_icon() -> Image.Image:
    size = 512
    image = vertical_gradient((size, size), (35, 41, 52), (14, 17, 22)).convert("RGBA")
    overlay = Image.new("RGBA", image.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)

    add_glow(image, (256, 430), 280, ACCENT, 70)

    heights = [86, 140, 205, 280, 205, 140, 86]
    colors = [BLUE, BLUE, AMBER, ACCENT, AMBER, BLUE, BLUE]
    bar_width = 26
    gap = 34
    total = len(heights) * bar_width + (len(heights) - 1) * gap
    start_x = (size - total) / 2 + bar_width / 2
    for index, height_value in enumerate(heights):
        x = start_x + index * (bar_width + gap)
        top = 256 - height_value / 2
        bottom = 256 + height_value / 2
        draw.rounded_rectangle(
            [x - bar_width / 2, top, x + bar_width / 2, bottom],
            radius=bar_width / 2,
            fill=(*colors[index], 255),
        )

    image.alpha_composite(overlay)

    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=112, fill=255)
    result = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    result.paste(image, (0, 0), mask)
    return result


def optimize_screenshots() -> None:
    if not SCREENS.exists():
        return
    for path in sorted(SCREENS.glob("*.png")):
        with Image.open(path) as image:
            if image.width <= 720:
                continue
            ratio = 720 / image.width
            resized = image.resize(
                (720, round(image.height * ratio)),
                Image.Resampling.LANCZOS,
            )
            resized.save(path, format="PNG", optimize=True)
            print(f"screenshot: {path.name} -> {resized.width}x{resized.height}")


def main() -> None:
    ASSETS.mkdir(parents=True, exist_ok=True)
    banner = make_banner()
    banner.save(ASSETS / "banner.png", optimize=True)
    print(f"banner: {banner.size} -> {ASSETS / 'banner.png'}")
    icon = make_icon()
    icon.save(ASSETS / "icon.png", optimize=True)
    print(f"icon: {icon.size} -> {ASSETS / 'icon.png'}")
    optimize_screenshots()


if __name__ == "__main__":
    main()
