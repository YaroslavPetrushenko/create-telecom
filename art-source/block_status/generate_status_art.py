"""Generate status-indicator variants of the author's block textures.

Only small LED pixels are added in the corner of the screen / panel; every
other pixel comes from the author's original art. Also writes the blockstate
variants and status-specific model copies.

Run from the repository root:
    python art-source/block_status/generate_status_art.py
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources/assets/createtelecom"
ART = ROOT / "art-source"

STATUSES = {"idle", "active", "warning", "fault"}

# main, highlight, mid, dark
LED_COLORS = {
    "idle": ((114, 71, 49, 255), (158, 105, 71, 255), (89, 36, 36, 255), (58, 36, 17, 255)),
    "active": ((57, 255, 106, 255), (223, 247, 242, 255), (31, 157, 77, 255), (31, 157, 77, 255)),
    "warning": ((255, 176, 32, 255), (255, 235, 140, 255), (228, 183, 99, 255), (114, 71, 49, 255)),
    "fault": ((255, 59, 48, 255), (255, 235, 140, 255), (179, 35, 27, 255), (89, 36, 36, 255)),
}

SOURCES = [
    ("provider_terminal_screen.png",
     ART / "provider_terminal/textures/provider_terminal_screen.png", (11, 12)),
    ("provider_server_panel.png",
     ART / "provider_server/textures/provider_server_panel.png", (11, 4)),
    ("signal_transceiver_top.png",
     ART / "signal_transceiver/textures/signal_transceiver_top.png", (11, 3)),
]


def with_led(src: Image.Image, anchor, status: str) -> Image.Image:
    im = src.convert("RGBA").copy()
    main, hi, mid, dark = LED_COLORS[status]
    x, y = anchor
    # 2x2 bright LED in the dark corner/bezel, using the author's palette only
    im.putpixel((x, y), hi)
    im.putpixel((x + 1, y), main)
    im.putpixel((x, y + 1), main)
    im.putpixel((x + 1, y + 1), dark)
    return im


def write_status_textures():
    out = RES / "textures/block"
    for base_name, source, anchor in SOURCES:
        stem = base_name[:-4]
        src = Image.open(source).convert("RGBA")
        for status in sorted(STATUSES):
            img = with_led(src, anchor, status)
            img.save(out / f"{stem}_{status}.png")


def variant_model(source: str, target: str, tex_key: str, tex_value: str):
    path = RES / "models/block" / source
    model = json.loads(path.read_text(encoding="utf-8"))
    model.setdefault("textures", {})[tex_key] = tex_value
    (RES / "models/block" / target).write_text(json.dumps(model, indent=2), encoding="utf-8")


def write_models():
    for status in sorted(STATUSES):
        variant_model("provider_terminal.json", f"provider_terminal_{status}.json",
                      "screen", f"createtelecom:block/provider_terminal_screen_{status}")
        variant_model("provider_server.json", f"provider_server_{status}.json",
                      "panel", f"createtelecom:block/provider_server_panel_{status}")
        variant_model("signal_transceiver.json", f"signal_transceiver_{status}.json",
                      "top", f"createtelecom:block/signal_transceiver_top_{status}")


def write_blockstates():
    # provider terminal: facing x status
    term_variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for status in sorted(STATUSES):
            v = {"model": f"createtelecom:block/provider_terminal_{status}"}
            if y:
                v["y"] = y
            term_variants[f"facing={facing},status={status}"] = v
    (RES / "blockstates/provider_terminal.json").write_text(
        json.dumps({"variants": term_variants}, indent=2), encoding="utf-8")

    # provider server: standalone true shows the status model, false uses the invisible group shell
    srv_variants = {}
    for status in sorted(STATUSES):
        srv_variants[f"standalone=true,status={status}"] = {
            "model": f"createtelecom:block/provider_server_{status}"}
        srv_variants[f"standalone=false,status={status}"] = {
            "model": "createtelecom:block/provider_server_empty"}
    (RES / "blockstates/provider_server.json").write_text(
        json.dumps({"variants": srv_variants}, indent=2), encoding="utf-8")

    # transceiver: status only
    trx_variants = {f"status={status}": {"model": f"createtelecom:block/signal_transceiver_{status}"}
                    for status in sorted(STATUSES)}
    (RES / "blockstates/signal_transceiver.json").write_text(
        json.dumps({"variants": trx_variants}, indent=2), encoding="utf-8")


def main():
    write_status_textures()
    write_models()
    write_blockstates()
    print("status textures, models and blockstates written", sorted(STATUSES))


if __name__ == "__main__":
    main()
