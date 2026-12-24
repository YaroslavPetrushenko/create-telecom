"""Build the provisional 64x64 Create RECTANGLE CT sheet for the server casing.

The four-by-four sheet is a 9-patch atlas: each 16x16 cell is chosen by
Create's AllCTTypes.RECTANGLE from which in-plane neighbours are connected.
Run from the repository root:

    python art-source/tools/generate_server_connected_sheet.py

Replace the output with hand-drawn CT art whenever it is ready.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "src/main/resources/assets/createtelecom/textures/block/provider_server_casing.png"
OUTPUT = ROOT / "src/main/resources/assets/createtelecom/textures/block/provider_server_casing_connected.png"

CELL = 16
BORDER = 3
SHEET = 4


def make_sheet() -> None:
    original = Image.open(SOURCE).convert("RGBA")
    inner = original.crop((BORDER, BORDER, CELL - BORDER, CELL - BORDER))
    inner = inner.resize((CELL, CELL), Image.Resampling.NEAREST)

    # Border strips without the block-corner caps. Stretching the middle of a
    # rim across a tile makes it continue through the seam instead of ending
    # with a little gold cap on every block.
    top = original.crop((BORDER, 0, CELL - BORDER, BORDER)).resize((CELL, BORDER), Image.Resampling.NEAREST)
    bottom = original.crop((BORDER, CELL - BORDER, CELL - BORDER, CELL)).resize((CELL, BORDER), Image.Resampling.NEAREST)
    left = original.crop((0, BORDER, BORDER, CELL - BORDER)).resize((BORDER, CELL), Image.Resampling.NEAREST)
    right = original.crop((CELL - BORDER, BORDER, CELL, CELL - BORDER)).resize((BORDER, CELL), Image.Resampling.NEAREST)
    corners = {
        "tl": original.crop((0, 0, BORDER, BORDER)),
        "tr": original.crop((CELL - BORDER, 0, CELL, BORDER)),
        "bl": original.crop((0, CELL - BORDER, BORDER, CELL)),
        "br": original.crop((CELL - BORDER, CELL - BORDER, CELL, CELL)),
    }

    sheet = Image.new("RGBA", (CELL * SHEET, CELL * SHEET), (0, 0, 0, 0))
    for y in range(SHEET):
        for x in range(SHEET):
            # AllCTTypes.RECTANGLE: x=0 none, 1 right, 2 both, 3 left;
            # y=0 down, 1 both, 2 up, 3 none.
            left_connected = x in (2, 3)
            right_connected = x in (1, 2)
            up_connected = y in (1, 2)
            down_connected = y in (0, 1)

            tile = inner.copy()
            if not up_connected:
                tile.paste(top, (0, 0))
            if not down_connected:
                tile.paste(bottom, (0, CELL - BORDER))
            if not left_connected:
                tile.paste(left, (0, 0))
            if not right_connected:
                tile.paste(right, (CELL - BORDER, 0))

            if not up_connected and not left_connected:
                tile.paste(corners["tl"], (0, 0))
            if not up_connected and not right_connected:
                tile.paste(corners["tr"], (CELL - BORDER, 0))
            if not down_connected and not left_connected:
                tile.paste(corners["bl"], (0, CELL - BORDER))
            if not down_connected and not right_connected:
                tile.paste(corners["br"], (CELL - BORDER, CELL - BORDER))

            sheet.paste(tile, (x * CELL, y * CELL))
    sheet.save(OUTPUT, optimize=True)
    print(OUTPUT)


if __name__ == "__main__":
    make_sheet()
