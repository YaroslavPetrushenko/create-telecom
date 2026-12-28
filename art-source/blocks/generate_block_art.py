"""Create-style block art for the fibre pole and the home computer.

Generates the runtime assets directly:
  src/main/resources/assets/createtelecom/textures/block/fiber_pole.png
  src/main/resources/assets/createtelecom/textures/block/home_computer.png
  src/main/resources/assets/createtelecom/models/block/fiber_pole.json
  src/main/resources/assets/createtelecom/models/block/home_computer.json
  docs/screenshots/blocks_v1.png  (isometric preview sheet)

Run from the repository root:
    python art-source/blocks/generate_block_art.py
"""
from __future__ import annotations

import json
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
SHEET = ROOT / "docs/screenshots/blocks_v1.png"
TEX_DIR = ROOT / "src/main/resources/assets/createtelecom/textures/block"
MODEL_DIR = ROOT / "src/main/resources/assets/createtelecom/models/block"

C = lambda r, g, b, a=255: (r, g, b, a)


def px(im: Image.Image, x: int, y: int, color):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), color)


def rect(im, x0, y0, x1, y1, color):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(im, x, y, color)


def line_v(im, x, y0, y1, color):
    for y in range(y0, y1 + 1):
        px(im, x, y, color)


def line_h(im, x0, x1, y, color):
    for x in range(x0, x1 + 1):
        px(im, x, y, color)


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(len(a)))


# =====================================================================
#  FIBER POLE — 32x32 atlas
# =====================================================================
FP_WOOD = (0, 0, 8, 16)
FP_BRASS = (8, 0, 16, 16)
FP_BASE = (16, 0, 24, 8)
FP_CERAMIC = (24, 0, 32, 8)
FP_RELAY = (16, 8, 24, 16)
FP_PANEL = (24, 8, 32, 16)
FP_FIBRE = (16, 16, 24, 24)


def paint_fiber_pole_atlas() -> Image.Image:
    """Simple 32x32 atlas in the author's palette: brass, wood planks, slate, teal LEDs."""
    K = (30, 34, 40, 255)
    KL = (58, 65, 75, 255)
    DK = (17, 20, 24, 255)
    BK = (0, 0, 0, 255)
    BR = (206, 160, 90, 255)
    BL = (247, 203, 108, 255)
    BH = (255, 235, 140, 255)
    BG = (228, 183, 99, 255)
    BD = (114, 71, 49, 255)
    BS = (158, 105, 71, 255)
    BX = (89, 36, 36, 255)
    T = (53, 224, 208, 255)
    TD = (53, 208, 186, 255)
    TG = (46, 58, 51, 255)
    TW = (223, 247, 242, 255)
    GR = (57, 255, 106, 255)
    GN = (31, 157, 77, 255)
    AM = (255, 176, 32, 255)
    RD = (255, 59, 48, 255)
    W1 = (58, 36, 17, 255)
    W2 = (73, 47, 23, 255)
    W3 = (48, 30, 14, 255)
    W4 = (79, 50, 24, 255)
    W5 = (90, 62, 30, 255)

    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    # wood planks (8x16 at 0,0): flat bands, no speckles
    bands = [[W4, W5, W2, W1], [W2, W4, W1, W3]]
    for y in range(16):
        for x in range(8):
            c = bands[(y // 4) % 2][y % 4]
            if x == 7 and y % 4 < 3:
                c = W3
            px(im, x, y, c)
    # brass plate (8x16 at 8,0)
    for y in range(16):
        for x in range(8):
            if y == 0:
                c = BH if x < 6 else BL
            elif y == 1:
                c = BL
            elif y == 14:
                c = BS
            elif y == 15:
                c = BD
            elif y == 7:
                c = BD
            elif y == 8:
                c = BG
            elif x == 0:
                c = BH if y < 8 else BL
            elif x == 7:
                c = BD
            elif x == 6:
                c = BS
            else:
                c = BR
            px(im, 8 + x, y, c)
    for (rx, ry) in ((2, 3), (5, 3), (2, 11), (5, 11)):
        px(im, 8 + rx, ry, BD)
        px(im, 8 + rx, ry - 1, BH)
    # dark iron plate (8x8 at 16,0): flat slate + brass rivets
    rect(im, 16, 0, 23, 7, K)
    line_h(im, 16, 23, 0, KL)
    line_v(im, 16, 0, 7, KL)
    line_h(im, 16, 23, 7, DK)
    line_v(im, 23, 0, 7, DK)
    for (rx, ry) in ((2, 2), (5, 2), (2, 5), (5, 5)):
        px(im, 16 + rx, ry, BH)
        px(im, 16 + rx + 1, ry + 1, BD)
    # ceramic insulator (8x8 at 24,0): bright cap + teal band + brass base
    for y in range(8):
        for x in range(8):
            if y == 0:
                c = BX if x in (0, 7) else BD
            elif y == 1:
                c = BH if x in (0, 7) else BL
            elif y == 2:
                c = BL if x < 6 else BS
            elif y == 3:
                c = T if x < 7 else TD
            elif y == 4:
                c = TD if x < 7 else TG
            elif y == 5:
                c = BL if x < 6 else BD
            elif y == 6:
                c = BG if x < 6 else BS
            else:
                c = BX if x in (0, 7) else BD
            px(im, 24 + x, y, c)
    # relay body (8x8 at 16,8): flat slate + brass screws
    rect(im, 16, 8, 23, 15, K)
    line_h(im, 16, 23, 8, KL)
    line_v(im, 16, 8, 15, KL)
    line_h(im, 16, 23, 15, DK)
    line_v(im, 23, 8, 15, DK)
    for (rx, ry) in ((1, 1), (6, 1), (1, 6), (6, 6)):
        px(im, 16 + rx, 8 + ry, BR)
        px(im, 16 + rx + (1 if rx < 4 else -1), 8 + ry + (1 if ry < 4 else -1), BD)
    # relay front panel (8x8 at 24,8): bold LED blocks like the server panel
    rect(im, 24, 8, 31, 15, K)
    line_h(im, 24, 31, 8, KL)
    line_v(im, 24, 8, 15, KL)
    line_h(im, 24, 31, 15, DK)
    line_v(im, 31, 8, 15, DK)
    rect(im, 26, 10, 27, 11, T)
    px(im, 26, 10, TW)
    px(im, 27, 11, TD)
    rect(im, 29, 10, 30, 11, GR)
    px(im, 29, 10, TW)
    px(im, 30, 11, GN)
    rect(im, 26, 13, 27, 14, AM)
    px(im, 27, 14, BG)
    px(im, 29, 13, BK)
    px(im, 30, 13, RD)
    px(im, 29, 14, T)
    px(im, 30, 14, BR)
    # fibre spool (8x8 at 16,16): simple teal bands
    rect(im, 16, 16, 23, 23, T)
    line_h(im, 16, 23, 16, K)
    line_h(im, 16, 23, 23, K)
    line_v(im, 16, 16, 23, KL)
    line_v(im, 23, 16, 23, DK)
    line_h(im, 17, 22, 17, TW)
    line_h(im, 17, 22, 18, T)
    line_h(im, 17, 22, 19, TD)
    line_h(im, 17, 22, 20, TD)
    line_h(im, 17, 22, 21, T)
    line_h(im, 17, 22, 22, TG)
    return im


def fp_uv(region):
    x0, y0, x1, y1 = region
    return [round(x0 / 2.0, 4), round(y0 / 2.0, 4), round(x1 / 2.0, 4), round(y1 / 2.0, 4)]


def make_face(uv, tex="#0"):
    return {"uv": uv, "texture": tex}


def make_box(frm, to, mat_uv, overrides=None, omitted=()):
    faces = {}
    for face in ("north", "east", "south", "west", "up", "down"):
        if face in omitted:
            continue
        uv = (overrides or {}).get(face, mat_uv)
        faces[face] = make_face(uv)
    return {"from": list(frm), "to": list(to), "faces": faces}


def build_fiber_pole_model():
    mats = {
        "wood": fp_uv(FP_WOOD), "brass": fp_uv(FP_BRASS), "base": fp_uv(FP_BASE),
        "ceramic": fp_uv(FP_CERAMIC), "relay": fp_uv(FP_RELAY), "panel": fp_uv(FP_PANEL),
        "fibre": fp_uv(FP_FIBRE),
    }
    return {
        "parent": "minecraft:block/block",
        "textures": {"0": "createtelecom:block/fiber_pole", "particle": "createtelecom:block/fiber_pole"},
        "elements": [
            make_box((5.5, 0, 5.5), (10.5, 2.6, 10.5), mats["base"]),
            make_box((6.5, 2.4, 6.5), (9.5, 16, 9.5), mats["wood"]),
            make_box((6.1, 4.2, 6.1), (9.9, 5.4, 9.9), mats["brass"]),
            make_box((6.0, 7.2, 6.0), (10.0, 8.4, 10.0), mats["fibre"]),
            make_box((6.1, 9.2, 9.2), (9.9, 12.4, 11.3), mats["relay"],
                     {"south": mats["panel"]}),
            make_box((2.0, 13.5, 7.0), (14.0, 14.8, 9.0), mats["wood"]),
            make_box((1.8, 14.8, 7.3), (3.2, 16.0, 8.7), mats["ceramic"]),
            make_box((12.8, 14.8, 7.3), (14.2, 16.0, 8.7), mats["ceramic"]),
        ],
    }


# =====================================================================
#  HOME COMPUTER — 32x32 atlas (same resolution as the router/switch)
# =====================================================================
PC_WOOD = (0, 0, 16, 16)
PC_BRASS = (16, 0, 24, 8)
PC_DARK = (24, 0, 32, 8)
PC_KEYS = (16, 8, 32, 16)
PC_SCREEN = (0, 16, 16, 28)
PC_ACCENT = (16, 16, 22, 22)


def paint_computer_atlas() -> Image.Image:
    """Simple 32x32 atlas matching the author's 32x32 router/switch texturing."""
    K = (30, 34, 40, 255)
    KL = (58, 65, 75, 255)
    DK = (17, 20, 24, 255)
    BK = (0, 0, 0, 255)
    BR = (206, 160, 90, 255)
    BL = (247, 203, 108, 255)
    BH = (255, 235, 140, 255)
    BG = (228, 183, 99, 255)
    BD = (114, 71, 49, 255)
    BS = (158, 105, 71, 255)
    BX = (89, 36, 36, 255)
    T = (53, 224, 208, 255)
    TD = (53, 208, 186, 255)
    TG = (46, 58, 51, 255)
    TW = (223, 247, 242, 255)
    GR = (57, 255, 106, 255)
    GN = (31, 157, 77, 255)
    AM = (255, 176, 32, 255)
    W1 = (58, 36, 17, 255)
    W2 = (73, 47, 23, 255)
    W3 = (48, 30, 14, 255)
    W4 = (79, 50, 24, 255)
    W5 = (90, 62, 30, 255)
    import math as _m

    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    # ---- wood casing (16x16 at 0,0) ----
    for y in range(16):
        for x in range(16):
            if x == 0 or y == 0:
                c = KL if False else W4
            band = (y // 4) % 2
            row = y % 4
            pal = [[W4, W5, W2, W1], [W2, W4, W1, W3]][band]
            c = pal[row]
            if x == 15 and row < 3:
                c = W3
            px(im, x, y, c)
    for (rx, ry) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        px(im, rx, ry, BH)
        px(im, rx + 1, ry + 1, BD)
    # ---- brass tile (8x8 at 16,0) ----
    for y in range(8):
        for x in range(8):
            if y == 0:
                c = BH if x < 6 else BL
            elif y == 1:
                c = BL
            elif y == 6:
                c = BS
            elif y == 7:
                c = BD
            elif x == 0:
                c = BH if y < 5 else BL
            elif x == 7:
                c = BD
            elif x == 6:
                c = BS
            else:
                c = BR
            px(im, 16 + x, y, c)
    for (rx, ry) in ((2, 2), (5, 2), (2, 5), (5, 5)):
        px(im, 16 + rx, ry, BD)
        px(im, 16 + rx - 1, ry - 1, BH)
    # ---- dark slate tile (8x8 at 24,0) ----
    rect(im, 24, 0, 31, 7, K)
    line_h(im, 24, 31, 0, KL)
    line_v(im, 24, 0, 7, KL)
    line_h(im, 24, 31, 7, DK)
    line_v(im, 31, 0, 7, DK)
    for (rx, ry) in ((2, 2), (5, 2), (2, 5), (5, 5)):
        px(im, 24 + rx, ry, BR)
        px(im, 24 + rx, ry + 1, BD)
    # ---- keyboard tile (16x8 at 16,8): chunky brass keys on slate ----
    rect(im, 16, 8, 31, 15, DK)
    for row, y in enumerate((9, 12)):
        for cidx in range(5):
            x = 17 + cidx * 3
            if (row, cidx) == (0, 0):
                hi, mid, sh = TW, T, TD
            elif (row, cidx) == (1, 4):
                hi, mid, sh = BH, AM, BD
            else:
                hi, mid, sh = BL, BR, BD
            line_h(im, x, x + 1, y, hi)
            line_h(im, x, x + 1, y + 1, mid)
            px(im, x + 1, y + 1, sh)
    # ---- CRT screen (16x12 at 0,16) ----
    for y in range(12):
        for x in range(16):
            ax, ay = x, 16 + y
            if y == 0 or x == 0:
                c = BH if (x + y) < 10 else BL
            elif y == 11 or x == 15:
                c = BD
            elif y == 1 or x == 1:
                c = BR
            elif y == 10 or x == 14:
                c = BS
            elif y in (2, 3, 8, 9):
                c = DK
            else:
                c = K
            px(im, ax, ay, c)
    # bold Wi-Fi glyph, centred in the CRT (interior x2..13, y2..9)
    ccx, ccy = 8.0, 24.2
    for y in range(18, 26):
        for x in range(2, 14):
            dx = x + 0.5 - ccx
            dy = y + 0.5 - ccy
            r = _m.hypot(dx, dy)
            if r <= 1.45:
                px(im, x, y, TW)
            elif dy < 0 and _m.degrees(_m.atan2(abs(dx), -dy)) <= 44.0:
                if 2.4 <= r <= 3.5 or 4.5 <= r <= 5.6:
                    px(im, x, y, T if dx > 0.7 else TW)
    px(im, 3, 25, TD)
    px(im, 12, 25, TD)
    # ---- teal aerial tip (6x6 at 16,16) ----
    for y in range(6):
        for x in range(6):
            d = _m.hypot(x - 2.5, y - 2.5)
            if d <= 2.6:
                if x + y < 4:
                    c = TW
                elif x + y < 6:
                    c = T
                elif x + y < 8:
                    c = TD
                else:
                    c = TG
            else:
                c = K
            px(im, 16 + x, 16 + y, c)
    return im


def pc_uv(region):
    x0, y0, x1, y1 = region
    return [round(x0 / 2.0, 4), round(y0 / 2.0, 4), round(x1 / 2.0, 4), round(y1 / 2.0, 4)]


def build_computer_model():
    mats = {
        "wood": pc_uv(PC_WOOD), "brass": pc_uv(PC_BRASS), "dark": pc_uv(PC_DARK),
        "keys": pc_uv(PC_KEYS), "screen": pc_uv(PC_SCREEN), "accent": pc_uv(PC_ACCENT),
    }
    return {
        "parent": "minecraft:block/block",
        "textures": {"0": "createtelecom:block/home_computer", "particle": "createtelecom:block/home_computer"},
        "elements": [
            make_box((4.5, 0, 9.5), (11.5, 2.0, 13.0), mats["dark"]),
            make_box((3, 2, 8), (13, 12, 13.5), mats["wood"]),
            make_box((3.8, 3.8, 13.5), (12.2, 10.4, 13.85), mats["dark"],
                     {"south": mats["screen"]}),
            make_box((2, 0, 1.5), (14, 1.2, 8.0), mats["brass"],
                     {"up": mats["keys"]}),
            make_box((4.0, 12, 9.0), (5.4, 12.8, 10.4), mats["brass"]),
            make_box((4.4, 12.8, 9.4), (5.0, 15.4, 10.0), mats["brass"]),
            make_box((4.05, 15.4, 9.05), (5.35, 16.0, 10.35), mats["accent"]),
        ],
    }


# =====================================================================
#  Software isometric preview renderer (z-buffer, visible faces only)
# =====================================================================
def render_model(model, atlas, unit=18.0, size=660):
    elements = model["elements"]
    tw, th = atlas.size
    atlas_np = np.asarray(atlas.convert("RGBA"), dtype=np.uint8)
    cos30, sin30 = math.cos(math.radians(30)), 0.5

    def proj(x, y, z):
        return ((z - x) * cos30 * unit, (x + z) * sin30 * unit - y * unit)

    # center using the full cube projection
    pts = [proj(x, y, z) for x in (0, 16) for y in (0, 16) for z in (0, 16)]
    minx = min(p[0] for p in pts)
    maxx = max(p[0] for p in pts)
    miny = min(p[1] for p in pts)
    maxy = max(p[1] for p in pts)
    ox = (size - (maxx - minx)) / 2 - minx
    oy = (size - (maxy - miny)) / 2 - miny + 6

    def p2(x, y, z):
        sx, sy = proj(x, y, z)
        return (sx + ox, sy + oy)

    out = np.zeros((size, size, 4), dtype=np.float64)
    zbuf = np.full((size, size), -1e9, dtype=np.float64)

    for el in elements:
        x0, y0, z0 = el["from"]
        x1, y1, z1 = el["to"]
        faces = el["faces"]
        face_defs = []
        if "up" in faces:
            face_defs.append((faces["up"], [(x0, y1, z0), (x1, y1, z0), (x0, y1, z1), (x1, y1, z1)]))
        if "south" in faces:
            face_defs.append((faces["south"], [(x0, y1, z1), (x1, y1, z1), (x0, y0, z1), (x1, y0, z1)]))
        if "east" in faces:
            face_defs.append((faces["east"], [(x1, y1, z1), (x1, y1, z0), (x1, y0, z1), (x1, y0, z0)]))
        for fdef, corners in face_defs:
            u1, v1, u2, v2 = fdef["uv"]
            # atlas pixel coordinates
            au1, av1 = u1 / 16.0 * tw, v1 / 16.0 * th
            au2, av2 = u2 / 16.0 * tw, v2 / 16.0 * th
            p_tl, p_tr, p_bl, p_br = [p2(*c) for c in corners]
            d_tl, d_tr, d_bl = [sum(c) for c in (corners[0], corners[1], corners[2])]
            e1x, e1y = p_tr[0] - p_tl[0], p_tr[1] - p_tl[1]
            e2x, e2y = p_bl[0] - p_tl[0], p_bl[1] - p_tl[1]
            det = e1x * e2y - e2x * e1y
            if abs(det) < 1e-9:
                continue
            bx0 = max(0, int(math.floor(min(p_tl[0], p_tr[0], p_bl[0], p_br[0]))))
            bx1 = min(size - 1, int(math.ceil(max(p_tl[0], p_tr[0], p_bl[0], p_br[0]))))
            by0 = max(0, int(math.floor(min(p_tl[1], p_tr[1], p_bl[1], p_br[1]))))
            by1 = min(size - 1, int(math.ceil(max(p_tl[1], p_tr[1], p_bl[1], p_br[1]))))
            if bx1 < bx0 or by1 < by0:
                continue
            xs = np.arange(bx0, bx1 + 1) + 0.5 - p_tl[0]
            ys = np.arange(by0, by1 + 1) + 0.5 - p_tl[1]
            gx, gy = np.meshgrid(xs, ys)
            s = (gx * e2y - e2x * gy) / det
            t = (e1x * gy - gx * e1y) / det
            inside = (s >= -1e-6) & (s <= 1 + 1e-6) & (t >= -1e-6) & (t <= 1 + 1e-6)
            if not inside.any():
                continue
            depth = d_tl + s * (d_tr - d_tl) + t * (d_bl - d_tl)
            zb = zbuf[by0:by1 + 1, bx0:bx1 + 1]
            win = inside & (depth > zb + 1e-7)
            if not win.any():
                continue
            au = au1 + s * (au2 - au1)
            av = av1 + t * (av2 - av1)
            ix = np.clip(np.floor(au).astype(int), 0, tw - 1)
            iy = np.clip(np.floor(av).astype(int), 0, th - 1)
            cols = atlas_np[iy, ix]
            opaque = win & (cols[:, :, 3] > 0)
            if not opaque.any():
                continue
            region = out[by0:by1 + 1, bx0:bx1 + 1]
            region[opaque] = cols[opaque].astype(np.float64)
            zb[opaque] = depth[opaque]

    rgba = np.clip(out, 0, 255).astype(np.uint8)
    return Image.fromarray(rgba, "RGBA")


def make_preview_sheet():
    fp_atlas = paint_fiber_pole_atlas()
    pc_atlas = paint_computer_atlas()
    fp_model = build_fiber_pole_model()
    pc_model = build_computer_model()

    TEX_DIR.mkdir(parents=True, exist_ok=True)
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
    fp_atlas.save(TEX_DIR / "fiber_pole.png")
    pc_atlas.save(TEX_DIR / "home_computer.png")
    (MODEL_DIR / "fiber_pole.json").write_text(json.dumps(fp_model, indent=2), encoding="utf-8")
    (MODEL_DIR / "home_computer.json").write_text(json.dumps(pc_model, indent=2), encoding="utf-8")

    fp_img = render_model(fp_model, fp_atlas, unit=18.0, size=640)
    pc_img = render_model(pc_model, pc_atlas, unit=18.0, size=640)

    W, H = 1380, 760
    sheet = Image.new("RGB", (W, H), (12, 22, 30))
    d = ImageDraw.Draw(sheet)
    # subtle background gradient bands
    for y in range(H):
        t = y / H
        c = lerp((14, 27, 37), (7, 14, 20), t)
        d.line((0, y, W, y), fill=c)
    title_font = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 24)
    name_font = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 20)
    small = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 14)
    d.text((36, 24), "Create: Telecom — блоки в стиле Create", font=title_font, fill=(240, 250, 252))

    for i, (img, title, note) in enumerate((
        (fp_img, "Столб оптоволокна · Fiber Pole", "опора с латунными бандажами, катушкой волокна и реле"),
        (pc_img, "Домашний компьютер · Home Computer", "деревянный корпус, латунная клавиатура, бирюзовый экран — 32×32 атлас"),
    )):
        cx = 36 + i * 672
        d.rounded_rectangle((cx, 78, cx + 636, 662), radius=26, fill=(18, 33, 44), outline=(43, 68, 84), width=2)
        # soft floor shadow
        shadow = Image.new("RGBA", (636, 120), (0, 0, 0, 0))
        sd = ImageDraw.Draw(shadow)
        sd.ellipse((120, 28, 516, 92), fill=(0, 0, 0, 130))
        shadow = shadow.filter(ImageFilter.GaussianBlur(18))
        sheet.paste(shadow, (cx, 560), shadow)
        sheet.paste(img, (cx - 2, 80), img)
        d.text((cx + 318, 682), title, font=name_font, fill=(238, 247, 251), anchor="ma")
        d.text((cx + 318, 710), note, font=small, fill=(143, 175, 190), anchor="ma")
    sheet.save(SHEET)
    return sheet


def main():
    make_preview_sheet()
    print(f"{SHEET.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
