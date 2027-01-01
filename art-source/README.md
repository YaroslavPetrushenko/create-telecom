# Art source files

Author-created source art for the provider terminal and provider server.

## Blockbench projects

- [`provider_terminal/provider_terminal.bbmodel`](provider_terminal/provider_terminal.bbmodel)
  — terminal project with embedded PNG textures.
- [`provider_server/provider_server.bbmodel`](provider_server/provider_server.bbmodel)
  — server project with embedded PNG textures.

These files were recovered from Blockbench compressed backups (`<lz>` + lzutf8)
and expanded. The textures are also extracted next to them.

### Terminal

| File | Face / use |
|---|---|
| `provider_terminal_screen.png` | screen on the face directed by `FACING` (model north after rotation; south in the `.bbmodel`) |
| `provider_terminal_gearbox.png` | bottom `down` face |
| `provider_terminal_casing.png` | brass casing on the other three sides and top |

### Server

| File | Face / use |
|---|---|
| `provider_server_panel.png` | screen panel; stretched over each visible side of a formed cuboid |
| `provider_server_casing.png` | casing on top and bottom of a formed cuboid |

## Large server texture

The formed 3×3×N cuboid is one rendered object. `ProviderServerRenderer` stretches
one `provider_server_panel.png` over each visible side and one
`provider_server_casing.png` over top and bottom — not a 3×3 grid of small
screens. No connected-texture sheets are used.

## Signal transceiver

- [`signal_transceiver/signal_transceiver.json`](signal_transceiver/signal_transceiver.json)
  — author's Blockbench export for the transceiver.
- `signal_transceiver/textures/signal_transceiver_side.png` — new signal-bar
  panel on the four sides.
- `signal_transceiver/textures/signal_transceiver_top.png` — older signal-bar
  panel used on the top face in the Blockbench project.
- `signal_transceiver/textures/signal_transceiver_bottom.png` — bottom gearbox.

## Router

- [`router/router.json`](router/router.json) — author's Blockbench router export
  (block norm in `E:\router.json` at the time of import).
- `router/textures/router.png` — 32×32 atlas for the low body, antennas, Wi-Fi top.

## Network switch

- [`network_switch/network_switch.json`](network_switch/network_switch.json)
  — flat 14×4×10 model. Its north face carries two green LEDs and one blue LED
  (Ethernet ports); FACING points the opposite, clean face toward the player.
- `network_switch/textures/network_switch.png` — 32×32 atlas.

## Data cable

- [`data_cable/textures/data_cable_item.png`](data_cable/textures/data_cable_item.png)
  — author's 16×16 curved copper cable. Used directly as the inventory item icon.
- `data_cable/textures/data_cable.png` — seamless copper block tile derived from
  the same four-colour palette; mapped around the stretched-cable tube renderer.

## Fibre cable

- [`fiber_cable/textures/fiber_cable_item.png`](fiber_cable/textures/fiber_cable_item.png)
  — author's 16×16 curved green fibre cable, used directly as the item icon.
- `fiber_cable/textures/fiber_cable.png` — seamless green block tile derived from
  the same palette; mapped around the stretched-cable tube renderer.

## Phone

- [`phone/phone.json`](phone/phone.json) — author's Blockbench export (originally
  `phone.json` in the workspace root).
- [`phone/textures/phone.png`](phone/textures/phone.png) — 32×32 atlas painted by
  the author (originally `texture.png`): 6×10 front and back at the top-left, a
  2×10 side strip and 6×2 top/bottom strips below.
- Runtime item model: `models/item/phone.json` — the 6×10×2 box with the author's
  display transforms. The exported UVs are already in Minecraft's 0–16 space,
  so the model uses them unchanged. The runtime texture
  `textures/item/phone.png` is now a restored Create-style 32×32 atlas drawn by
  [`phone/generate_runtime_texture.py`](phone/generate_runtime_texture.py):
  brass frame with deep-brown corners, dark-slate screen with teal status and
  app pixels (Settings/Wi-Fi grid, Calls/Chat dock in LED green and blue), wood
  plank casing on the back with a brass camera and teal lens glint. Only the
  author's palette is used. The author's original atlas above stays archived
  for history.
  The home screen sits on the model's south face (`u=3..6`), which is the side
  shown while holding the phone; the camera back is on the north face.

## SIM card

- [`sim_card/sim_card.json`](sim_card/sim_card.json) — author's Blockbench export
  (originally `sim_card.json` in the workspace root).
- [`sim_card/textures/sim_card.png`](sim_card/textures/sim_card.png) — 16×16
  atlas painted by the author: two 6×8 card faces and the edge strips below.
- `sim_card/generate_runtime_texture.py` — draws the current runtime atlas
  `textures/item/sim_card.png` (32×32, for the same UV layout): Create-style
  brass frame with dark corners, dark-slate chip face with a six-pad brass
  contact chip and teal LEDs, dark back with a teal signal-bars glyph, brass
  edge strips. Only the author's palette is used. The author's original 16×16
  atlas above is kept for history.
- Runtime item model: `models/item/sim_card.json` — the author's 1×8×6 box and
  display transforms, now using the 32×32 generated texture.

## Phone interface art (in-game smartphone)

The right-click phone screen is a portrait smartphone shell drawn in-game.
Textures live in `src/main/resources/assets/createtelecom/textures/gui/` and are
produced by [`phone_ui/generate_ui_art.py`](phone_ui/generate_ui_art.py):

- `phone_frame.png` — 480×1008 (240×504 art ×2): brass frame with deep-brown
  outer rim, wooden plank casing studded with brass rivets, dark inner trim and
  a transparent screen hole.
- `phone_wallpaper.png` — 448×956 (112×239 art ×4): dithered dark-slate sky,
  brass pixel moon, dark teal pixel mountains with teal ridge highlights and a
  slate-striped ground.
- `phone_ui_calls.png`, `phone_ui_chat.png`, `phone_ui_settings.png`,
  `phone_ui_wifi.png` — 96×96 (16×16 pixel art ×6): brass-framed dark-slate app
  tiles with chunky teal/gold/gray glyphs.
- `phone_ui_back.png`, `phone_ui_send.png`, `phone_ui_wifi_status.png` — chunky
  brass arrows and a teal Wi-Fi glyph for the app header / send button /
  status bar.

`PhoneScreen` switches between the launcher (clock, wallpaper, Settings and
Wi-Fi grid, Calls/Chat dock), the Calls app, the Chat app and the Settings app;
`WifiScreen` uses the same shell for scanning and connecting to networks.
The item itself keeps the author's Blockbench model with the Create-style 32×32
atlas described above. All GUI artwork uses only the author's brass/slate/teal
palette.

## Upgrade and module icons

[`item_icons/generate_item_icons.py`](item_icons/generate_item_icons.py) paints the
13 item icons into `textures/item/` and builds the preview sheet
`docs/screenshots/item_icons_v1.png`:

- `antenna_upgrade.png` — brass mast with teal radio waves.
- `amplifier_upgrade.png` — brass-rimmed dark badge with a brass lightning bolt.
- `server_upgrade.png` — dark slate rack with green/teal LEDs and a brass arrow.
- `network_module_2g.png` … `network_module_6g.png` — brass-framed cartridges
  with an antenna stub, gold edge connector and **2G–6G** display on black;
  generation colours go silver → LED green → teal → amber → bright brass.
- `phone_module_2g.png` … `phone_module_6g.png` — brass-framed SIM-shaped chips
  with a brass contact pad and the same generation colours.

All 13 use the `minecraft:item/generated` model with
`layer0 = createtelecom:item/<name>`; no `paper` placeholders remain.

## Fibre pole and Home Computer blocks

[`blocks/generate_block_art.py`](blocks/generate_block_art.py) paints both
32×32 block atlases and writes the runtime models directly:

- `fiber_pole.png/.json` — 8-element utility pole: dark iron foot, wooden plank
  shaft, one brass band, teal fibre spool collar, dark-slate relay box with bold
  LED blocks, wooden cross arm and two brass/teal ceramic insulators.
- `home_computer.png/.json` — 7-element retro terminal: wooden plank monitor
  shell with brass corner rivets, brass-framed CRT with a bold teal Wi-Fi glyph,
  brass keyboard with chunky keys, dark stand and brass antenna with a teal tip.

Both follow the author's 32×32 router/switch atlas style and use only the
author's palette. `FiberPoleBlock` and `HomeComputerBlock` have matching
`VoxelShape`s; the computer has `FACING` so its screen faces the player.
The preview sheet is `docs/screenshots/blocks_v1.png`.

## Block status indicators

[`block_status/generate_status_art.py`](block_status/generate_status_art.py)
derives `idle`, `active`, `warning` and `fault` variants of the author's
terminal screen, server panel and transceiver top textures: only a 2×2 LED in
the corner is added (dim brass, green, amber, red). It also writes the
status-specific block models and blockstates used by `NodeStatus`.
The preview sheet is `docs/screenshots/status_indicators.png`.

## Ponder schematic containers

`src/main/resources/assets/createtelecom/ponder/telecom_terminal.nbt`,
`telecom_server.nbt` and `telecom_transceiver.nbt` are minimal empty structure
templates (5×5×5) so Ponder can compile the three storyboards; the storyboards
place the actual demo blocks through `scene.world().setBlock`.

## Large Blockbench sketch

`provider_server/provider_server_casing_connected.json` is an author-supplied
Blockbench export dated 24.12.2026: a cube from `[0,0,0]` to `[32,32,32]` with
`texture_size: [64,64]` but UVs `[0,0,16,16]`. It is kept as an art sketch, not a
runtime model. The updated side panel from it (`brass_casing_server.png`) became
`provider_server_panel.png`.

## Older export

`provider_terminal/provider_terminal.json` and `provider_terminal.png` are an
older terminal iteration kept for history.
