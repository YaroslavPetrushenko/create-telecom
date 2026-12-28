"""Create-style 32x32 pixel-art SIM card atlas.

Uses the author's Blockbench UV layout and palette: a brass frame with dark
corners, dark slate interior, brass six-pad contact chip, teal accents and a
teal signal-bars glyph on the back. No gradients or anti-aliasing.

Run from the repository root:
    python art-source/sim_card/generate_runtime_texture.py
"""
from __future__ import annotations

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/createtelecom/textures/item/sim_card.png"

PALETTE = {
    ".": (0, 0, 0, 0),
    "h": (255, 235, 140, 255),
    "l": (247, 203, 108, 255),
    "B": (206, 160, 90, 255),
    "w": (228, 183, 99, 255),
    "D": (114, 71, 49, 255),
    "o": (89, 36, 36, 255),
    "k": (30, 34, 40, 255),
    "b": (0, 0, 0, 255),
    "c": (53, 224, 208, 255),
    "d": (53, 208, 186, 255),
    "s": (58, 65, 75, 255),
}

# 10-pixel interior (inside 1 px brass frame) for the 12x16 chip face.
CHIP_INTERIOR = [
    "bbbbbbbbbb",  # row 1
    "bkkkkkkkkb",  # 2
    "bDDDDDDDhb",  # 3  chip top border + status LED
    "bDhlDlBDcb",  # 4
    "bDlBDBwDdb",  # 5
    "bDDDDDDDkb",  # 6
    "bDhlDlBDcb",  # 7
    "bDlBDBwDdb",  # 8
    "bDDDDDDDkb",  # 9
    "bDhlDlBDcb",  # 10
    "bDlBDBwDdb",  # 11
    "bDDDDDDDkb",  # 12
    "bkkkkkkkkb",  # 13
    "bddddddddb",  # 14
]

# Back face: dark slate panel with a teal signal-bars glyph.
BACK_INTERIOR = [
    "bbbbbbbbbb",
    "bkkkkkkkkb",
    "bkkkkkkkcb",
    "bkkkkkkkcb",
    "bkkkkkckcb",
    "bkkkkkckcb",
    "bkkkckckcb",
    "bkkkckckcb",
    "bkckckckcb",
    "bkckckckcb",
    "bkkkkkkkkb",
    "bkkkkkkkkb",
    "bkkkkkkkkb",
    "bddddddddb",
]


def frame_left(row: int) -> str:
    if row <= 4:
        return "l"
    if row <= 9:
        return "B"
    return "D"


def face_rows(interior) -> list[str]:
    top = "ohhhllllBBDo"
    bottom = "oDDBBwwwwBDo"
    rows = [top]
    for idx, inside in enumerate(interior):
        row_no = idx + 1
        assert len(inside) == 10, (row_no, inside, len(inside))
        rows.append(frame_left(row_no) + inside + "D")
    rows.append(bottom)
    return rows


def put(img, x, y, ch):
    if ch != ".":
        img.putpixel((x, y), PALETTE[ch])


def draw_face(img, rows, ox, oy):
    for j, row in enumerate(rows):
        assert len(row) == 12, (row, len(row))
        for i, ch in enumerate(row):
            put(img, ox + i, oy + j, ch)


def build():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw_face(img, face_rows(CHIP_INTERIOR), 0, 0)   # east face
    draw_face(img, face_rows(BACK_INTERIOR), 12, 0)  # west face

    # Side strips: 2 px wide, 16 px high at x=0/2, y=16..31
    col_left = list("hhllllBBBwwwBBDD")
    col_right = ["D", "D", "D", "D", "D", "D", "w", "w", "D", "D", "o", "o", "o", "o", "o", "o"]
    for j in range(16):
        put(img, 0, 16 + j, col_left[j])
        put(img, 1, 16 + j, col_right[j])
        put(img, 2, 16 + j, col_left[j])
        put(img, 3, 16 + j, col_right[j])
    # Top/bottom strips: 2 px wide, 12 px high at x=4/6, y=16..27
    for j in range(12):
        c = "h" if j == 0 else ("l" if j < 4 else ("B" if j < 9 else ("w" if j < 11 else "D")))
        put(img, 4, 16 + j, c)
        put(img, 5, 16 + j, "D")
        put(img, 6, 16 + j, c)
        put(img, 7, 16 + j, "D")
    return img


def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    img = build()
    img.save(OUT)
    print(f"{OUT.relative_to(ROOT)}  {img.width}x{img.height}")


if __name__ == "__main__":
    main()
