"""16x16 pixel-art item icons for Create: Telecom's upgrades and 2G-6G modules.

Run from the repository root:
    python art-source/item_icons/generate_item_icons.py

Writes the 13 icons into src/main/resources/assets/createtelecom/textures/item/
and a labelled preview sheet to docs/screenshots/item_icons_v1.png.
"""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
TEX_DIR = ROOT / "src/main/resources/assets/createtelecom/textures/item"
SHEET = ROOT / "docs/screenshots/item_icons_v1.png"

# ---- palette (matches the new phone / SIM and Create's brass + teal) ----
K = (30, 34, 40, 255)              # #1e2228 dark slate
BRASS = (206, 160, 90, 255)        # #cea05a
BRASS_HI = (255, 235, 140, 255)    # #ffeb8c
BRASS_DARK = (114, 71, 49, 255)    # #724731
BRASS_SH = (158, 105, 71, 255)     # #9e6947
BRASS_DEEP = (89, 36, 36, 255)     # #592424
TEAL = (53, 224, 208, 255)         # #35e0d0
TEAL_HI = (223, 247, 242, 255)     # #dff7f2
TEAL_DARK = (46, 58, 51, 255)      # #2e3a33
TEAL_DEEP = (17, 20, 24, 255)      # #111418
STEEL = (200, 205, 212, 255)       # #c8cdd4
STEEL_HI = (223, 247, 242, 255)
STEEL_DARK = (58, 65, 75, 255)     # #3a414b
NAVY = (30, 34, 40, 255)
NAVY_HI = (58, 65, 75, 255)
GREEN = (57, 255, 106, 255)        # #39ff6a
GREEN_HI = (223, 247, 242, 255)
GREEN_DARK = (31, 157, 77, 255)    # #1f9d4d
BLUE = (0, 85, 255, 255)           # #0055ff
GOLD_TXT = (255, 235, 140, 255)

GEN_TEXT = {
    2: STEEL,
    3: GREEN,
    4: TEAL,
    5: (255, 176, 32, 255),
    6: BRASS_HI,
}

FONT = {
    "2": ["111", "001", "111", "100", "111"],
    "3": ["111", "001", "111", "001", "111"],
    "4": ["101", "101", "111", "001", "001"],
    "5": ["111", "100", "111", "001", "111"],
    "6": ["111", "100", "111", "101", "111"],
    "G": ["111", "100", "101", "101", "111"],
}


def new():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(im, x, y, color):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), color)


def rect(im, x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(im, x, y, color)


def hline(im, x0, x1, y, color):
    for x in range(x0, x1 + 1):
        put(im, x, y, color)


def vline(im, x, y0, y1, color):
    for y in range(y0, y1 + 1):
        put(im, x, y, color)


def text(im, x, y, s, color):
    cx = x
    for ch in s:
        rows = FONT[ch]
        for j, row in enumerate(rows):
            for i, bit in enumerate(row):
                if bit == "1":
                    put(im, cx + i, y + j, color)
        cx += 4  # 3 px glyph + 1 px gap


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (255,)


# --------------------------------------------------------------------------

def antenna_upgrade():
    im = new()
    # mast outline + brass pole
    rect(im, 6, 4, 9, 10, K)
    vline(im, 7, 5, 10, BRASS_HI)
    vline(im, 8, 5, 10, BRASS)
    put(im, 8, 9, BRASS_SH)
    # base
    rect(im, 4, 11, 11, 13, K)
    rect(im, 5, 11, 10, 12, BRASS)
    hline(im, 5, 10, 11, BRASS_HI)
    hline(im, 5, 10, 12, BRASS_SH)
    put(im, 5, 12, BRASS_DARK)
    put(im, 10, 12, BRASS_DARK)
    rect(im, 3, 13, 12, 14, K)
    hline(im, 4, 11, 13, BRASS_SH)
    # teal emitter bulb
    for (x, y) in [(7, 1), (8, 1), (6, 2), (9, 2), (6, 3), (9, 3), (7, 4), (8, 4),
                   (7, 0), (8, 0)]:
        put(im, x, y, K)
    for (x, y) in [(7, 2), (8, 2), (7, 3), (8, 3), (7, 1), (8, 1)]:
        put(im, x, y, TEAL)
    put(im, 7, 1, TEAL_HI)
    put(im, 7, 2, TEAL_HI)
    put(im, 8, 3, TEAL_DARK)
    # radio waves left / right
    wave = [(5, 0), (4, 1), (3, 2), (2, 3), (1, 4), (1, 5), (2, 6), (3, 7), (4, 8)]
    for (x, y) in wave:
        color = TEAL_HI if y <= 2 else TEAL
        put(im, x, y, color)
        put(im, 15 - x, y, color)
    return im


def amplifier_upgrade():
    im = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.5:
                continue
            if d > 6.5:
                put(im, x, y, K)
            elif d > 5.4:
                color = BRASS_HI if (x + y) < 10 else (BRASS if (x + y) < 17 else BRASS_SH)
                put(im, x, y, color)
            elif d > 4.8:
                put(im, x, y, BRASS_DARK)
            else:
                put(im, x, y, NAVY_HI if (x + y) < 10 else NAVY)
    # lightning bolt
    bolt = [
        (9, 3), (10, 3),
        (8, 4), (9, 4),
        (7, 5), (8, 5),
        (6, 6), (7, 6), (8, 6), (9, 6), (10, 6),
        (8, 7), (9, 7),
        (7, 8), (8, 8),
        (6, 9), (7, 9),
        (5, 10), (6, 10),
    ]
    for (x, y) in bolt:
        put(im, x, y, BRASS)
    for (x, y) in [(9, 3), (8, 4), (7, 5), (6, 6), (8, 7), (7, 8), (6, 9)]:
        put(im, x, y, BRASS_HI)
    for (x, y) in [(10, 6), (9, 7), (5, 10)]:
        put(im, x, y, BRASS_DARK)
    put(im, 6, 6, BRASS_HI)
    put(im, 5, 10, (255, 176, 32, 255))
    return im


def server_upgrade():
    im = new()
    # server rack
    rect(im, 2, 2, 9, 13, K)
    rect(im, 3, 3, 8, 12, NAVY_HI)
    vline(im, 8, 3, 12, K)
    hline(im, 3, 8, 8, K)
    # top bay
    rect(im, 4, 4, 6, 4, TEAL_DEEP)
    rect(im, 4, 4, 4, 5, GREEN)
    put(im, 4, 4, GREEN_HI)
    for y in (4, 6):
        hline(im, 5, 7, y, TEAL_DARK if y == 4 else STEEL_DARK)
    put(im, 4, 6, GREEN_DARK)
    # bottom bay
    rect(im, 4, 9, 6, 9, TEAL_DEEP)
    rect(im, 4, 9, 4, 10, TEAL_HI)
    put(im, 4, 10, TEAL)
    for y in (9, 11):
        hline(im, 5, 7, y, TEAL_DARK if y == 9 else STEEL_DARK)
    # brass upward arrow
    arrow = [
        (12, 2, BRASS_HI),
        (11, 3, BRASS_HI), (12, 3, BRASS_HI), (13, 3, BRASS),
        (10, 4, BRASS_HI), (11, 4, BRASS_HI), (12, 4, BRASS), (13, 4, BRASS), (14, 4, BRASS_DARK),
        (10, 5, BRASS), (11, 5, BRASS), (12, 5, BRASS), (13, 5, BRASS_SH), (14, 5, BRASS_DARK),
    ]
    for (x, y, c) in arrow:
        put(im, x, y, c)
    for y in range(6, 13):
        put(im, 11, y, BRASS_HI)
        put(im, 12, y, BRASS)
        put(im, 13, y, BRASS_DARK)
    return im


def network_module(gen: int):
    im = new()
    corner_cut = {(2, 2), (13, 2), (2, 12), (13, 12)}

    def inside(x, y):
        return 2 <= x <= 13 and 2 <= y <= 12 and (x, y) not in corner_cut

    for y in range(2, 13):
        for x in range(2, 14):
            if not inside(x, y):
                continue
            border = any(not inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if border:
                if y == 2 and x <= 10 and x >= 4:
                    color = BRASS_HI if x <= 8 else BRASS
                elif x == 2 and y < 11:
                    color = BRASS if y < 9 else BRASS_DARK
                else:
                    color = BRASS_DARK
                put(im, x, y, color)
            else:
                put(im, x, y, K)
    # deep-brown outer corners
    for (x, y) in ((13, 2), (2, 12), (13, 12)):
        put(im, x, y, BRASS_DEEP)
    # brass antenna stub on top
    put(im, 11, 0, BRASS_HI)
    put(im, 12, 0, BRASS_SH)
    put(im, 11, 1, BRASS)
    put(im, 12, 1, BRASS_DARK)
    # top strip in the generation accent
    accent = GEN_TEXT[gen]
    hline(im, 3, 11, 3, accent)
    put(im, 11, 3, teal_light(accent))
    # display
    rect(im, 3, 4, 12, 10, (0, 0, 0, 255))
    text(im, 4, 5, f"{gen}G", accent)
    put(im, 11, 10, K)
    # gold edge connector
    for x in (3, 5, 7, 9, 11):
        put(im, x, 13, BRASS_HI)
        put(im, x, 14, BRASS_SH)
    return im


def teal_light(c):
    return tuple(min(255, int(v * 0.5 + 128)) for v in c[:3]) + (255,)


def phone_module(gen: int):
    im = new()
    cut = {(3, 2), (12, 2), (3, 13), (12, 13), (11, 2), (12, 3)}

    def inside(x, y):
        return 3 <= x <= 12 and 2 <= y <= 13 and (x, y) not in cut

    for y in range(2, 14):
        for x in range(3, 13):
            if not inside(x, y):
                continue
            border = any(not inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if border:
                if y == 2 and x <= 10:
                    color = BRASS_HI if x <= 8 else BRASS
                elif x == 3 and y < 12:
                    color = BRASS if y < 10 else BRASS_DARK
                else:
                    color = BRASS_DARK
                put(im, x, y, color)
            else:
                put(im, x, y, K)
    for (x, y) in ((12, 2), (3, 13), (12, 13)):
        put(im, x, y, BRASS_DEEP)
    # brass contact pad at the top (two-pad chip)
    rect(im, 5, 3, 10, 5, BRASS)
    hline(im, 5, 10, 3, BRASS_HI)
    hline(im, 5, 10, 5, BRASS_DARK)
    vline(im, 7, 4, 4, BRASS_HI)
    vline(im, 8, 4, 4, BRASS_SH)
    put(im, 5, 3, BRASS_HI)
    put(im, 10, 5, BRASS_DARK)
    # generation badge
    accent = GEN_TEXT[gen]
    rect(im, 4, 6, 11, 12, (0, 0, 0, 255))
    text(im, 4, 7, f"{gen}G", accent)
    put(im, 4, 7, teal_light(accent))
    return im


# --------------------------------------------------------------------------

ICONS = [
    ("antenna_upgrade", "Улучшение антенны", antenna_upgrade),
    ("amplifier_upgrade", "Усилитель сигнала", amplifier_upgrade),
    ("server_upgrade", "Улучшение сервера", server_upgrade),
] + [(f"network_module_{g}g", f"Модуль сети {g}G", lambda g=g: network_module(g)) for g in range(2, 7)] \
  + [(f"phone_module_{g}g", f"Модуль телефона {g}G", lambda g=g: phone_module(g)) for g in range(2, 7)]


def build_sheet(paths):
    scale = 7
    cell_w, cell_h = 150, 162
    cols = 4
    rows = (len(ICONS) + cols - 1) // cols
    W = cols * cell_w + 24
    H = rows * cell_h + 64
    sheet = Image.new("RGB", (W, H), (14, 24, 32))
    d = ImageDraw.Draw(sheet)
    font = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 15)
    font_small = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 12)
    title_font = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 20)
    d.text((24, 16), "Create: Telecom — иконки предметов v1", font=title_font, fill=(240, 250, 252))
    for i, ((name, label, _), im) in enumerate(zip(ICONS, paths)):
        col, row = i % cols, i // cols
        cx = 24 + col * cell_w
        cy = 58 + row * cell_h
        # checker-ish tile background
        d.rounded_rectangle((cx, cy, cx + 112, cy + 112), radius=14, fill=(24, 38, 50), outline=(46, 72, 88), width=1)
        big = im.resize((112, 112), Image.Resampling.NEAREST)
        sheet.paste(big, (cx, cy), big)
        d.text((cx + 56, cy + 118), label, font=font, fill=(222, 236, 244), anchor="ma")
        d.text((cx + 56, cy + 135), name, font=font_small, fill=(125, 155, 170), anchor="ma")
    sheet.save(SHEET)
    return sheet


def main():
    TEX_DIR.mkdir(parents=True, exist_ok=True)
    SHEET.parent.mkdir(parents=True, exist_ok=True)
    paths = []
    for name, label, fn in ICONS:
        im = fn()
        assert im.size == (16, 16), name
        out = TEX_DIR / f"{name}.png"
        im.save(out)
        paths.append(im)
        print(f"{out.relative_to(ROOT)}  {label}")
    build_sheet(paths)
    print(f"{SHEET.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
