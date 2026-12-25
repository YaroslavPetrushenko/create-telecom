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

## Large Blockbench sketch

`provider_server/provider_server_casing_connected.json` is an author-supplied
Blockbench export dated 24.12.2026: a cube from `[0,0,0]` to `[32,32,32]` with
`texture_size: [64,64]` but UVs `[0,0,16,16]`. It is kept as an art sketch, not a
runtime model. The updated side panel from it (`brass_casing_server.png`) became
`provider_server_panel.png`.

## Older export

`provider_terminal/provider_terminal.json` and `provider_terminal.png` are an
older terminal iteration kept for history.
