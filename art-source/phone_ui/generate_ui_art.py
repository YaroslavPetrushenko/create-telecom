"""Create-style GUI art for the smartphone interface.

Palette and chunky pixel treatment follow the author's block textures:
brass frames (#cea05a / #f7cb6c / #ffeb8c), dark-slate screens (#1e2228 /
#111418) and teal display pixels (#35e0d0 / #35d0ba).

Outputs to src/main/resources/assets/createtelecom/textures/gui/:
  phone_frame.png     480x1008  (240x504 pixel art upscaled 2x)
  phone_wallpaper.png  448x956  (112x239 pixel art upscaled 4x)
  phone_ui_calls/chat/settings/wifi.png  96x96 (16x16 pixel art upscaled 6x)
  phone_ui_back.png / phone_ui_send.png   48x48 (16x16 pixel art upscaled 3x)
  phone_ui_wifi_status.png                32x32 (16x16 pixel art upscaled 2x)

Run from the repository root:
    python art-source/phone_ui/generate_ui_art.py
"""
from __future__ import annotations

import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/createtelecom/textures/gui"

# ---- author palette ----------------------------------------------------
DEEP = (89, 36, 36, 255)       # #592424
BR_D = (114, 71, 49, 255)      # #724731
BR_S = (158, 105, 71, 255)     # #9e6947
BR = (206, 160, 90, 255)       # #cea05a
BR_L = (247, 203, 108, 255)    # #f7cb6c
BR_H = (255, 235, 140, 255)    # #ffeb8c
GOLD = (228, 183, 99, 255)     # #e4b763
SLATE = (30, 34, 40, 255)      # #1e2228
SLATE_L = (58, 65, 75, 255)    # #3a414b
BLACK = (0, 0, 0, 255)
DARK = (17, 20, 24, 255)       # #111418
TEAL = (53, 224, 208, 255)     # #35e0d0
TEAL_D = (53, 208, 186, 255)   # #35d0ba
TEAL_G = (31, 157, 77, 255)    # green dark -> maybe for cursors
TEAL_W = (223, 247, 242, 255)  # #dff7f2
GREEN = (57, 255, 106, 255)
AMBER = (255, 176, 32, 255)
RED = (255, 59, 48, 255)
GREY = (200, 205, 212, 255)
WOOD1 = (58, 36, 17, 255)
WOOD2 = (73, 47, 23, 255)
WOOD3 = (48, 30, 14, 255)
WOOD4 = (79, 50, 24, 255)


def put(im, x, y, color):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), color)


def rect(im, x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(im, x, y, color)


# ---- phone shell -------------------------------------------------------

def rounded_mask(size, box, radius):
    w, h = size
    ss = 4
    m = Image.new("L", (w * ss, h * ss), 0)
    ImageDraw.Draw(m).rounded_rectangle(
        tuple(int(v * ss) for v in box), radius=int(radius * ss), fill=255
    )
    return np.array(m.resize((w, h), Image.Resampling.LANCZOS)) > 127


def build_frame():
    W, H = 240, 504
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    arr = np.zeros((H, W, 4), dtype=np.uint8)
    # coordinates are inclusive boxes in the helper below
    outer = rounded_mask((W, H), (0, 0, W - 1, H - 1), 26)
    brass_outer = rounded_mask((W, H), (2, 2, W - 3, H - 3), 24)
    casing = rounded_mask((W, H), (6, 6, W - 7, H - 7), 20)
    trim = rounded_mask((W, H), (6, 11, W - 7, H - 14), 16)
    hole = rounded_mask((W, H), (8, 13, W - 9, H - 14), 16)

    yy, xx = np.mgrid[0:H, 0:W]
    # outer dark rim
    arr[outer] = DEEP
    # brass ring: lit from top-left, shaded bottom-right
    ring = brass_outer & ~casing
    for y in range(H):
        for x in range(W):
            if not ring[y, x]:
                continue
            lit = (x + y) < 230
            bright = (x + y) < 80 or (y < 8 and x < 220) or (x < 8 and y < 220)
            if (x > W - 9 or y > H - 9):
                c = BR_D
            elif bright:
                c = BR_H if (x + y) < 62 or y < 4 else BR_L
            elif lit:
                c = BR_L if (x < 90 or y < 90) else BR
            elif (x + y) > (W + H - 150):
                c = BR_D
            elif (x > W - 60 or y > H - 60):
                c = BR_S
            else:
                c = BR
            arr[y, x] = c
    # outer dark pixels at corners / edges
    arr[outer & ~brass_outer] = DEEP
    # wood casing ring
    wood = casing & ~hole
    for y in range(H):
        band = ((y - 6) // 5) % 2
        base = WOOD2 if band == 0 else WOOD1
        for x in range(W):
            if not wood[y, x]:
                continue
            c = base
            if (y - 6) % 5 == 4:
                c = WOOD3
            elif x < 9:
                c = WOOD4 if band == 0 else WOOD2
            elif x > W - 10:
                c = WOOD3
            arr[y, x] = c
    # brass rivets on the wood rim (corners + top/bottom centre)
    for (rx, ry) in ((18, 20), (W - 19, 20), (18, H - 21), (W - 19, H - 21),
                     (W // 2, 20), (W // 2, H - 21)):
        arr[ry, rx] = BR_H
        arr[ry + 1, rx] = BR_D
        arr[ry, rx + 1] = BR
    # dark inner trim around the screen (brass dark + deep brown)
    trim_ring = trim & ~hole
    arr[trim_ring] = BR_D
    # top-left highlight on trim
    for x in range(30, W - 30):
        if trim_ring[15, x]:
            arr[15, x] = BR_S
    # clear the screen hole completely
    arr[hole] = (0, 0, 0, 0)
    # small speaker slit near the top of the casing
    for x in range(W // 2 - 10, W // 2 + 10, 2):
        arr[10, x] = BLACK
    arr[10, W // 2 - 11] = BR_D
    arr[10, W // 2 + 10] = BR_D
    img = Image.fromarray(arr, "RGBA")
    return img.resize((480, 1008), Image.Resampling.NEAREST)


# ---- wallpaper ---------------------------------------------------------

def build_wallpaper():
    W, H = 112, 239
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # dark slate sky with ordered dithering towards dark green horizon glow
    bayer = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0
    for y in range(0, 128):
        t = y / 127.0
        for x in range(W):
            threshold = bayer[y % 4, x % 4]
            if t < 0.55:
                # #111418 -> #1e2228
                c = SLATE if threshold < (t / 0.55) else DARK
            else:
                # #1e2228 -> #2e3a33
                c = (46, 58, 51, 255) if threshold < ((t - 0.55) / 0.45) * 0.8 else SLATE
            put(img, x, y, c)
    # brass pixel moon high on the right
    moon = ["..####..", ".######.", "########", "########", "########", "########", ".######.", "..####.."]
    for j, row in enumerate(moon):
        for i, ch in enumerate(row):
            if ch == "#":
                put(img, 86 + i, 22 + j, BR_H if (i + j) < 6 else GOLD)
    # handful of dim pixel stars
    for (sx, sy) in ((12, 26), (22, 48), (36, 18), (50, 58), (66, 34), (24, 76), (70, 74), (8, 96), (98, 60)):
        put(img, sx, sy, SLATE_L)
    # far mountain range (dark green-grey with teal-lit ridges)
    d.polygon([(0, 112), (10, 104), (20, 92), (30, 102), (44, 86), (56, 100), (68, 90),
               (82, 108), (94, 94), (104, 104), (111, 100), (111, 150), (0, 150)], fill=(46, 58, 51, 255))
    # snow/ridge pixels
    for (x0, y0, x1, y1) in ((20, 92, 27, 99), (44, 86, 52, 95), (68, 90, 76, 99), (94, 94, 100, 101)):
        for i in range(x1 - x0 + 1):
            xx = x0 + i
            yy = y0 + int(i * (y1 - y0) / max(1, x1 - x0))
            put(img, xx, yy, TEAL if i % 3 else TEAL_W)
            if xx + 1 < W and yy + 1 < H:
                put(img, xx + 1, yy + 1, SLATE_L)
    # nearer dark ridge
    d.polygon([(0, 128), (14, 118), (28, 130), (42, 112), (58, 130), (74, 116), (90, 132),
               (102, 122), (111, 128), (111, 200), (0, 200)], fill=(17, 20, 24, 255))
    for (x0, y0, x1, y1) in ((42, 112, 51, 120), (74, 116, 82, 124)):
        for i in range(x1 - x0 + 1):
            put(img, x0 + i, y0 + int(i * (y1 - y0) / max(1, x1 - x0)), TEAL_D)
    # ground: dark slate bands with sparse teal signal dots
    for y in range(128, H):
        band = ((y - 128) // 11) % 2
        for x in range(W):
            c = DARK if band == 0 else SLATE
            if band == 1 and (x + y) % 7 == 0:
                c = (24, 30, 34, 255)
            put(img, x, y, c)
    for (gx, gy) in ((16, 160), (96, 178), (22, 208), (90, 220)):
        put(img, gx, gy, TEAL_D)
    # transparent rounded corners
    mask = rounded_mask((W, H), (0, 0, W - 1, H - 1), 8)
    arr = np.array(img)
    arr[~mask] = (0, 0, 0, 0)
    return Image.fromarray(arr, "RGBA").resize((448, 956), Image.Resampling.NEAREST)


# ---- app icons ---------------------------------------------------------

GLYPH_CALLS = [
    "..++......",
    ".+###.....",
    ".####.....",
    "..###.....",
    "..####....",
    "...###....",
    "....###...",
    "....+###..",
    ".....###+.",
    "......++..",
]
GLYPH_CHAT = [
    ".++++++++.",
    "+########+",
    "+########+",
    "+########+",
    "+########+",
    "+########+",
    ".########.",
    "..###.....",
    "..##......",
    "..#.......",
]
GLYPH_SETTINGS = [
    "..+#..#+..",
    ".+######+.",
    ".+##++##+.",
    "+##+..+##+",
    "+#+....+#+",
    "+#+....+#+",
    "+##+..+##+",
    ".+##++##+.",
    ".+######+.",
    "..+#..#+..",
]
GLYPH_WIFI = [
    "...####...",
    ".##....##.",
    "#........#",
    "...####...",
    "..#....#..",
    ".#......#.",
    "....##....",
    "...####...",
    "....##....",
    "..........",
]


def wifi_glyph():
    rows = []
    cx, cy = 5.0, 8.2
    for y in range(10):
        row = ""
        for x in range(10):
            dx = x + 0.5 - cx
            dy = y + 0.5 - cy
            r = math.hypot(dx, dy)
            on = False
            hi = False
            if r <= 1.35:
                on = True
                hi = r <= 0.8
            elif dy < 0:
                theta = math.degrees(math.atan2(abs(dx), -dy))
                if theta <= 43:
                    if 2.6 <= r <= 3.7 or 5.1 <= r <= 6.2:
                        on = True
                        hi = theta < 22
            row = row + ("+" if hi else ("#" if on else "."))
        rows.append(row)
    return rows


def build_app_icon(glyph, main_color, hi_color):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, 15, 15), radius=3, fill=DEEP)
    d.rounded_rectangle((1, 1, 14, 14), radius=2, fill=BR)
    d.rounded_rectangle((2, 2, 13, 13), radius=2, fill=BR_D)
    d.rounded_rectangle((3, 3, 12, 12), radius=1, fill=SLATE)
    # brass frame highlights (top/left) and soft inner corners
    for x in range(3, 12):
        put(im, x, 1, BR_H if x < 9 else BR_L)
    for y in range(3, 12):
        put(im, 1, y, BR_L if y < 8 else BR)
    for y in range(3, 13):
        put(im, 14, y, BR_D)
    for x in range(3, 13):
        put(im, x, 14, BR_D)
    # inner dark bevel
    for x in range(4, 12):
        put(im, x, 3, BLACK if (x % 2 == 0) else SLATE)
    for y in range(4, 12):
        put(im, 3, y, BLACK if (y % 2 == 0) else SLATE)
    # glyph 10x10 at (3,3)
    for j, row in enumerate(glyph):
        assert len(row) == 10, (row, len(row))
        for i, ch in enumerate(row):
            if ch == "#":
                put(im, 3 + i, 3 + j, main_color)
            elif ch == "+":
                put(im, 3 + i, 3 + j, hi_color)
    return im.resize((96, 96), Image.Resampling.NEAREST)


def arrow_rows():
    left = [
        "................",
        ".......##.......",
        "......###.......",
        ".....####.......",
        "....#####.......",
        "...######.......",
        "..#######.......",
        "..##############",
        "..##############",
        "..#######.......",
        "...######.......",
        "....#####.......",
        ".....####.......",
        "......###.......",
        ".......##.......",
        "................",
    ]
    right = [row[::-1] for row in left]
    return left, right


def build_arrow(rows):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == "#":
                color = BR_H if (x + y) % 3 else BR_L
                put(im, x, y, color)
    return im.resize((48, 48), Image.Resampling.NEAREST)


def build_wifi_status():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    cx, cy = 8.0, 13.2
    for y in range(16):
        for x in range(16):
            dx = x + 0.5 - cx
            dy = y + 0.5 - cy
            r = math.hypot(dx, dy)
            color = None
            if r <= 2.0:
                color = TEAL_W
            elif dy < 0:
                theta = math.degrees(math.atan2(abs(dx), -dy))
                if theta <= 45:
                    if 4.2 <= r <= 5.6 or 8.0 <= r <= 9.4:
                        color = TEAL if theta > 20 else TEAL_W
            if color:
                put(im, x, y, color)
    return im.resize((32, 32), Image.Resampling.NEAREST)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    images = {
        "phone_frame.png": build_frame(),
        "phone_wallpaper.png": build_wallpaper(),
        "phone_ui_calls.png": build_app_icon(GLYPH_CALLS, TEAL, TEAL_W),
        "phone_ui_chat.png": build_app_icon(GLYPH_CHAT, BR_L, BR_H),
        "phone_ui_settings.png": build_app_icon(GLYPH_SETTINGS, GREY, TEAL_W),
        "phone_ui_wifi.png": build_app_icon(GLYPH_WIFI, TEAL, TEAL_W),
        "phone_ui_back.png": build_arrow(arrow_rows()[0]),
        "phone_ui_send.png": build_arrow(arrow_rows()[1]),
        "phone_ui_wifi_status.png": build_wifi_status(),
    }
    for name, img in images.items():
        img.save(OUT / name)
        print(f"{name}  {img.width}x{img.height}")


if __name__ == "__main__":
    main()
