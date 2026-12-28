"""Create-style 32x32 pixel-art atlas for the Create: Telecom phone item.

Uses the author's Blockbench UV layout and palette (brass frame, dark slate
screen, teal display pixels, LED accents). The screen sits on the south face
(the side shown while holding the item); the wooden/brass casing with camera
is on the north face.

Run from the repository root:
    python art-source/phone/generate_runtime_texture.py
"""
from __future__ import annotations

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/createtelecom/textures/item/phone.png"

PALETTE = {
    ".": (0, 0, 0, 0),
    "h": (255, 235, 140, 255),   # brass bright
    "l": (247, 203, 108, 255),   # brass light
    "B": (206, 160, 90, 255),    # brass
    "w": (228, 183, 99, 255),    # brass gold
    "D": (114, 71, 49, 255),     # brass dark
    "o": (89, 36, 36, 255),      # deep brown
    "k": (30, 34, 40, 255),      # dark slate
    "b": (0, 0, 0, 255),
    "c": (53, 224, 208, 255),    # teal bright
    "d": (53, 208, 186, 255),    # teal dark
    "Y": (255, 176, 32, 255),    # amber LED
    "G": (57, 255, 106, 255),    # green LED
    "g": (31, 157, 77, 255),     # green dark
    "U": (0, 85, 255, 255),      # blue LED
    "u": (0, 36, 255, 255),      # blue dark
    # server-casing wood tones
    "3": (58, 36, 17, 255),
    "4": (73, 47, 23, 255),
    "5": (48, 30, 14, 255),
    "6": (79, 50, 24, 255),
}

# 6x10 front (screen side, south face) — brass frame + tiny Create-style launcher
FRONT = [
    ".hllD.",
    "lkccYD",
    "lkkkkD",
    "lccBBD",
    "lcdBwD",
    "BkkkkD",
    "BkkkkD",
    "BGGUUD",
    "BgGUuD",
    ".DllD.",
]

# 6x10 back (north face) — brass frame, wood casing, brass camera with teal glint
BACK = [
    ".hllD.",
    "l4664D",
    "lkBBkD",
    "lkBckD",
    "l4664D",
    "B6446D",
    "B4664D",
    "B6446D",
    "B4334D",
    ".DllD.",
]

SIDE_RIGHT = [
    ("h", "D"), ("h", "D"), ("l", "D"), ("l", "D"), ("B", "D"),
    ("w", "o"), ("B", "o"), ("B", "o"), ("D", "o"), ("D", "o"),
]
SIDE_LEFT = [
    ("l", "D"), ("l", "D"), ("l", "D"), ("B", "D"), ("B", "D"),
    ("B", "o"), ("w", "o"), ("w", "o"), ("D", "o"), ("D", "o"),
]


def put(img: Image.Image, x: int, y: int, ch: str):
    if ch != ".":
        img.putpixel((x, y), PALETTE[ch])


def draw_map(img, rows, ox, oy):
    for j, row in enumerate(rows):
        assert len(row) == 6, (row, len(row))
        for i, ch in enumerate(row):
            put(img, ox + i, oy + j, ch)


def build():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    # UV layout on 32x32: north 0..6, south 6..12 (x); sides y=10..20; caps y=10..12
    draw_map(img, FRONT, 0, 0)       # north region (front texture kept here for reference preview)
    draw_map(img, BACK, 6, 0)
    # The item display shows the SOUTH face in the hand: place the screen there
    # and the casing on the north face (180 degrees around Y vs the first layout).
    # Clear and redraw swapped:
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw_map(img, BACK, 0, 0)
    draw_map(img, FRONT, 6, 0)

    # side strips at y=10..20
    for j, (a, b) in enumerate(SIDE_RIGHT):
        put(img, 0, 10 + j, a)
        put(img, 1, 10 + j, b)
    for j, (a, b) in enumerate(SIDE_LEFT):
        put(img, 2, 10 + j, a)
        put(img, 3, 10 + j, b)

    # top strip 6x2 at (4,10)
    top = ["hhllBD", "lBwwDD"]
    for j, row in enumerate(top):
        for i, ch in enumerate(row):
            put(img, 4 + i, 10 + j, ch)
    # bottom strip 6x2 at (10,10) with a dark charging port in the middle
    bottom = ["DgwwBD", "DBooBD"]
    for j, row in enumerate(bottom):
        for i, ch in enumerate(row):
            put(img, 10 + i, 10 + j, ch)
    return img


def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    img = build()
    img.save(OUT)
    print(f"{OUT.relative_to(ROOT)}  {img.width}x{img.height}")


if __name__ == "__main__":
    main()
